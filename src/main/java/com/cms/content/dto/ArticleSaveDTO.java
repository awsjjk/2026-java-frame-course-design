package com.cms.content.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.time.LocalDateTime;

/**
 * 文章保存（新增 / 编辑）入参
 */
@Data
public class ArticleSaveDTO {

    /** 文章 ID：新增时为空，编辑时必填 */
    private Long id;

    @NotBlank(message = "文章标题不能为空")
    @Size(max = 150, message = "文章标题长度不能超过 150 个字符")
    private String title;

    @Size(max = 500, message = "文章摘要长度不能超过 500 个字符")
    private String summary;

    @Size(max = 255, message = "封面图地址长度不能超过 255 个字符")
    private String coverUrl;

    @NotBlank(message = "文章正文不能为空")
    private String content;

    @NotNull(message = "所属分类不能为空")
    private Long categoryId;

    @Size(max = 200, message = "标签长度不能超过 200 个字符")
    private String tags;

    /** 是否置顶：1 是，0 否 */
    private Integer isTop;

    /** 定时发布时间（审核通过时使用） */
    private LocalDateTime publishTime;

    /** 过期自动下架时间 */
    private LocalDateTime expireTime;

    /**
     * 乐观锁版本号：编辑时必须回传列表/详情中的 version，缺失将拒绝更新
     */
    private Integer version;
}
