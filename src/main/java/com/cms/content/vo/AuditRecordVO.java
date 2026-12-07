package com.cms.content.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 审核记录 VO（审核时间线节点）
 */
@Data
public class AuditRecordVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long articleId;

    private Long auditorId;

    /** 审核人昵称（联表 sys_user.nickname） */
    private String auditorName;

    /** 审核结果：1 通过，0 驳回 */
    private Integer auditResult;

    private String remark;

    private LocalDateTime auditTime;
}
