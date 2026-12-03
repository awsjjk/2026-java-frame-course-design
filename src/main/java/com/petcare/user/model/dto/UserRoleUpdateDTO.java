package com.petcare.user.model.dto;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * 管理员分配/修改用户角色请求 DTO。
 */
public class UserRoleUpdateDTO {

    @NotNull(message = "目标角色ID不能为空")
    private Long roleId;

    @Size(max = 128, message = "医生擅长科室/职称长度不能超过128个字符")
    private String specialty;

    public Long getRoleId() {
        return roleId;
    }

    public void setRoleId(Long roleId) {
        this.roleId = roleId;
    }

    public String getSpecialty() {
        return specialty;
    }

    public void setSpecialty(String specialty) {
        this.specialty = specialty;
    }
}
