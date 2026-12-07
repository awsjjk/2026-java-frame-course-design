package com.cms.content.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 审核通过入参。
 * <p>
 * publishTime 为空或早于当前时间时立即发布（状态 2）；
 * 传入未来时间则进入定时待发（状态 4），由定时任务扫描后自动上线。
 */
@Data
public class AuditPassDTO {

    private LocalDateTime publishTime;
}
