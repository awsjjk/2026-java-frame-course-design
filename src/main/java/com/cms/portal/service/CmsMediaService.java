package com.cms.portal.service;

import com.cms.common.result.PageResult;
import com.cms.portal.vo.MediaReferenceVO;
import com.cms.portal.vo.MediaUploadResultVO;
import com.cms.portal.vo.MediaVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 统一媒资素材库业务接口。
 * <p>
 * 核心能力：白名单校验上传、MD5 秒传去重、UUID 重命名落盘、引用检测删除。
 */
public interface CmsMediaService {

    /**
     * 上传素材。
     * <p>
     * 1. 校验后缀白名单与类型对应的大小上限（图片 10MB / pdf 20MB / mp4 100MB）；
     * 2. 计算文件 MD5，若素材库已存在相同 MD5 则直接复用（秒传，不重复落盘）；
     * 3. 否则以 UUID 重命名并存入 uploads/yyyy/MM/dd 日期子目录后落库。
     *
     * @param file  上传文件
     * @param group 素材分组，为空时归入“默认分组”
     * @return 上传结果（instantUpload = true 表示命中秒传）
     */
    MediaUploadResultVO upload(MultipartFile file, String group);

    /**
     * 素材分页检索
     *
     * @param fileType   文件类型过滤：image / pdf / video，为空不限
     * @param mediaGroup 素材分组过滤，为空不限
     * @param keyword    文件名模糊关键词，为空不限
     * @param pageNum    页码（从 1 开始）
     * @param pageSize   每页条数（服务端上限 50）
     * @return 分页结果
     */
    PageResult<MediaVO> pageMedia(String fileType, String mediaGroup, String keyword, long pageNum, long pageSize);

    /**
     * 查询素材详情
     *
     * @param id 素材 ID
     * @return 素材视图对象
     */
    MediaVO getMedia(Long id);

    /**
     * 引用检测：统计文章封面/正文与站点配置对该素材的引用情况
     *
     * @param id 素材 ID
     * @return 引用检测结果
     */
    MediaReferenceVO checkReferences(Long id);

    /**
     * 删除单个素材（存在引用时拒绝删除并提示引用数量）
     *
     * @param id 素材 ID
     */
    void deleteMedia(Long id);

    /**
     * 批量删除素材（任一素材存在引用则整批拒绝，保证操作原子性）
     *
     * @param ids 素材 ID 列表
     */
    void deleteBatch(List<Long> ids);
}
