package com.cms.portal.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cms.common.constant.ResultCode;
import com.cms.common.exception.BusinessException;
import com.cms.common.exception.ForbiddenException;
import com.cms.common.model.LoginUser;
import com.cms.common.result.PageResult;
import com.cms.common.util.Md5Util;
import com.cms.common.util.SessionUtil;
import com.cms.portal.constant.MediaType;
import com.cms.portal.constant.PortalConstants;
import com.cms.portal.entity.CmsMedia;
import com.cms.portal.mapper.CmsMediaMapper;
import com.cms.portal.service.CmsMediaService;
import com.cms.portal.vo.MediaReferenceVO;
import com.cms.portal.vo.MediaUploadResultVO;
import com.cms.portal.vo.MediaVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 统一媒资素材库业务实现。
 * <p>
 * 安全与性能要点：
 * <ol>
 *     <li><b>白名单上传</b>：后缀必须命中 {@link MediaType}，按类型校验 10MB / 20MB / 100MB 上限，
 *         jsp/exe/sh 等可执行脚本天然被拒；</li>
 *     <li><b>UUID 重命名 + 日期子目录</b>：落盘名与用户输入彻底解耦，杜绝路径穿越与脚本解析；
 *         落盘前再次校验目标路径仍位于上传根目录内（双重保险）；</li>
 *     <li><b>MD5 秒传</b>：先按 file_md5 命中已有素材则直接复用 URL，不重复占用磁盘；</li>
 *     <li><b>引用检测删除</b>：文章封面/正文或站点 Logo/轮播图仍引用时拒绝删除，
 *         避免门户出现破图；删除成功后同步清理磁盘文件。</li>
 * </ol>
 */
@Service
public class CmsMediaServiceImpl implements CmsMediaService {

    private static final Logger log = LoggerFactory.getLogger(CmsMediaServiceImpl.class);

    /** 日期子目录格式：uploads/yyyy/MM/dd */
    private static final DateTimeFormatter DATE_DIR_FORMAT = DateTimeFormatter.ofPattern("yyyy/MM/dd");

    /** 单次批量删除上限，防止一次请求触发过多 SQL */
    private static final int MAX_BATCH_DELETE = 50;

    /** 素材列表默认每页条数 */
    private static final int DEFAULT_PAGE_SIZE = 12;

    @Autowired
    private CmsMediaMapper cmsMediaMapper;

    /** 本地媒资存储根目录（对应 db.properties 中的 cms.upload.dir） */
    @Value("${cms.upload.dir:./uploads}")
    private String uploadDir;

