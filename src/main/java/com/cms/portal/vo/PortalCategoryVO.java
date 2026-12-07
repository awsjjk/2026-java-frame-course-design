package com.cms.portal.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 门户分类树节点视图对象。
 * <p>
 * 单条 SQL 一次性拉取全部启用分类后，在 Service 层以 O(N) 内存组装成无限级树，
 * 避免递归逐层查库造成的 N+1 性能问题。
 */
@Data
public class PortalCategoryVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long parentId;

    private String name;

    private String description;

    /** 子分类（内存组装，非数据库字段） */
    private List<PortalCategoryVO> children = new ArrayList<>();
}
