package com.cms.portal.controller.api;

import com.cms.common.annotation.Log;
import com.cms.common.annotation.RequiresPerm;
import com.cms.common.result.Result;
import com.cms.portal.dto.BannerSaveDTO;
import com.cms.portal.dto.BannerStatusDTO;
import com.cms.portal.entity.CmsSiteConfig;
import com.cms.portal.service.CmsSiteConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 轮播图与站内公告管理 RESTful API 控制器。
 * <p>
 * 轮播图（banner）与公告（notice）共用 cms_site_config 表，通过 type 参数区分。
 */
@RestController
@RequestMapping("/api/admin/banners")
public class BannerApiController {

    @Autowired
    private CmsSiteConfigService cmsSiteConfigService;

    /**
     * 轮播图 / 公告列表
     *
     * @param type    banner / notice，为空时两者都查
     * @param keyword 标题或内容关键词
     * @param status  1 启用 / 0 停用
     */
    @GetMapping
    @RequiresPerm("cms:site:banner")
    public Result<List<CmsSiteConfig>> list(@RequestParam(value = "type", required = false) String type,
                                            @RequestParam(value = "keyword", required = false) String keyword,
                                            @RequestParam(value = "status", required = false) Integer status) {
        return Result.ok(cmsSiteConfigService.listBanners(type, keyword, status));
    }

    /**
     * 轮播图 / 公告详情
     */
    @GetMapping("/{id}")
    @RequiresPerm("cms:site:banner")
    public Result<CmsSiteConfig> detail(@PathVariable("id") Long id) {
        return Result.ok(cmsSiteConfigService.getBanner(id));
    }

    /**
     * 新增轮播图 / 公告
     */
    @PostMapping
    @RequiresPerm("cms:site:banner")
    @Log(module = "轮播与公告", action = "新增轮播/公告")
    public Result<Map<String, Long>> create(@Valid @RequestBody BannerSaveDTO dto) {
        Long id = cmsSiteConfigService.createBanner(dto);
        return Result.ok("新增成功", Collections.singletonMap("id", id));
    }

    /**
     * 编辑轮播图 / 公告
     */
    @PutMapping("/{id}")
    @RequiresPerm("cms:site:banner")
    @Log(module = "轮播与公告", action = "编辑轮播/公告")
    public Result<Void> update(@PathVariable("id") Long id, @Valid @RequestBody BannerSaveDTO dto) {
        cmsSiteConfigService.updateBanner(id, dto);
        return Result.ok("保存成功", null);
    }

    /**
     * 启用 / 停用轮播图或公告
     */
    @PutMapping("/{id}/status")
    @RequiresPerm("cms:site:banner")
    @Log(module = "轮播与公告", action = "切换轮播/公告状态")
    public Result<Void> updateStatus(@PathVariable("id") Long id, @Valid @RequestBody BannerStatusDTO dto) {
        cmsSiteConfigService.updateBannerStatus(id, dto.getStatus());
        return Result.ok("状态已更新", null);
    }

    /**
     * 删除轮播图 / 公告
     */
    @DeleteMapping("/{id}")
    @RequiresPerm("cms:site:banner")
    @Log(module = "轮播与公告", action = "删除轮播/公告")
    public Result<Void> delete(@PathVariable("id") Long id) {
        cmsSiteConfigService.deleteBanner(id);
        return Result.ok("删除成功", null);
    }
}
