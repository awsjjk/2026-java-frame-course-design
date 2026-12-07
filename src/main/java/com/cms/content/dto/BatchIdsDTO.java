package com.cms.content.dto;

import lombok.Data;

import javax.validation.constraints.NotEmpty;
import java.util.List;

/**
 * 批量操作入参（批量发布 / 批量下架 / 批量删除）
 */
@Data
public class BatchIdsDTO {

    @NotEmpty(message = "请至少选择一条记录")
    private List<Long> ids;
}
