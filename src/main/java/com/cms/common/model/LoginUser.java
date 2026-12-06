package com.cms.common.model;

import com.cms.common.constant.CommonConstants;
import lombok.Data;

import java.io.Serializable;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * 存储在 HttpSession 中的当前登录用户上下文对象
 */
@Data
public class LoginUser implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long userId;
    private String username;
    private String nickname;
    private String deptName;

    /** 用户拥有的角色标识集合，如 admin / chief_editor / editor */
    private Set<String> roleKeys = new HashSet<>();

    /** 用户拥有的权限标识集合，如 cms:article:audit */
    private Set<String> perms = new HashSet<>();

    /**
     * 是否为超级管理员
     */
    public boolean isAdmin() {
        return roleKeys != null && roleKeys.contains(CommonConstants.ROLE_ADMIN);
    }

    /**
     * 是否为主编或超级管理员（拥有全局内容管理权限）
     */
    public boolean isChiefOrAdmin() {
        return isAdmin() || (roleKeys != null && roleKeys.contains(CommonConstants.ROLE_CHIEF_EDITOR));
    }

    /**
     * 是否拥有指定权限标识
     */
    public boolean hasPerm(String perm) {
        if (isAdmin()) {
            return true;
        }
        return perms != null && perms.contains(perm);
    }

    public Set<String> getRoleKeys() {
        return roleKeys == null ? Collections.emptySet() : roleKeys;
    }

    public Set<String> getPerms() {
        return perms == null ? Collections.emptySet() : perms;
    }
}
