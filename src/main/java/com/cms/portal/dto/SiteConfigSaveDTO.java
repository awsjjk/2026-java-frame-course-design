package com.cms.portal.dto;

import lombok.Data;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.Size;
import java.io.Serializable;
import java.util.Map;

/**
 * 站点信息保存请求参数。
 * <p>
 * 采用 key-value 形式批量提交，键必须在 {@link com.cms.portal.constant.PortalConstants#siteConfigLabels()}
 * 白名单内，避免通过接口写入任意配置项。
 */
@Data
public class SiteConfigSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 配置键 -> 配置值 */
    @NotEmpty(message = "站点配置内容不能为空")
    @Size(max = 20, message = "单次最多提交 20 项站点配置")
    private Map<String, String> configs;
}