    /** 媒资访问 URL 前缀（对应 db.properties 中的 cms.upload.urlPrefix） */
    @Value("${cms.upload.urlPrefix:/uploads}")
    private String uploadUrlPrefix;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MediaUploadResultVO upload(MultipartFile file, String group) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择需要上传的文件");
        }

        String originalName = cleanFileName(file.getOriginalFilename());
        MediaType mediaType = MediaType.resolveByFileName(originalName);
        if (mediaType == null) {
            throw new BusinessException("不支持的文件类型，仅允许上传：" + MediaType.allowListText());
        }
        if (file.getSize() > mediaType.getMaxSize()) {
            throw new BusinessException(String.format("文件大小超出限制：%s 类型最大 %s，当前 %.2fMB",
                    mediaType.getLabel(), mediaType.getMaxSizeText(), file.getSize() / 1024.0 / 1024.0));
        }

        String md5 = calculateMd5(file);

        // 1) MD5 秒传：素材库已存在同一文件则直接复用，避免重复落盘
        CmsMedia existing = findByMd5(md5);
        if (existing != null) {
            log.info("媒资秒传命中: md5={}, 复用素材 id={}", md5, existing.getId());
            MediaUploadResultVO reused = toUploadResult(existing, true);
            reused.setMessage("命中 MD5 秒传，已复用素材库中的相同文件");
            return reused;
        }

        // 2) 正常落盘：UUID 重命名 + 日期子目录
        String extension = MediaType.extensionOf(originalName);
        String datePath = LocalDate.now().format(DATE_DIR_FORMAT);
        String storedName = UUID.randomUUID().toString().replace("-", "") + "." + extension;

        Path root = uploadRoot();
        Path targetDir = root.resolve(datePath).normalize();
        Path target = targetDir.resolve(storedName).normalize();
        if (!target.startsWith(root)) {
            throw new BusinessException("非法的文件存储路径");
        }

        try {
            Files.createDirectories(targetDir);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            log.error("媒资落盘失败: {}", target, e);
            throw new BusinessException("文件保存失败，请稍后重试");
        }

        CmsMedia media = new CmsMedia();
        media.setFileName(originalName);
        media.setFileMd5(md5);
        media.setFileUrl(buildFileUrl(datePath, storedName));
        media.setFilePath(datePath + "/" + storedName);
        media.setFileType(mediaType.getCode());
        media.setMediaGroup(StringUtils.hasText(group) ? group.trim() : PortalConstants.DEFAULT_MEDIA_GROUP);
        media.setFileSize(file.getSize());
        try {
            cmsMediaMapper.insert(media);
        } catch (RuntimeException e) {
            // 落库失败时回收刚写入的物理文件，避免产生孤儿文件占用磁盘
            removeStoredFile(media.getFilePath());
            throw e;
        }

        log.info("媒资上传成功: id={}, name={}, size={}B, url={}",
                media.getId(), originalName, file.getSize(), media.getFileUrl());
        MediaUploadResultVO result = toUploadResult(media, false);
        result.setMessage("文件上传成功");
        return result;
    }

    @Override
    public PageResult<MediaVO> pageMedia(String fileType, String mediaGroup, String keyword,
                                         long pageNum, long pageSize) {
        long current = pageNum < 1 ? 1 : pageNum;
        long size = pageSize < 1 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, PortalConstants.MAX_PAGE_SIZE);

        String type = trimToNull(fileType);
        String group = trimToNull(mediaGroup);
        String kw = trimToNull(keyword);

        LambdaQueryWrapper<CmsMedia> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(type != null, CmsMedia::getFileType, type)
                .eq(group != null, CmsMedia::getMediaGroup, group)
                .like(kw != null, CmsMedia::getFileName, kw)
                .orderByDesc(CmsMedia::getCreateTime)
                .orderByDesc(CmsMedia::getId);

        IPage<CmsMedia> page = cmsMediaMapper.selectPage(new Page<>(current, size), wrapper);
        List<MediaVO> records = page.getRecords().stream()
                .map(this::toMediaVO)
                .collect(Collectors.toList());
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public MediaVO getMedia(Long id) {
        return toMediaVO(requireMedia(id));
    }

    @Override
    public MediaReferenceVO checkReferences(Long id) {
        CmsMedia media = requireMedia(id);
        return buildReference(media);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteMedia(Long id) {
        CmsMedia media = requireMedia(id);
        assertCanDelete(media);
        MediaReferenceVO reference = buildReference(media);
        assertNotReferenced(reference);

        cmsMediaMapper.deleteById(id);
        scheduleRemoveStoredFiles(Collections.singletonList(media.getFilePath()));
        log.info("媒资删除成功: id={}, name={}", id, media.getFileName());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteBatch(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new BusinessException("请选择需要删除的素材");
        }
        List<Long> uniqueIds = new ArrayList<>(new LinkedHashSet<>(ids));
        if (uniqueIds.size() > MAX_BATCH_DELETE) {
            throw new BusinessException("单次最多删除 " + MAX_BATCH_DELETE + " 个素材");
        }

        // 先整体校验权限与引用，任一素材无权删除或仍被引用则整批拒绝，保证批量操作原子性
        List<String> blocked = new ArrayList<>();
        List<CmsMedia> deletable = new ArrayList<>();
        for (Long id : uniqueIds) {
            CmsMedia media = requireMedia(id);
            assertCanDelete(media);
            MediaReferenceVO reference = buildReference(media);
            if (reference.isReferenced()) {
                blocked.add(String.format("《%s》被引用 %d 处", media.getFileName(), reference.getTotalCount()));
            } else {
                deletable.add(media);
            }
        }
        if (!blocked.isEmpty()) {
            throw new BusinessException("以下素材仍被引用，无法删除：" + String.join("；", blocked));
        }

        List<String> filePaths = new ArrayList<>(deletable.size());
        for (CmsMedia media : deletable) {
            cmsMediaMapper.deleteById(media.getId());
            filePaths.add(media.getFilePath());
        }
        scheduleRemoveStoredFiles(filePaths);
        log.info("媒资批量删除成功: 共 {} 个", deletable.size());
    }

    // ===================== 内部方法 =====================

    /**
     * 数据隔离校验：超级管理员与主编可删除全部未引用素材，内容编辑仅允许删除本人上传的素材
     */
    private void assertCanDelete(CmsMedia media) {
        LoginUser loginUser = SessionUtil.requireLoginUser();
        if (loginUser.isChiefOrAdmin()) {
            return;
        }
        if (!StringUtils.hasText(media.getCreateBy())
                || !media.getCreateBy().equals(loginUser.getUsername())) {
            throw new ForbiddenException("权限不足，仅允许删除本人上传的素材：《" + media.getFileName() + "》");
        }
    }

    /**
     * 事务提交后再清理磁盘文件，避免数据库回滚时物理文件已被删除导致破图
     */
    private void scheduleRemoveStoredFiles(List<String> relativePaths) {
        if (relativePaths == null || relativePaths.isEmpty()) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            List<String> pathsCopy = new ArrayList<>(relativePaths);
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    for (String path : pathsCopy) {
                        removeStoredFile(path);
                    }
                }
            });
        } else {
            for (String path : relativePaths) {
                removeStoredFile(path);
            }
        }
    }

    /**
     * 查询素材，不存在时抛出 404 业务异常
     */
    private CmsMedia requireMedia(Long id) {
        if (id == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "素材不存在");
        }
        CmsMedia media = cmsMediaMapper.selectById(id);
        if (media == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "素材不存在或已被删除");
        }
        return media;
    }

    /**
     * 构建引用检测结果（文章封面/正文 + 站点 Logo/轮播图）
     */
    private MediaReferenceVO buildReference(CmsMedia media) {
        MediaReferenceVO reference = new MediaReferenceVO();
        reference.setMediaId(media.getId());
        reference.setFileName(media.getFileName());
        reference.setFileUrl(media.getFileUrl());

        String fileUrl = media.getFileUrl();
        if (!StringUtils.hasText(fileUrl)) {
            return reference;
        }
        reference.setArticleCount(cmsMediaMapper.countArticleReferences(fileUrl));
        reference.setSiteConfigCount(cmsMediaMapper.countSiteConfigReferences(fileUrl));
        if (reference.getArticleCount() > 0) {
            reference.setArticleTitles(cmsMediaMapper.selectArticleRefTitles(fileUrl));
        }
        return reference;
    }

    /**
     * 存在引用时拒绝删除并给出可读提示
     */
    private void assertNotReferenced(MediaReferenceVO reference) {
        if (!reference.isReferenced()) {
            return;
        }
        StringBuilder msg = new StringBuilder("该素材仍被引用，无法删除：文章 ")
                .append(reference.getArticleCount())
                .append(" 篇、站点配置 ")
                .append(reference.getSiteConfigCount())
                .append(" 处");
        if (!reference.getArticleTitles().isEmpty()) {
            msg.append("（如《").append(String.join("》《", reference.getArticleTitles())).append("》）");
        }
        throw new BusinessException(msg.toString());
    }

    private MediaUploadResultVO toUploadResult(CmsMedia media, boolean instantUpload) {
        MediaUploadResultVO result = new MediaUploadResultVO();
        result.setId(media.getId());
        result.setFileName(media.getFileName());
        result.setFileUrl(media.getFileUrl());
        result.setFileType(media.getFileType());
        result.setFileSize(media.getFileSize());
        result.setInstantUpload(instantUpload);
        return result;
    }

    private MediaVO toMediaVO(CmsMedia media) {
        MediaVO vo = new MediaVO();
        BeanUtils.copyProperties(media, vo);
        return vo;
    }

    private CmsMedia findByMd5(String md5) {
        return cmsMediaMapper.selectOne(new LambdaQueryWrapper<CmsMedia>()
                .eq(CmsMedia::getFileMd5, md5)
                .orderByAsc(CmsMedia::getId)
                .last("LIMIT 1"));
    }

    private String calculateMd5(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            return Md5Util.md5Hex(in);
        } catch (IOException e) {
            log.error("读取上传文件计算 MD5 失败", e);
            throw new BusinessException("读取上传文件失败，请重试");
        }
    }

    /**
     * 提取安全的原始文件名（去掉客户端可能携带的目录信息，并限制长度）
     */
    private String cleanFileName(String rawName) {
        if (!StringUtils.hasText(rawName)) {
            return "unnamed";
        }
        String name = rawName.trim();
        int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        name = name.replace('\u0000', '_');
        if (name.isEmpty()) {
            return "unnamed";
        }
        return name.length() > 200 ? name.substring(0, 200) : name;
    }

    private String buildFileUrl(String datePath, String storedName) {
        String prefix = StringUtils.hasText(uploadUrlPrefix) ? uploadUrlPrefix.trim() : "/uploads";
        while (prefix.endsWith("/")) {
            prefix = prefix.substring(0, prefix.length() - 1);
        }
        if (!prefix.startsWith("/")) {
            prefix = "/" + prefix;
        }
        return prefix + "/" + datePath + "/" + storedName;
    }

    private Path uploadRoot() {
        String dir = StringUtils.hasText(uploadDir) ? uploadDir.trim() : "./uploads";
        return Paths.get(dir).toAbsolutePath().normalize();
    }

    /**
     * 删除磁盘文件：只允许删除上传根目录内的文件，异常仅记录日志不影响数据库事务
     */
    private void removeStoredFile(String relativePath) {
        if (!StringUtils.hasText(relativePath)) {
            return;
        }
        try {
            Path root = uploadRoot();
            Path target = root.resolve(relativePath).normalize();
            if (!target.startsWith(root)) {
                log.warn("拒绝删除上传目录之外的文件: {}", target);
                return;
            }
            boolean deleted = Files.deleteIfExists(target);
            if (!deleted) {
                log.warn("待删除的媒资文件不存在: {}", target);
            }
        } catch (IOException e) {
            log.warn("删除媒资文件失败: {}", relativePath, e);
        }
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
