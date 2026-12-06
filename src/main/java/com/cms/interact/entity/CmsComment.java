package com.cms.interact.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 文章评论实体（对应表 cms_comment）
 */
@Data
@TableName("cms_comment")
public class CmsComment implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long articleId;

    private Long parentId;

    private String replyToNickname;

    private String nickname;

    private String content;

    /** 状态：1 正常显示，0 隐藏 */
    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 楼中楼二级回复列表（非数据库字段） */
    @TableField(exist = false)
    private List<CmsComment> replies = new ArrayList<>();
}
