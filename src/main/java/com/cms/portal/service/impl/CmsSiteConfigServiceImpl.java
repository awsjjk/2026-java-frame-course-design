package com.cms.portal.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cms.common.constant.ResultCode;
import com.cms.common.exception.BusinessException;
import com.cms.common.util.XssUtil;
import com.cms.portal.constant.PortalConstants;
import com.cms.portal.dto.BannerSaveDTO;
import com.cms.portal.dto.SiteConfigSaveDTO;
import com.cms.portal.entity.CmsSiteConfig;
import com.cms.portal.mapper.CmsSiteConfigMapper;
import com.cms.portal.service.CmsSiteConfigService;
import com.cms.portal.vo.SiteConfigVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 站点配置、轮播图与站内公告业务实现。
 * <p>
 * 统一维护 cms_site_config 单表多类型数据：
 * <ul>
 *     <li>site：站点名称、Logo、版权、备案、SEO 等键值配置，键受白名单约束；</li>
 *     <li>banner：首页轮播图，config_value 存图片 URL，支持跳转链接、排序与启停；</li>
 *     <li>notice：站内公告，config_value 存公告正文（入库前做 HTML 清洗）。</li>
 * </ul>
 */
@Service
public class CmsSiteConfigServiceImpl implements CmsSiteConfigService {

    private static final Logger log = LoggerFactory.getLogger(CmsSiteConfigServiceImpl.class);

    /** 站点配置值的默认长度上限（Logo 等超链接单独收紧） */
    private static final int DEFAULT_MAX_VALUE_LENGTH = 2000;

    /** Logo / 轮播图地址的最大长度，与数据库 file_url/config_value 字段容量匹配 */
    private static final int MAX_URL_LENGTH = 255;

    @Autowired
    private CmsSiteConfigMapper cmsSiteConfigMapper;

    @Override
    public Map<String, String> getSiteConfigMap() {
        List<CmsSiteConfig> rows = cmsSiteConfigMapper.selectList(
                new LambdaQueryWrapper<CmsSiteConfig>()
                        .eq(CmsSiteConfig::getType, PortalConstants.CONFIG_TYPE_SITE)
                        .orderByAsc(CmsSiteConfig::getSortOrder)
                        .orderByAsc(CmsSiteConfig::getId));

        Map<String, String> configMap = new LinkedHashMap<>();
        for (CmsSiteConfig row : rows) {
            if (StringUtils.hasText(row.getConfigKey())) {
                configMap.put(row.getConfigKey(), row.getConfigValue() == null ? "" : row.getConfigValue());
            }
        }
        // 白名单键即使尚未入库也给出空串，保证 JSP EL 取值不出现 null
        for (String key : PortalConstants.siteConfigKeys()) {
            configMap.putIfAbsent(key, "");
        }
        return configMap;
    }

