package com.cms.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 菜单与权限实体（对应表 sys_menu）
 */
@Data
@TableName("sys_menu")
public class SysMenu implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long parentId;

    private String menuName;

    /** 类型：M 目录、C 菜单、F 按钮 */
    private String menuType;

    private String path;

    /** 细粒度权限标识，如 cms:article:audit */
    private String perms;

    private Integer sortOrder;

    /** 是否可见：1 显示，0 隐藏 */
    private Integer isVisible;

    /** 内存建树时的子菜单列表（非数据库字段） */
    @TableField(exist = false)
    private List<SysMenu> children = new ArrayList<>();
}
