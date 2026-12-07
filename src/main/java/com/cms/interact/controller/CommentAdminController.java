package com.cms.interact.controller;

import com.cms.common.annotation.*;
import com.cms.common.result.*;
import com.cms.interact.dto.CommentStatusDTO;
import com.cms.interact.entity.CmsComment;
import com.cms.interact.service.CommentService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/comments")
public class CommentAdminController {
  private final CommentService service;

  public CommentAdminController(CommentService service) {
    this.service = service;
  }

  @GetMapping
  @RequiresPerm("cms:comment:list")
  public Result<PageResult<CmsComment>> list(
      @RequestParam(value = "keyword", required = false) String keyword,
      @RequestParam(value = "articleId", required = false) Long articleId,
      @RequestParam(value = "status", required = false) Integer status,
      @RequestParam(value = "pageNum", defaultValue = "1") int page,
      @RequestParam(value = "pageSize", defaultValue = "20") int size) {
    return Result.ok(service.adminList(keyword, articleId, status, page, size));
  }

  @PutMapping({"/{id}", "/{id}/status"})
  @RequiresPerm("cms:comment:manage")
  @Log(module = "互动风控", action = "评论显隐")
  public Result<Void> status(
      @PathVariable("id") Long id, @Validated @RequestBody CommentStatusDTO dto) {
    service.status(id, dto.getStatus());
    return Result.ok();
  }

  @DeleteMapping("/{id}")
  @RequiresPerm("cms:comment:manage")
  @Log(module = "互动风控", action = "删除评论")
  public Result<Void> delete(@PathVariable("id") Long id) {
    service.delete(id);
    return Result.ok();
  }
}
