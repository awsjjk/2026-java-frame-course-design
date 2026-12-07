package com.cms.content.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

/**
 * 审核驳回入参（驳回理由必填）
 */
@Data
public class AuditRejectDTO {

    @NotBlank(message = "驳回理由不能为空")
    @Size(min = 5, max = 500, message = "驳回理由长度需在 5~500 个字符之间")
    private String remark;
}
