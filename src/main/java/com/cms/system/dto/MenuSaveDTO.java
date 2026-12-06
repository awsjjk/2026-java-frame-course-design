package com.cms.system.dto;

import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;
import java.io.Serializable;

/**
 * 菜单权限新增/编辑请求参数
 */
@Data
public class MenuSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long parentId = 0L;

    @NotBlank(message = "菜单名称不能为空")
    @Size(max = 50, message = "菜单名称不能超过 50 个字符")
    private String menuName;

    @NotBlank(message = "菜单类型不能为空")
    @Pattern(regexp = "^[MCF]$", message = "菜单类型必须为 M(目录)、C(菜单) 或 F(按钮)")
    private String menuType;

    @Size(max = 200, message = "路由地址不能超过 200 个字符")
    private String path;

    @Size(max = 100, message = "权限标识不能超过 100 个字符")
    private String perms;

    @Min(value = 0, message = "排序号不能为负数")
    private Integer sortOrder = 0;

    @Min(value = 0, message = "可见状态不合法")
    @Max(value = 1, message = "可见状态不合法")
    private Integer isVisible = 1;
}
