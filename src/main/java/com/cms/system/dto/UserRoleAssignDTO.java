package com.cms.system.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

/**
 * 用户角色分配请求参数
 */
@Data
public class UserRoleAssignDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "角色列表不能为空")
    private List<Long> roleIds;
}
