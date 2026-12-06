package com.cms.content.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 文章审核记录实体（对应表 cms_audit_record）
 */
@Data
@TableName("cms_audit_record")
public class CmsAuditRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long articleId;

    private Long auditorId;

    /** 审核结果：1 通过，0 驳回 */
    private Integer auditResult;

    private String remark;

    private LocalDateTime auditTime;
}
