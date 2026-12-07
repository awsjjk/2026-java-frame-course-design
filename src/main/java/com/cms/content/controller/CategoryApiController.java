package com.cms.content.controller;

import com.cms.common.annotation.Log;
import com.cms.common.annotation.RequiresPerm;
import com.cms.common.result.Result;
import com.cms.content.dto.CategorySaveDTO;
import com.cms.content.dto.CategoryStatusDTO;
import com.cms.content.service.CategoryService;
import com.cms.content.vo.CategoryVO;
import org.springframework.beans.factory.annotation.Autowired;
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

import java.util.List;

/**
 * 内容分类管理接口（后台）
 */
@RestController
@RequestMapping("/api/admin/categories")
public class CategoryApiController {

    @Autowired
    private CategoryService categoryService;

    /**
     * 分类树查询。
     * onlyEnabled=true 时只返回启用分类，供文章编辑下拉与门户导航复用。
     */
    @GetMapping
    @RequiresPerm("cms:category:list")
    public Result<List<CategoryVO>> tree(@RequestParam(value = "onlyEnabled", defaultValue = "false") boolean onlyEnabled) {
        return Result.ok(categoryService.listTree(onlyEnabled));
    }

    @PostMapping
    @RequiresPerm("cms:category:add")
    @Log(module = "内容管理", action = "新增分类")
    public Result<Long> create(@Validated @RequestBody CategorySaveDTO dto) {
        return Result.ok("分类创建成功", categoryService.createCategory(dto));
    }

    @PutMapping("/{id}")
    @RequiresPerm("cms:category:edit")
    @Log(module = "内容管理", action = "编辑分类")
    public Result<Void> update(@PathVariable("id") Long id,
                               @Validated @RequestBody CategorySaveDTO dto) {
        categoryService.updateCategory(id, dto);
        return Result.ok("分类更新成功", null);
    }

    @PutMapping("/{id}/status")
    @RequiresPerm("cms:category:status")
    @Log(module = "内容管理", action = "分类启停")
    public Result<Void> updateStatus(@PathVariable("id") Long id,
                                     @Validated @RequestBody CategoryStatusDTO dto) {
        categoryService.updateStatus(id, dto.getStatus());
        return Result.ok(dto.getStatus() == 1 ? "分类已启用" : "分类已禁用", null);
    }

    @DeleteMapping("/{id}")
    @RequiresPerm("cms:category:delete")
    @Log(module = "内容管理", action = "删除分类")
    public Result<Void> delete(@PathVariable("id") Long id) {
        categoryService.deleteCategory(id);
        return Result.ok("分类删除成功", null);
    }

    /**
     * 路径 / 查询参数类型不匹配统一返回 400
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Void> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        return Result.fail(400, "参数 [" + e.getName() + "] 格式不正确");
    }
}
