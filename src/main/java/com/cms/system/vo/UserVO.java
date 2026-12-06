package com.cms.system.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 系统用户列表与详情响应视图对象（不含密码密文）
 */
@Data
public class UserVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String username;
    private String nickname;
    private String deptName;
    private String email;
    private String phone;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    /** 关联的角色 ID 列表 */
    private List<Long> roleIds = new ArrayList<>();

    /** 关联的角色标签列表（通过批量 IN 查询回填，无 N+1） */
    private List<UserRoleVO> roles = new ArrayList<>();
}
