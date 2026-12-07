package com.cms.interact.controller;

import com.cms.common.annotation.*;
import com.cms.common.result.*;
import com.cms.interact.dto.InteractIdsDTO;
import com.cms.interact.service.RecycleService;
import com.cms.interact.vo.ArticleRecycleVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/recycle/articles")
public class RecycleAdminController {
  private final RecycleService service;

  public RecycleAdminController(RecycleService service) {
    this.service = service;
  }

  @GetMapping
  @RequiresPerm("cms:recycle:list")
  public Result<PageResult<ArticleRecycleVO>> list(
      @RequestParam(value = "keyword", required = false) String keyword,
      @RequestParam(value = "pageNum", defaultValue = "1") int page,
      @RequestParam(value = "pageSize", defaultValue = "20") int size) {
    return Result.ok(service.list(keyword, page, size));
  }

  @PostMapping("/restore")
  @RequiresPerm("cms:recycle:manage")
  @Log(module = "内容回收站", action = "恢复文章为草稿")
  public Result<Integer> restore(@Validated @RequestBody InteractIdsDTO dto) {
    return Result.ok(service.restore(dto.getIds()));
  }

  @DeleteMapping("/permanent")
  @RequiresPerm("cms:recycle:manage")
  @Log(module = "内容回收站", action = "彻底删除文章")
  public Result<Integer> permanent(@Validated @RequestBody InteractIdsDTO dto) {
    return Result.ok(service.permanent(dto.getIds()));
  }
}
