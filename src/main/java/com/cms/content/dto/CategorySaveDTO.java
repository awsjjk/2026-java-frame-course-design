package com.cms.content.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

/**
 * 分类新增 / 编辑入参
 */
@Data
public class CategorySaveDTO {

    @NotBlank(message = "分类名称不能为空")
    @Size(max = 100, message = "分类名称长度不能超过 100 个字符")
    private String name;

    /** 父分类 ID，顶级分类传 0 或不传 */
    private Long parentId;

    @Size(max = 300, message = "分类描述长度不能超过 300 个字符")
    private String description;

    /** 排序号，升序排列 */
    private Integer sortOrder;

    /** 状态：1 启用，0 禁用，默认启用 */
    private Integer status;
}
