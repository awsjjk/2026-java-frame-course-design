package com.cms.portal.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cms.portal.entity.CmsSiteConfig;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 站点配置 / 轮播图 / 公告 Mapper（对应表 cms_site_config）
 */
public interface CmsSiteConfigMapper extends BaseMapper<CmsSiteConfig> {

    /**
     * 查询指定类型下启用中的配置，按排序号升序（门户首页轮播、公告条使用）
     *
     * @param type  配置类型：banner / notice
     * @param limit 最大返回条数
     * @return 配置列表
     */
    List<CmsSiteConfig> selectActiveByType(@Param("type") String type, @Param("limit") int limit);
}
