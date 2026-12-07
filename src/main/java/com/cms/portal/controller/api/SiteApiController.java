package com.cms.portal.controller.api;

import com.cms.common.annotation.Log;
import com.cms.common.annotation.RequiresPerm;
import com.cms.common.result.Result;
import com.cms.portal.dto.SiteConfigSaveDTO;
import com.cms.portal.service.CmsSiteConfigService;
import com.cms.portal.vo.SiteConfigVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

/**
 * 站点信息配置 RESTful API 控制器。
 * <p>
 * 仅维护 type = site 的键值配置（站点名称、Logo、版权、备案、SEO 等），
 * 配置键受 {@link com.cms.portal.constant.PortalConstants#siteConfigLabels()} 白名单约束。
 */
@RestController
@RequestMapping("/api/admin/site")
public class SiteApiController {

    @Autowired
    private CmsSiteConfigService cmsSiteConfigService;

    /**
     * 查询站点配置项（含中文标签与控件类型，供后台表单直接渲染）
     */
    @GetMapping("/config")
    @RequiresPerm("cms:site:config")
    public Result<List<SiteConfigVO>> getConfig() {
        return Result.ok(cmsSiteConfigService.listSiteConfigs());
    }

    /**
     * 保存站点配置（按白名单键批量 upsert）
     */
    @PutMapping("/config")
    @RequiresPerm("cms:site:config")
    @Log(module = "站点配置", action = "保存站点信息")
    public Result<Void> saveConfig(@Valid @RequestBody SiteConfigSaveDTO dto) {
        cmsSiteConfigService.saveSiteConfig(dto);
        return Result.ok("站点配置已保存", null);
    }
}
