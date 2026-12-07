package com.cms.portal.service;

import com.cms.portal.dto.BannerSaveDTO;
import com.cms.portal.dto.SiteConfigSaveDTO;
import com.cms.portal.entity.CmsSiteConfig;
import com.cms.portal.vo.SiteConfigVO;

import java.util.List;
import java.util.Map;

/**
 * 站点配置、轮播图与站内公告业务接口。
 * <p>
 * 三类数据共用 cms_site_config 表，通过 type 字段区分（site / banner / notice）。
 */
public interface CmsSiteConfigService {

    /**
     * 获取站点信息键值对（含白名单中尚未入库的键，值以空串兜底）
     *
     * @return 站点配置 Map
     */
    Map<String, String> getSiteConfigMap();

    /**
     * 获取后台站点配置表单所需的配置项列表（含中文标签与控件类型）
     *
     * @return 配置项列表
     */
    List<SiteConfigVO> listSiteConfigs();

    /**
     * 保存站点信息（仅允许 PortalConstants 白名单内的配置键，不存在则新增）
     *
     * @param dto 站点配置提交参数
     */
    void saveSiteConfig(SiteConfigSaveDTO dto);

    /**
     * 查询轮播图 / 公告列表（后台管理）
     *
     * @param type    类型：banner / notice，为空时两者都查
     * @param keyword 标题或内容模糊关键词
     * @param status  状态：1 启用 / 0 停用，为空不限
     * @return 配置列表（按排序号升序）
     */
    List<CmsSiteConfig> listBanners(String type, String keyword, Integer status);

    /**
     * 查询单条轮播图 / 公告
     *
     * @param id 配置 ID
     * @return 配置实体
     */
    CmsSiteConfig getBanner(Long id);

    /**
     * 新增轮播图 / 公告
     *
     * @param dto 提交参数
     * @return 新增记录 ID
     */
    Long createBanner(BannerSaveDTO dto);

    /**
     * 编辑轮播图 / 公告
     *
     * @param id  配置 ID
     * @param dto 提交参数
     */
    void updateBanner(Long id, BannerSaveDTO dto);

    /**
     * 删除轮播图 / 公告
     *
     * @param id 配置 ID
     */
    void deleteBanner(Long id);

    /**
     * 切换轮播图 / 公告启用状态
     *
     * @param id     配置 ID
     * @param status 目标状态：1 启用 / 0 停用
     */
    void updateBannerStatus(Long id, Integer status);

    /**
     * 门户首页：查询启用中的轮播图
     *
     * @param limit 最大条数
     * @return 轮播图列表
     */
    List<CmsSiteConfig> listActiveBanners(int limit);

    /**
     * 门户首页：查询启用中的站内公告
     *
     * @param limit 最大条数
     * @return 公告列表
     */
    List<CmsSiteConfig> listActiveNotices(int limit);
}
