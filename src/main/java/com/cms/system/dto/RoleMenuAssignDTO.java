package com.cms.system.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

/**
 * 角色菜单权限分配请求参数
 */
@Data
public class RoleMenuAssignDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "菜单权限列表不能为空")
    private List<Long> menuIds;
}