    @Override
    public List<SiteConfigVO> listSiteConfigs() {
        Map<String, String> configMap = getSiteConfigMap();
        List<SiteConfigVO> items = new ArrayList<>(configMap.size());
        for (String key : PortalConstants.siteConfigKeys()) {
            SiteConfigVO vo = new SiteConfigVO();
            vo.setConfigKey(key);
            vo.setTitle(PortalConstants.siteConfigLabel(key));
            vo.setConfigValue(configMap.get(key));
            vo.setInputType(resolveInputType(key));
            vo.setSortOrder(PortalConstants.siteConfigSortOrder(key));
            items.add(vo);
        }
        return items;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveSiteConfig(SiteConfigSaveDTO dto) {
        if (dto == null || dto.getConfigs() == null || dto.getConfigs().isEmpty()) {
            throw new BusinessException("站点配置内容不能为空");
        }

        for (Map.Entry<String, String> entry : dto.getConfigs().entrySet()) {
            String key = entry.getKey();
            if (!PortalConstants.isSiteConfigKey(key)) {
                throw new BusinessException("非法的站点配置项：" + key);
            }
            String value = entry.getValue() == null ? "" : entry.getValue().trim();
            validateSiteConfigValue(key, value);
            upsertSiteConfig(key, value);
        }
        log.info("站点配置保存成功: keys={}", dto.getConfigs().keySet());
    }

    @Override
    public List<CmsSiteConfig> listBanners(String type, String keyword, Integer status) {
        String normalizedType = StringUtils.hasText(type) ? type.trim() : null;
        if (normalizedType != null && !PortalConstants.isBannerType(normalizedType)) {
            throw new BusinessException("配置类型只能为 banner(轮播图) 或 notice(站内公告)");
        }

        LambdaQueryWrapper<CmsSiteConfig> wrapper = new LambdaQueryWrapper<>();
        if (normalizedType != null) {
            wrapper.eq(CmsSiteConfig::getType, normalizedType);
        } else {
            wrapper.in(CmsSiteConfig::getType,
                    Arrays.asList(PortalConstants.CONFIG_TYPE_BANNER, PortalConstants.CONFIG_TYPE_NOTICE));
        }
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(CmsSiteConfig::getTitle, kw).or().like(CmsSiteConfig::getConfigValue, kw));
        }
        wrapper.eq(status != null, CmsSiteConfig::getStatus, status)
                .orderByAsc(CmsSiteConfig::getSortOrder)
                .orderByAsc(CmsSiteConfig::getId);
        return cmsSiteConfigMapper.selectList(wrapper);
    }

    @Override
    public CmsSiteConfig getBanner(Long id) {
        return requireBanner(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createBanner(BannerSaveDTO dto) {
        CmsSiteConfig config = new CmsSiteConfig();
        config.setType(dto.getType().trim());
        config.setConfigKey(generateConfigKey(config.getType()));
        applyBannerFields(config, dto);
        cmsSiteConfigMapper.insert(config);
        log.info("轮播/公告新增成功: id={}, type={}, title={}", config.getId(), config.getType(), config.getTitle());
        return config.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateBanner(Long id, BannerSaveDTO dto) {
        CmsSiteConfig config = requireBanner(id);
        String type = dto.getType().trim();
        if (!PortalConstants.isBannerType(type)) {
            throw new BusinessException("配置类型只能为 banner(轮播图) 或 notice(站内公告)");
        }
        config.setType(type);
        applyBannerFields(config, dto);
        cmsSiteConfigMapper.updateById(config);
        log.info("轮播/公告更新成功: id={}, title={}", id, config.getTitle());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteBanner(Long id) {
        requireBanner(id);
        cmsSiteConfigMapper.deleteById(id);
        log.info("轮播/公告删除成功: id={}", id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateBannerStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException("状态只能为 0(停用) 或 1(启用)");
        }
        CmsSiteConfig config = requireBanner(id);
        config.setStatus(status);
        cmsSiteConfigMapper.updateById(config);
    }

    @Override
    public List<CmsSiteConfig> listActiveBanners(int limit) {
        return cmsSiteConfigMapper.selectActiveByType(PortalConstants.CONFIG_TYPE_BANNER, normalizeLimit(limit));
    }

    @Override
    public List<CmsSiteConfig> listActiveNotices(int limit) {
        return cmsSiteConfigMapper.selectActiveByType(PortalConstants.CONFIG_TYPE_NOTICE, normalizeLimit(limit));
    }

    // ===================== 内部方法 =====================

    private CmsSiteConfig requireBanner(Long id) {
        if (id == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "轮播/公告配置不存在");
        }
        CmsSiteConfig config = cmsSiteConfigMapper.selectById(id);
        if (config == null || !PortalConstants.isBannerType(config.getType())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "轮播/公告配置不存在");
        }
        return config;
    }

    /**
     * 写入轮播/公告字段并做类型相关的业务校验
     */
    private void applyBannerFields(CmsSiteConfig config, BannerSaveDTO dto) {
        String type = config.getType();
        String value = dto.getConfigValue() == null ? "" : dto.getConfigValue().trim();
        if (PortalConstants.CONFIG_TYPE_BANNER.equals(type)) {
            validateImageUrl(value, "轮播图图片");
        } else {
            // 公告为纯文本，入库前剔除 HTML 标签，避免存储型 XSS
            value = XssUtil.stripHtml(value).trim();
            if (!StringUtils.hasText(value)) {
                throw new BusinessException("公告内容不能为空");
            }
            if (value.length() > DEFAULT_MAX_VALUE_LENGTH) {
                throw new BusinessException("公告内容不能超过 " + DEFAULT_MAX_VALUE_LENGTH + " 个字符");
            }
        }

        String linkUrl = StringUtils.hasText(dto.getLinkUrl()) ? dto.getLinkUrl().trim() : null;
        if (linkUrl != null) {
            validateSafeUrl(linkUrl, "跳转链接");
        }

        config.setTitle(dto.getTitle().trim());
        config.setConfigValue(value);
        config.setLinkUrl(linkUrl);
        config.setSortOrder(dto.getSortOrder() == null ? 0 : dto.getSortOrder());
        config.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
    }

    private void upsertSiteConfig(String key, String value) {
        CmsSiteConfig existing = cmsSiteConfigMapper.selectOne(new LambdaQueryWrapper<CmsSiteConfig>()
                .eq(CmsSiteConfig::getType, PortalConstants.CONFIG_TYPE_SITE)
                .eq(CmsSiteConfig::getConfigKey, key)
                .orderByAsc(CmsSiteConfig::getId)
                .last("LIMIT 1"));

        if (existing != null) {
            existing.setConfigValue(value);
            cmsSiteConfigMapper.updateById(existing);
            return;
        }
        CmsSiteConfig created = new CmsSiteConfig();
        created.setConfigKey(key);
        created.setConfigValue(value);
        created.setType(PortalConstants.CONFIG_TYPE_SITE);
        created.setTitle(PortalConstants.siteConfigLabel(key));
        created.setSortOrder(PortalConstants.siteConfigSortOrder(key));
        created.setStatus(1);
        cmsSiteConfigMapper.insert(created);
    }

    private void validateSiteConfigValue(String key, String value) {
        if ("site_logo".equals(key)) {
            if (!StringUtils.hasText(value)) {
                return;
            }
            validateImageUrl(value, "站点 Logo");
            if (value.length() > MAX_URL_LENGTH) {
                throw new BusinessException("站点 Logo 地址不能超过 " + MAX_URL_LENGTH + " 个字符");
            }
            return;
        }
        if (value.length() > DEFAULT_MAX_VALUE_LENGTH) {
            throw new BusinessException(PortalConstants.siteConfigLabel(key)
                    + " 不能超过 " + DEFAULT_MAX_VALUE_LENGTH + " 个字符");
        }
    }

    /**
     * 图片地址校验：仅允许站内相对路径或 http(s) 绝对地址，杜绝 javascript: 等危险协议
     */
    private void validateImageUrl(String url, String label) {
        if (!StringUtils.hasText(url)) {
            throw new BusinessException(label + "地址不能为空");
        }
        validateSafeUrl(url, label + "地址");
    }

    /**
     * 通用 URL 安全校验：仅允许单 "/" 开头站内路径或 http(s) 绝对地址，杜绝 javascript:/data:/协议相对外链
     */
    private void validateSafeUrl(String url, String label) {
        if (url.length() > MAX_URL_LENGTH) {
            throw new BusinessException(label + "不能超过 " + MAX_URL_LENGTH + " 个字符");
        }
        String lower = url.toLowerCase();
        boolean isSafeRelative = url.startsWith("/") && !url.startsWith("//");
        boolean isHttp = lower.startsWith("http://") || lower.startsWith("https://");
        if (!isSafeRelative && !isHttp) {
            throw new BusinessException(label + "必须是站内路径（单 / 开头）或 http(s) 地址");
        }
    }

    private String resolveInputType(String key) {
        if ("site_logo".equals(key)) {
            return "image";
        }
        if ("site_description".equals(key)) {
            return "textarea";
        }
        return "text";
    }

    private String generateConfigKey(String type) {
        return type + "_" + System.currentTimeMillis()
                + "_" + ThreadLocalRandom.current().nextInt(1000, 10000);
    }

    private int normalizeLimit(int limit) {
        if (limit < 1) {
            return 5;
        }
        return Math.min(limit, PortalConstants.MAX_PAGE_SIZE);
    }
}
