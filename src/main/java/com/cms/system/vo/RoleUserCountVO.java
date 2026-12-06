package com.cms.system.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 角色绑定用户数统计映射对象
 */
@Data
public class RoleUserCountVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long roleId;
    private Long userCount;
}
