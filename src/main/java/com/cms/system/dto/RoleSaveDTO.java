package com.cms.system.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;
import java.io.Serializable;
import java.util.List;

/**
 * 角色新增/编辑请求参数
 */
@Data
public class RoleSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "角色名称不能为空")
    @Size(max = 50, message = "角色名称不能超过 50 个字符")
    private String roleName;

    @NotBlank(message = "角色标识不能为空")
    @Pattern(regexp = "^[a-zA-Z0-9_]{2,50}$", message = "角色标识须为 2~50 位字母、数字或下划线")
    private String roleKey;

    @Size(max = 200, message = "备注不能超过 200 个字符")
    private String remark;

    /** 可选：创建或编辑时同步分配的菜单权限 ID 集合 */
    private List<Long> menuIds;
}
