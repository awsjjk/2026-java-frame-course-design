package com.cms.system.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 用户-角色批量联表查询结果映射对象
 */
@Data
public class UserRoleVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long userId;
    private Long roleId;
    private String roleName;
    private String roleKey;
}
