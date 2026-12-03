package com.petcare.user.model.dto;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 管理员批量启用/禁用用户请求 DTO。
 */
public class UserBatchStatusDTO {

    @NotEmpty(message = "待操作的用户ID列表不能为空")
    private List<Long> userIds;

    @NotNull(message = "目标状态不能为空")
    @Min(value = 0, message = "状态值只能为0(禁用)或1(正常)")
    @Max(value = 1, message = "状态值只能为0(禁用)或1(正常)")
    private Integer status;

    public List<Long> getUserIds() {
        return userIds;
    }

    public void setUserIds(List<Long> userIds) {
        this.userIds = userIds;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }
}
