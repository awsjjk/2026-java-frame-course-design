package com.cms.content.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 文章主表实体（对应表 cms_article）
 * 集成 MyBatis-Plus 乐观锁(@Version)、逻辑删除(@TableLogic)与自动填充(@TableField)
 */
@Data
@TableName("cms_article")
public class CmsArticle implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;

    private String summary;

    private String coverUrl;

    private String content;

    private Long categoryId;

    private String tags;

    private Long authorId;

    /** 状态：0 草稿、1 待审核、2 已发布、3 已驳回、4 定时待发、5 已下架 */
    private Integer status;

    /** 是否置顶：0 否，1 是 */
    private Integer isTop;

    private LocalDateTime publishTime;

    private LocalDateTime expireTime;

    private Integer viewCount;

    /** 乐观锁版本号 */
    @Version
    private Integer version;

    /** 逻辑删除：0 正常，1 回收站 */
    @TableLogic
    private Integer isDeleted;

    @TableField(fill = FieldFill.INSERT)
    private String createBy;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
