package com.cms.content.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 分类树节点 VO（无限级，内存组装）
 */
@Data
public class CategoryVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long parentId;

    private String name;

    private String description;

    private Integer sortOrder;

    /** 状态：1 启用，0 禁用 */
    private Integer status;

    /** 子分类列表（非数据库字段） */
    private List<CategoryVO> children = new ArrayList<>();
}
