package com.cms.portal.dto;

import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;
import java.io.Serializable;

/**
 * 轮播图 / 站内公告新增与编辑请求参数。
 * <p>
 * 两者共用 cms_site_config 表，通过 type 区分：
 * banner 的 configValue 存图片 URL，notice 的 configValue 存公告正文。
 */
@Data
public class BannerSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "配置类型不能为空")
    @Pattern(regexp = "^(banner|notice)$", message = "配置类型只能为 banner(轮播图) 或 notice(站内公告)")
    private String type;

    @NotBlank(message = "标题不能为空")
    @Size(max = 150, message = "标题不能超过 150 个字符")
    private String title;

    /** 轮播图：图片 URL；公告：公告正文 */
    @NotBlank(message = "图片地址或公告内容不能为空")
    @Size(max = 8000, message = "内容长度不能超过 8000 个字符")
    private String configValue;

    @Size(max = 255, message = "跳转链接不能超过 255 个字符")
    private String linkUrl;

    @Min(value = 0, message = "排序号不能为负数")
    @Max(value = 9999, message = "排序号不能超过 9999")
    private Integer sortOrder = 0;

    @Min(value = 0, message = "状态不合法")
    @Max(value = 1, message = "状态不合法")
    private Integer status = 1;
}
