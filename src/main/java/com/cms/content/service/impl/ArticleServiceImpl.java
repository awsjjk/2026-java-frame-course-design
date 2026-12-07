package com.cms.content.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cms.common.constant.ArticleStatusEnum;
import com.cms.common.constant.CommonConstants;
import com.cms.common.constant.ResultCode;
import com.cms.common.exception.BusinessException;
import com.cms.common.exception.OptimisticLockException;
import com.cms.common.model.LoginUser;
import com.cms.common.result.PageResult;
import com.cms.common.util.OrderByUtil;
import com.cms.common.util.SessionUtil;
import com.cms.common.util.XssUtil;
import com.cms.content.dto.ArticleSaveDTO;
import com.cms.content.entity.CmsArticle;
import com.cms.content.entity.CmsArticleHistory;
import com.cms.content.entity.CmsCategory;
import com.cms.content.mapper.CmsArticleHistoryMapper;
import com.cms.content.mapper.CmsArticleMapper;
import com.cms.content.mapper.CmsCategoryMapper;
import com.cms.content.service.ArticleService;
import com.cms.content.vo.ArticleDetailVO;
import com.cms.content.vo.ArticleHistoryVO;
import com.cms.content.vo.ArticleVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 文章采编业务实现。
 * <p>
 * 关键设计：
 * <ul>
 *     <li>数据隔离：普通编辑仅能操作自己署名的文章，主编 / 管理员可操作全部；</li>
 *     <li>乐观锁：编辑必须回传 version，更新影响行数为 0 时抛 {@link OptimisticLockException}；</li>
 *     <li>状态机：已发布 / 定时 / 已下架的文章被编辑后自动回落待审核，避免绕过审核流程改正文；</li>
 *     <li>历史快照：每次保存、回滚都登记一条 cms_article_history，版本号在事务内递增。</li>
 * </ul>
 */
@Service
public class ArticleServiceImpl implements ArticleService {

    /** 排序字段白名单：别名 -> 安全列名 */
    private static final Map<String, String> SORTABLE_COLUMNS = buildSortable();

    private static final String DEFAULT_ORDER_BY = "a.is_top DESC, a.publish_time DESC, a.id DESC";

    private static final int MAX_COVER_URL_LENGTH = 255;

    private static final int MAX_HISTORY_REMARK_LENGTH = 200;

    /** 允许批量下架 / 删除的状态 */
    private static final Set<Integer> OFFLINE_ALLOWED = new HashSet<>();

    static {
        OFFLINE_ALLOWED.add(ArticleStatusEnum.PUBLISHED.getCode());
        OFFLINE_ALLOWED.add(ArticleStatusEnum.SCHEDULED.getCode());
    }

    @Autowired
    private CmsArticleMapper cmsArticleMapper;

    @Autowired
    private CmsCategoryMapper cmsCategoryMapper;

    @Autowired
    private CmsArticleHistoryMapper cmsArticleHistoryMapper;

    @Override
    public PageResult<ArticleVO> pageArticles(long pageNum,
                                              long pageSize,
                                              String keyword,
                                              Long categoryId,
                                              Integer status,
                                              Integer isTop,
                                              LocalDateTime startTime,
                                              LocalDateTime endTime,
                                              String sortField,
                                              String sortDir) {
        LoginUser loginUser = SessionUtil.getLoginUser();
        Long authorId = isPrivileged(loginUser) ? null : SessionUtil.getCurrentUserId();
        List<Long> categoryIds = resolveCategoryIds(categoryId);
        String orderBy = OrderByUtil.buildSafeOrderBy(sortField, sortDir, SORTABLE_COLUMNS, DEFAULT_ORDER_BY);

        Page<ArticleVO> page = new Page<>(Math.max(pageNum, 1L), Math.max(pageSize, 1L));
        IPage<ArticleVO> result = cmsArticleMapper.selectArticlePage(
                page,
                trimToNull(keyword),
                categoryIds,
                status,
                authorId,
                isTop,
                startTime,
                endTime,
                orderBy);
        return PageResult.of(result);
    }

