package com.cms.portal.dto;

import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 轮播图 / 公告启停切换请求参数
 */
@Data
public class BannerStatusDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "状态不能为空")
    @Min(value = 0, message = "状态只能为 0(停用) 或 1(启用)")
    @Max(value = 1, message = "状态只能为 0(停用) 或 1(启用)")
    private Integer status;
}
