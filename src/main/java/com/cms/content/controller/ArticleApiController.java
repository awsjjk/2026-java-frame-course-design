package com.cms.content.controller;

import com.cms.common.annotation.Log;
import com.cms.common.annotation.RequiresPerm;
import com.cms.common.result.PageResult;
import com.cms.common.result.Result;
import com.cms.content.dto.ArticleSaveDTO;
import com.cms.content.dto.BatchIdsDTO;
import com.cms.content.service.ArticleService;
import com.cms.content.vo.ArticleDetailVO;
import com.cms.content.vo.ArticleHistoryVO;
import com.cms.content.vo.ArticleVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 文章采编接口（后台）
 */
@RestController
@RequestMapping("/api/admin/articles")
public class ArticleApiController {

    @Autowired
    private ArticleService articleService;

    /**
     * 多条件分页查询
     */
    @GetMapping
    @RequiresPerm("cms:article:list")
    public Result<PageResult<ArticleVO>> page(
            @RequestParam(value = "pageNum", defaultValue = "1") long pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") long pageSize,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "categoryId", required = false) Long categoryId,
            @RequestParam(value = "status", required = false) Integer status,
            @RequestParam(value = "isTop", required = false) Integer isTop,
            @RequestParam(value = "startTime", required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @RequestParam(value = "endTime", required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime,
            @RequestParam(value = "sortField", required = false) String sortField,
            @RequestParam(value = "sortDir", required = false) String sortDir) {
        return Result.ok(articleService.pageArticles(
                pageNum, pageSize, keyword, categoryId, status, isTop, startTime, endTime, sortField, sortDir));
    }

    @GetMapping("/{id}")
    @RequiresPerm("cms:article:list")
    public Result<ArticleDetailVO> detail(@PathVariable("id") Long id) {
        return Result.ok(articleService.getArticle(id));
    }

    @PostMapping
    @RequiresPerm("cms:article:add")
    @Log(module = "内容管理", action = "新增文章")
    public Result<Long> create(@Validated @RequestBody ArticleSaveDTO dto) {
        return Result.ok("文章已保存为草稿", articleService.createArticle(dto));
    }

    @PutMapping("/{id}")
    @RequiresPerm("cms:article:edit")
    @Log(module = "内容管理", action = "编辑文章")
    public Result<Void> update(@PathVariable("id") Long id,
                               @Validated @RequestBody ArticleSaveDTO dto) {
        articleService.updateArticle(id, dto);
        return Result.ok("文章保存成功", null);
    }

    @DeleteMapping("/{id}")
    @RequiresPerm("cms:article:delete")
    @Log(module = "内容管理", action = "删除文章")
    public Result<Void> delete(@PathVariable("id") Long id) {
        articleService.deleteArticle(id);
        return Result.ok("文章已移入回收站", null);
    }

    /**
     * 提交审核
     */
    @PutMapping("/{id}/submit")
    @RequiresPerm("cms:article:edit")
    @Log(module = "内容管理", action = "提交审核")
    public Result<Void> submit(@PathVariable("id") Long id) {
        articleService.submitAudit(id);
        return Result.ok("已提交审核，等待主编处理", null);
    }

    /**
     * 撤回审核（待审核 → 草稿）
     */
    @PutMapping("/{id}/withdraw")
    @RequiresPerm("cms:article:edit")
    @Log(module = "内容管理", action = "撤回审核")
    public Result<Void> withdraw(@PathVariable("id") Long id) {
        articleService.withdrawAudit(id);
        return Result.ok("已撤回审核，文章恢复为草稿状态", null);
    }

    @PostMapping("/batch-publish")
    @RequiresPerm("cms:article:batch")
    @Log(module = "内容管理", action = "批量发布文章")
    public Result<Void> batchPublish(@Validated @RequestBody BatchIdsDTO dto) {
        articleService.batchPublish(dto.getIds());
        return Result.ok("批量发布完成", null);
    }

    @PostMapping("/batch-offline")
    @RequiresPerm("cms:article:batch")
    @Log(module = "内容管理", action = "批量下架文章")
    public Result<Void> batchOffline(@Validated @RequestBody BatchIdsDTO dto) {
        articleService.batchOffline(dto.getIds());
        return Result.ok("批量下架完成", null);
    }

    @PostMapping("/batch-delete")
    @RequiresPerm("cms:article:batch")
    @Log(module = "内容管理", action = "批量删除文章")
    public Result<Void> batchDelete(@Validated @RequestBody BatchIdsDTO dto) {
        articleService.batchDelete(dto.getIds());
        return Result.ok("批量删除完成", null);
    }

    /**
     * 历史版本列表
     */
    @GetMapping("/{id}/histories")
    @RequiresPerm("cms:article:list")
    public Result<List<ArticleHistoryVO>> histories(@PathVariable("id") Long id) {
        return Result.ok(articleService.listHistory(id));
    }

    @GetMapping("/{id}/histories/{historyId}")
    @RequiresPerm("cms:article:list")
    public Result<ArticleHistoryVO> historyDetail(@PathVariable("id") Long id,
                                                  @PathVariable("historyId") Long historyId) {
        return Result.ok(articleService.getHistoryDetail(id, historyId));
    }

    @PutMapping("/{id}/rollback/{historyId}")
    @RequiresPerm("cms:article:edit")
    @Log(module = "内容管理", action = "回滚文章版本")
    public Result<Void> rollback(@PathVariable("id") Long id,
                                 @PathVariable("historyId") Long historyId) {
        articleService.rollback(id, historyId);
        return Result.ok("已回滚到指定版本", null);
    }

    /**
     * 查询参数类型不匹配（如日期格式错误、id 非数字）统一返回 400，
     * 避免被全局兜底拖成 500。
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Void> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        return Result.fail(400, "查询参数 [" + e.getName() + "] 格式不正确");
    }
}
