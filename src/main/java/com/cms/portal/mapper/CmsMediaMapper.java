package com.cms.portal.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cms.portal.entity.CmsMedia;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 统一媒资素材 Mapper
 * <p>
 * 除 MyBatis-Plus 通用 CRUD 外，提供“引用检测”自定义 SQL：
 * 删除素材前需确认 cms_article 封面/正文以及 cms_site_config（Logo、轮播图）是否仍在使用。
 */
public interface CmsMediaMapper extends BaseMapper<CmsMedia> {

    /**
     * 统计引用该素材 URL 的文章数量（封面图或正文内联图片）
     *
     * @param fileUrl 素材访问 URL
     * @return 文章数量
     */
    int countArticleReferences(@Param("fileUrl") String fileUrl);

    /**
     * 查询引用该素材 URL 的文章标题（最多 5 条，用于前端提示）
     *
     * @param fileUrl 素材访问 URL
     * @return 文章标题列表
     */
    List<String> selectArticleRefTitles(@Param("fileUrl") String fileUrl);

    /**
     * 统计引用该素材 URL 的站点配置数量（站点 Logo、轮播图）
     *
     * @param fileUrl 素材访问 URL
     * @return 配置数量
     */
    int countSiteConfigReferences(@Param("fileUrl") String fileUrl);
}
