package com.cms.portal.controller.api;

import com.cms.common.annotation.Log;
import com.cms.common.annotation.RequiresPerm;
import com.cms.common.constant.Logical;
import com.cms.common.result.PageResult;
import com.cms.common.result.Result;
import com.cms.portal.service.CmsMediaService;
import com.cms.portal.vo.MediaReferenceVO;
import com.cms.portal.vo.MediaUploadResultVO;
import com.cms.portal.vo.MediaVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 统一媒资素材库 RESTful API 控制器。
 * <p>
 * 提供上传（MD5 秒传）、分页检索、详情、引用检测与删除能力，全部接口受 AOP 权限切面保护。
 */
@RestController
@RequestMapping("/api/admin/media")
public class MediaApiController {

    @Autowired
    private CmsMediaService cmsMediaService;

    /**
     * 上传素材（multipart/form-data）
     *
     * @param file  上传文件
     * @param group 素材分组，可为空
     */
    @PostMapping("/upload")
    @RequiresPerm("cms:media:upload")
    @Log(module = "媒资素材库", action = "上传素材")
    public Result<MediaUploadResultVO> upload(@RequestParam("file") MultipartFile file,
                                              @RequestParam(value = "group", required = false) String group) {
        MediaUploadResultVO result = cmsMediaService.upload(file, group);
        return Result.ok(result.getMessage(), result);
    }

    /**
     * 素材分页检索
     */
    @GetMapping("/page")
    @RequiresPerm("cms:media:list")
    public Result<PageResult<MediaVO>> page(@RequestParam(value = "fileType", required = false) String fileType,
                                            @RequestParam(value = "group", required = false) String group,
                                            @RequestParam(value = "keyword", required = false) String keyword,
                                            @RequestParam(value = "pageNum", defaultValue = "1") long pageNum,
                                            @RequestParam(value = "pageSize", defaultValue = "12") long pageSize) {
        return Result.ok(cmsMediaService.pageMedia(fileType, group, keyword, pageNum, pageSize));
    }

    /**
     * 素材详情
     */
    @GetMapping("/{id}")
    @RequiresPerm("cms:media:list")
    public Result<MediaVO> detail(@PathVariable("id") Long id) {
        return Result.ok(cmsMediaService.getMedia(id));
    }

    /**
     * 引用检测：删除前查询素材被文章与站点配置引用的数量
     */
    @GetMapping("/{id}/references")
    @RequiresPerm(value = {"cms:media:delete", "cms:media:list"}, logical = Logical.OR)
    public Result<MediaReferenceVO> references(@PathVariable("id") Long id) {
        return Result.ok(cmsMediaService.checkReferences(id));
    }

    /**
     * 删除单个素材（存在引用时返回 400 并提示引用数量）
     */
    @DeleteMapping("/{id}")
    @RequiresPerm("cms:media:delete")
    @Log(module = "媒资素材库", action = "删除素材")
    public Result<Void> delete(@PathVariable("id") Long id) {
        cmsMediaService.deleteMedia(id);
        return Result.ok("素材已删除", null);
    }

    /**
     * 批量删除素材（任一素材被引用则整批拒绝）
     */
    @DeleteMapping("/batch")
    @RequiresPerm("cms:media:delete")
    @Log(module = "媒资素材库", action = "批量删除素材")
    public Result<Void> deleteBatch(@RequestBody List<Long> ids) {
        cmsMediaService.deleteBatch(ids);
        return Result.ok("所选素材已删除", null);
    }
}
