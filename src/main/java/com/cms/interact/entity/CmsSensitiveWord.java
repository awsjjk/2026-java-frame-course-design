package com.cms.interact.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 敏感词库实体（对应表 cms_sensitive_word）
 */
@Data
@TableName("cms_sensitive_word")
public class CmsSensitiveWord implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String word;

    private String replaceChar;

    /** 策略：1 替换为指定字符，2 直接拦截拒绝 */
    private Integer strategy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
