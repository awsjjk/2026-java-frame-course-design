package com.cms.interact.controller;

import com.cms.common.result.*;
import com.cms.interact.dto.CommentSaveDTO;
import com.cms.interact.entity.CmsComment;
import com.cms.interact.service.CommentService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/portal/comments")
public class PortalCommentController {
  private final CommentService service;

  public PortalCommentController(CommentService service) {
    this.service = service;
  }

  @GetMapping
  public Result<PageResult<CmsComment>> list(
      @RequestParam("articleId") Long articleId,
      @RequestParam(value = "pageNum", defaultValue = "1") int page,
      @RequestParam(value = "pageSize", defaultValue = "10") int size) {
    return Result.ok(service.publicList(articleId, page, size));
  }

  @PostMapping
  public Result<Long> create(@Validated @RequestBody CommentSaveDTO dto) {
    return Result.ok("评论发表成功", service.create(dto));
  }
}
