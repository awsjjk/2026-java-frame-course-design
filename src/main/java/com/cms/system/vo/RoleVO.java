package com.cms.system.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 角色列表与详情响应视图对象
 */
@Data
public class RoleVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String roleName;
    private String roleKey;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    /** 当前绑定该角色的有效用户数 */
    private Long userCount = 0L;

    /** 详情查询时返回的已勾选菜单 ID 集合 */
    private List<Long> menuIds = new ArrayList<>();
}
