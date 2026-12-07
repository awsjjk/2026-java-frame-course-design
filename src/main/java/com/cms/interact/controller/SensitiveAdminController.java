package com.cms.interact.controller;

import com.cms.common.annotation.*;
import com.cms.common.result.*;
import com.cms.interact.dto.*;
import com.cms.interact.entity.CmsSensitiveWord;
import com.cms.interact.service.SensitiveWordService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/sensitive")
public class SensitiveAdminController {
  private final SensitiveWordService service;

  public SensitiveAdminController(SensitiveWordService service) {
    this.service = service;
  }

  @GetMapping
  @RequiresPerm("cms:sensitive:list")
  public Result<PageResult<CmsSensitiveWord>> list(
      @RequestParam(value = "keyword", required = false) String keyword,
      @RequestParam(value = "pageNum", defaultValue = "1") int page,
      @RequestParam(value = "pageSize", defaultValue = "20") int size) {
    return Result.ok(service.list(keyword, page, size));
  }

  @PostMapping
  @RequiresPerm("cms:sensitive:manage")
  @Log(module = "互动风控", action = "新增敏感词")
  public Result<Long> create(@Validated @RequestBody SensitiveSaveDTO dto) {
    return Result.ok(service.save(null, dto));
  }

  @PutMapping("/{id}")
  @RequiresPerm("cms:sensitive:manage")
  @Log(module = "互动风控", action = "编辑敏感词")
  public Result<Long> update(
      @PathVariable("id") Long id, @Validated @RequestBody SensitiveSaveDTO dto) {
    return Result.ok(service.save(id, dto));
  }

  @DeleteMapping("/{id}")
  @RequiresPerm("cms:sensitive:manage")
  @Log(module = "互动风控", action = "删除敏感词")
  public Result<Void> delete(@PathVariable("id") Long id) {
    service.delete(id);
    return Result.ok();
  }

  @PostMapping("/import")
  @RequiresPerm("cms:sensitive:manage")
  @Log(module = "互动风控", action = "批量导入敏感词")
  public Result<Integer> importWords(@Validated @RequestBody SensitiveImportDTO dto) {
    return Result.ok(service.importWords(dto.getWords()));
  }
}
