package com.cms.portal.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 站点配置项视图对象（后台配置表单使用）。
 * <p>
 * inputType 用于前端渲染控件：text（单行）、textarea（多行）、image（需调用媒资选图弹窗）。
 */
@Data
public class SiteConfigVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 配置键，例如 site_name */
    private String configKey;

    /** 中文标签，例如 “站点名称” */
    private String title;

    /** 配置值 */
    private String configValue;

    /** 控件类型：text / textarea / image */
    private String inputType;

    /** 展示顺序 */
    private Integer sortOrder;
}