    @Override
    public ArticleDetailVO getArticle(Long id) {
        ArticleDetailVO detail = cmsArticleMapper.selectArticleDetail(id);
        if (detail == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "文章不存在");
        }
        assertOwnership(detail.getAuthorId());
        return detail;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createArticle(ArticleSaveDTO dto) {
        assertCategorySelectable(dto.getCategoryId());

        String coverUrl = normalizeSafeCoverUrl(dto.getCoverUrl());

        CmsArticle article = new CmsArticle();
        article.setTitle(dto.getTitle().trim());
        article.setSummary(trimToNull(dto.getSummary()));
        article.setCoverUrl(coverUrl);
        article.setContent(XssUtil.cleanRichHtml(dto.getContent()));
        article.setCategoryId(dto.getCategoryId());
        article.setTags(trimToNull(dto.getTags()));
        article.setAuthorId(SessionUtil.getCurrentUserId());
        article.setStatus(ArticleStatusEnum.DRAFT.getCode());
        article.setIsTop(dto.getIsTop() == null ? 0 : dto.getIsTop());
        article.setExpireTime(dto.getExpireTime());
        article.setViewCount(0);
        article.setVersion(1);
        article.setIsDeleted(CommonConstants.NOT_DELETED);
        cmsArticleMapper.insert(article);

        saveHistory(article.getId(), "新建草稿");
        return article.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateArticle(Long id, ArticleSaveDTO dto) {
        CmsArticle existing = requireArticle(id);
        assertOwnership(existing);
        assertCategorySelectable(dto.getCategoryId());

        if (dto.getVersion() == null) {
            throw new BusinessException("缺少版本号，请刷新页面后重试");
        }
        if (existing.getStatus() != null && existing.getStatus() == ArticleStatusEnum.PENDING_AUDIT.getCode()) {
            throw new BusinessException("文章正在审核中，请等待审核结束或撤回后再编辑");
        }

        boolean needReAudit = existing.getStatus() != null
                && (existing.getStatus() == ArticleStatusEnum.PUBLISHED.getCode()
                || existing.getStatus() == ArticleStatusEnum.SCHEDULED.getCode()
                || existing.getStatus() == ArticleStatusEnum.OFFLINE.getCode());

        String coverUrl = normalizeSafeCoverUrl(dto.getCoverUrl());

        CmsArticle update = new CmsArticle();
        update.setId(id);
        update.setTitle(dto.getTitle().trim());
        update.setSummary(trimToNull(dto.getSummary()));
        update.setCoverUrl(coverUrl);
        update.setContent(XssUtil.cleanRichHtml(dto.getContent()));
        update.setCategoryId(dto.getCategoryId());
        update.setTags(trimToNull(dto.getTags()));
        update.setIsTop(dto.getIsTop() == null ? 0 : dto.getIsTop());
        update.setExpireTime(dto.getExpireTime());
        update.setVersion(dto.getVersion());
        if (needReAudit) {
            update.setStatus(ArticleStatusEnum.PENDING_AUDIT.getCode());
            update.setPublishTime(null);
        } else if (existing.getStatus() != null && existing.getStatus() == ArticleStatusEnum.REJECTED.getCode()) {
            update.setStatus(ArticleStatusEnum.DRAFT.getCode());
        }

        int rows = cmsArticleMapper.updateById(update);
        if (rows == 0) {
            throw new OptimisticLockException("文章已被他人修改，请刷新页面后重新编辑");
        }
        saveHistory(id, needReAudit ? "编辑已发布文章，自动转待审核" : "编辑保存");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitAudit(Long id) {
        CmsArticle existing = requireArticle(id);
        assertOwnership(existing);
        Integer status = existing.getStatus();
        if (status == null
                || (status != ArticleStatusEnum.DRAFT.getCode() && status != ArticleStatusEnum.REJECTED.getCode())) {
            throw new BusinessException("只有草稿或被驳回的文章可以提交审核");
        }
        if (!StringUtils.hasText(existing.getContent())) {
            throw new BusinessException("文章正文为空，无法提交审核");
        }
        int rows = cmsArticleMapper.updateStatusByIdIfMatch(
                id, status, ArticleStatusEnum.PENDING_AUDIT.getCode(), null);
        if (rows == 0) {
            throw new BusinessException("文章状态已变化，请刷新后重试");
        }
        saveHistory(id, "提交审核");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void withdrawAudit(Long id) {
        CmsArticle existing = requireArticle(id);
        assertOwnership(existing);
        Integer status = existing.getStatus();
        if (status == null || status != ArticleStatusEnum.PENDING_AUDIT.getCode()) {
            throw new BusinessException("只有待审核状态的文章可以撤回");
        }
        int rows = cmsArticleMapper.updateStatusByIdIfMatch(
                id, ArticleStatusEnum.PENDING_AUDIT.getCode(), ArticleStatusEnum.DRAFT.getCode(), null);
        if (rows == 0) {
            throw new BusinessException("文章状态已变化，可能已被审核员处理，请刷新后重试");
        }
        saveHistory(id, "撤回审核");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteArticle(Long id) {
        CmsArticle existing = requireArticle(id);
        assertOwnership(existing);
        cmsArticleMapper.deleteById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchPublish(List<Long> ids) {
        LoginUser loginUser = SessionUtil.getLoginUser();
        if (!canAudit(loginUser)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "批量发布需要审核权限（主编 / 管理员）");
        }
        List<Long> validIds = filterExistingIds(ids);
        if (validIds.isEmpty()) {
            throw new BusinessException("所选文章均不存在或已删除");
        }
        int rows = cmsArticleMapper.batchUpdateStatus(validIds, ArticleStatusEnum.PUBLISHED.getCode(), LocalDateTime.now());
        if (rows == 0) {
            throw new BusinessException("批量发布失败，请刷新后重试");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchOffline(List<Long> ids) {
        List<CmsArticle> articles = loadOwnedArticles(ids);
        List<Long> targetIds = new ArrayList<>();
        for (CmsArticle article : articles) {
            if (article.getStatus() != null && OFFLINE_ALLOWED.contains(article.getStatus())) {
                targetIds.add(article.getId());
            }
        }
        if (targetIds.isEmpty()) {
            throw new BusinessException("所选文章中没有处于已发布或定时待发状态的文章");
        }
        cmsArticleMapper.batchUpdateStatus(targetIds, ArticleStatusEnum.OFFLINE.getCode(), null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchDelete(List<Long> ids) {
        List<CmsArticle> articles = loadOwnedArticles(ids);
        if (articles.isEmpty()) {
            throw new BusinessException("所选文章均不存在或已删除");
        }
        for (CmsArticle article : articles) {
            cmsArticleMapper.deleteById(article.getId());
        }
    }

    @Override
    public List<ArticleHistoryVO> listHistory(Long articleId) {
        CmsArticle existing = requireArticle(articleId);
        assertOwnership(existing);
        return cmsArticleHistoryMapper.selectHistoryByArticleId(articleId);
    }

    @Override
    public ArticleHistoryVO getHistoryDetail(Long articleId, Long historyId) {
        CmsArticle existing = requireArticle(articleId);
        assertOwnership(existing);
        CmsArticleHistory history = cmsArticleHistoryMapper.selectById(historyId);
        if (history == null || !articleId.equals(history.getArticleId())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "历史版本不存在");
        }
        return toHistoryVO(history);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rollback(Long articleId, Long historyId) {
        CmsArticle existing = requireArticle(articleId);
        assertOwnership(existing);

        CmsArticleHistory history = cmsArticleHistoryMapper.selectById(historyId);
        if (history == null || !articleId.equals(history.getArticleId())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "历史版本不存在");
        }

        boolean wasOnline = existing.getStatus() != null
                && (existing.getStatus() == ArticleStatusEnum.PUBLISHED.getCode()
                || existing.getStatus() == ArticleStatusEnum.SCHEDULED.getCode());

        CmsArticle update = new CmsArticle();
        update.setId(articleId);
        update.setTitle(history.getTitle());
        update.setSummary(history.getSummary());
        update.setCoverUrl(history.getCoverUrl());
        update.setContent(history.getContent());
        update.setVersion(existing.getVersion());
        update.setPublishTime(null);
        update.setStatus(wasOnline
                ? ArticleStatusEnum.PENDING_AUDIT.getCode()
                : ArticleStatusEnum.DRAFT.getCode());

        int rows = cmsArticleMapper.updateById(update);
        if (rows == 0) {
            throw new OptimisticLockException("文章已被他人修改，请刷新页面后重试");
        }
        saveHistory(articleId, "回滚至版本 v" + history.getVersionNum());
    }

    // ------------------------------------------------------------------
    // 私有工具方法
    // ------------------------------------------------------------------

    private static Map<String, String> buildSortable() {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("publishTime", "a.publish_time");
        map.put("viewCount", "a.view_count");
        map.put("createTime", "a.create_time");
        map.put("updateTime", "a.update_time");
        map.put("id", "a.id");
        return map;
    }

    private CmsArticle requireArticle(Long id) {
        CmsArticle article = cmsArticleMapper.selectById(id);
        if (article == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "文章不存在");
        }
        return article;
    }

    /**
     * 数据隔离校验：非特权用户只能操作自己署名的文章
     */
    private void assertOwnership(CmsArticle article) {
        if (!isPrivileged(SessionUtil.getLoginUser())) {
            Long currentUserId = SessionUtil.getCurrentUserId();
            if (currentUserId == null || !currentUserId.equals(article.getAuthorId())) {
                throw new BusinessException(ResultCode.FORBIDDEN, "无权操作他人署名的文章");
            }
        }
    }

    private void assertOwnership(Long authorId) {
        if (!isPrivileged(SessionUtil.getLoginUser())) {
            Long currentUserId = SessionUtil.getCurrentUserId();
            if (currentUserId == null || !currentUserId.equals(authorId)) {
                throw new BusinessException(ResultCode.FORBIDDEN, "无权操作他人署名的文章");
            }
        }
    }

    private List<CmsArticle> loadOwnedArticles(List<Long> ids) {
        List<CmsArticle> result = new ArrayList<>();
        if (ids == null || ids.isEmpty()) {
            return result;
        }
        boolean privileged = isPrivileged(SessionUtil.getLoginUser());
        Long currentUserId = SessionUtil.getCurrentUserId();
        for (Long id : new HashSet<>(ids)) {
            if (id == null) {
                continue;
            }
            CmsArticle article = cmsArticleMapper.selectById(id);
            if (article == null) {
                continue;
            }
            if (!privileged && (currentUserId == null || !currentUserId.equals(article.getAuthorId()))) {
                continue;
            }
            result.add(article);
        }
        return result;
    }

    private List<Long> filterExistingIds(List<Long> ids) {
        List<Long> result = new ArrayList<>();
        if (ids == null || ids.isEmpty()) {
            return result;
        }
        for (Long id : new HashSet<>(ids)) {
            if (id == null) {
                continue;
            }
            if (cmsArticleMapper.selectById(id) != null) {
                result.add(id);
            }
        }
        return result;
    }

    private void assertCategorySelectable(Long categoryId) {
        CmsCategory category = cmsCategoryMapper.selectById(categoryId);
        if (category == null) {
            throw new BusinessException("所属分类不存在，请刷新后重试");
        }
        if (category.getStatus() != null && category.getStatus() != CommonConstants.STATUS_ENABLED) {
            throw new BusinessException("所属分类已被禁用，请更换分类");
        }
    }

    /**
     * 收集指定分类及其全部子孙分类 ID，用于 IN 条件筛选
     */
    private List<Long> resolveCategoryIds(Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        List<CmsCategory> all = cmsCategoryMapper.selectAllOrdered();
        Map<Long, List<Long>> childrenMap = new HashMap<>();
        for (CmsCategory category : all) {
            if (category.getParentId() == null) {
                continue;
            }
            childrenMap.computeIfAbsent(category.getParentId(), k -> new ArrayList<>()).add(category.getId());
        }

        List<Long> result = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        Deque<Long> stack = new ArrayDeque<>();
        stack.push(categoryId);
        while (!stack.isEmpty()) {
            Long current = stack.pop();
            if (!seen.add(current)) {
                continue;
            }
            result.add(current);
            List<Long> children = childrenMap.get(current);
            if (children != null) {
                for (Long child : children) {
                    stack.push(child);
                }
            }
        }
        return result;
    }

    /**
     * 写入一条历史快照，版本号在事务内自增，避免并发覆盖
     */
    private void saveHistory(Long articleId, String remark) {
        CmsArticle current = cmsArticleMapper.selectById(articleId);
        if (current == null) {
            return;
        }
        Integer maxVersion = cmsArticleHistoryMapper.selectMaxVersionNum(articleId);
        int nextVersion = (maxVersion == null ? 0 : maxVersion) + 1;

        CmsArticleHistory history = new CmsArticleHistory();
        history.setArticleId(articleId);
        history.setVersionNum(nextVersion);
        history.setTitle(current.getTitle());
        history.setSummary(current.getSummary());
        history.setCoverUrl(current.getCoverUrl());
        history.setContent(current.getContent());
        history.setRemark(truncateHistoryRemark(remark));
        history.setCreateBy(SessionUtil.getCurrentUsernameOrSystem());
        cmsArticleHistoryMapper.insert(history);
    }

    /**
     * 封面图 URL 安全校验：仅允许单 "/" 开头站内路径或 http(s) 地址，杜绝 javascript:/data:/协议相对外链
     */
    private String normalizeSafeCoverUrl(String rawCoverUrl) {
        String url = trimToNull(rawCoverUrl);
        if (url == null) {
            return null;
        }
        if (url.length() > MAX_COVER_URL_LENGTH) {
            throw new BusinessException("封面图地址不能超过 " + MAX_COVER_URL_LENGTH + " 个字符");
        }
        String lower = url.toLowerCase();
        boolean isSafeRelative = url.startsWith("/") && !url.startsWith("//");
        boolean isHttp = lower.startsWith("http://") || lower.startsWith("https://");
        if (!isSafeRelative && !isHttp) {
            throw new BusinessException("封面图地址必须是站内路径（单 / 开头）或 http(s) 地址");
        }
        return url;
    }

    private String truncateHistoryRemark(String remark) {
        if (remark == null || remark.length() <= MAX_HISTORY_REMARK_LENGTH) {
            return remark;
        }
        return remark.substring(0, MAX_HISTORY_REMARK_LENGTH - 3) + "...";
    }

    private ArticleHistoryVO toHistoryVO(CmsArticleHistory history) {
        ArticleHistoryVO vo = new ArticleHistoryVO();
        vo.setId(history.getId());
        vo.setArticleId(history.getArticleId());
        vo.setVersionNum(history.getVersionNum());
        vo.setTitle(history.getTitle());
        vo.setSummary(history.getSummary());
        vo.setCoverUrl(history.getCoverUrl());
        vo.setContent(history.getContent());
        vo.setRemark(history.getRemark());
        vo.setCreateBy(history.getCreateBy());
        vo.setCreateTime(history.getCreateTime());
        return vo;
    }

    private boolean isPrivileged(LoginUser loginUser) {
        return loginUser != null && (loginUser.isChiefOrAdmin() || loginUser.hasPerm("cms:article:audit"));
    }

    private boolean canAudit(LoginUser loginUser) {
        return loginUser != null && (loginUser.isChiefOrAdmin() || loginUser.hasPerm("cms:article:audit"));
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
