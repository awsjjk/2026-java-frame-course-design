package com.petcare.user.model.dto;

import javax.validation.constraints.NotEmpty;
import java.util.List;

/**
 * 管理员批量逻辑删除宠物档案请求 DTO。
 */
public class PetBatchDeleteDTO {

    @NotEmpty(message = "待删除的宠物ID列表不能为空")
    private List<Long> petIds;

    public List<Long> getPetIds() {
        return petIds;
    }

    public void setPetIds(List<Long> petIds) {
        this.petIds = petIds;
    }
}
