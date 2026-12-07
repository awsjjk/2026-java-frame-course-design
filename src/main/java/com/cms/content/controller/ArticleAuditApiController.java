package com.cms.content.controller;

import com.cms.common.annotation.Log;
import com.cms.common.annotation.RequiresPerm;
import com.cms.common.result.PageResult;
import com.cms.common.result.Result;
import com.cms.content.dto.AuditPassDTO;
import com.cms.content.dto.AuditRejectDTO;
import com.cms.content.service.ArticleAuditService;
import com.cms.content.vo.ArticleDetailVO;
import com.cms.content.vo.ArticleVO;
import com.cms.content.vo.AuditRecordVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 文章审核接口（审核台）
 */
@RestController
@RequestMapping("/api/admin/audits")
public class ArticleAuditApiController {

    @Autowired
    private ArticleAuditService articleAuditService;

    @GetMapping
    @RequiresPerm("cms:article:audit")
    public Result<PageResult<ArticleVO>> page(
            @RequestParam(value = "pageNum", defaultValue = "1") long pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") long pageSize,
            @RequestParam(value = "keyword", required = false) String keyword) {
        return Result.ok(articleAuditService.pagePendingAudits(pageNum, pageSize, keyword));
    }

    @GetMapping("/{articleId}")
    @RequiresPerm("cms:article:audit")
    public Result<ArticleDetailVO> detail(@PathVariable("articleId") Long articleId) {
        return Result.ok(articleAuditService.getAuditDetail(articleId));
    }

    @GetMapping("/{articleId}/records")
    @RequiresPerm("cms:article:audit")
    public Result<List<AuditRecordVO>> records(@PathVariable("articleId") Long articleId) {
        return Result.ok(articleAuditService.listAuditRecords(articleId));
    }

    @PutMapping("/{articleId}/pass")
    @RequiresPerm("cms:article:audit")
    @Log(module = "内容审核", action = "审核通过")
    public Result<Void> pass(@PathVariable("articleId") Long articleId,
                             @RequestBody(required = false) AuditPassDTO dto) {
        articleAuditService.pass(articleId, dto == null ? null : dto.getPublishTime());
        return Result.ok("审核通过", null);
    }

    @PutMapping("/{articleId}/reject")
    @RequiresPerm("cms:article:audit")
    @Log(module = "内容审核", action = "审核驳回")
    public Result<Void> reject(@PathVariable("articleId") Long articleId,
                               @Validated @RequestBody AuditRejectDTO dto) {
        articleAuditService.reject(articleId, dto.getRemark());
        return Result.ok("已驳回，作者可修改后重新提交", null);
    }
}
