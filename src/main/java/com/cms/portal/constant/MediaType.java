package com.cms.portal.constant;

import java.util.Arrays;
import java.util.Locale;

/**
 * 统一媒资库文件类型白名单与单文件大小上限定义。
 * <p>
 * 模块三要求：仅允许上传图片（jpg/jpeg/png/gif/webp，≤10MB）、文档（pdf，≤20MB）
 * 与视频（mp4，≤100MB）；其余后缀（含 jsp/exe/sh 等可执行脚本）一律拒绝，
 * 从源头杜绝上传可执行文件导致的服务器被入侵风险。
 */
public enum MediaType {

    /** 图片素材：≤10MB */
    IMAGE("image", "图片", 10L * 1024 * 1024, "jpg", "jpeg", "png", "gif", "webp"),

    /** 文档素材：≤20MB */
    PDF("pdf", "文档", 20L * 1024 * 1024, "pdf"),

    /** 视频素材：≤100MB */
    VIDEO("video", "视频", 100L * 1024 * 1024, "mp4");

    /** 入库时写入 cms_media.file_type 的类型标识 */
    private final String code;

    /** 中文类型名称（用于错误提示与前端展示） */
    private final String label;

    /** 单文件大小上限（字节） */
    private final long maxSize;

    /** 允许的文件后缀（小写，不含点） */
    private final String[] extensions;

    MediaType(String code, String label, long maxSize, String... extensions) {
        this.code = code;
        this.label = label;
        this.maxSize = maxSize;
        this.extensions = extensions;
    }

    public String getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    public long getMaxSize() {
        return maxSize;
    }

    public String[] getExtensions() {
        return extensions.clone();
    }

    /**
     * 是否为图片（选图弹窗与门户轮播仅接受图片）
     */
    public boolean isImage() {
        return this == IMAGE;
    }

    /**
     * 当前类型是否接受指定后缀
     *
     * @param extension 小写后缀（不含点）
     */
    public boolean accepts(String extension) {
        if (extension == null) {
            return false;
        }
        String normalized = extension.toLowerCase(Locale.ROOT);
        return Arrays.stream(extensions).anyMatch(normalized::equals);
    }

    /**
     * 提取文件名后缀并统一转为小写
     *
     * @param fileName 原始文件名（可包含目录，方法内部只取最后一段）
     * @return 小写后缀；无后缀或后缀为空时返回 null
     */
    public static String extensionOf(String fileName) {
        if (fileName == null || fileName.isEmpty()) {
            return null;
        }
        String baseName = fileName;
        int slash = Math.max(baseName.lastIndexOf('/'), baseName.lastIndexOf('\\'));
        if (slash >= 0) {
            baseName = baseName.substring(slash + 1);
        }
        int dot = baseName.lastIndexOf('.');
        if (dot < 0 || dot == baseName.length() - 1) {
            return null;
        }
        return baseName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    /**
     * 根据文件后缀解析媒资类型
     *
     * @param extension 后缀（大小写不敏感，不含点）
     * @return 匹配的类型；不在白名单内返回 null
     */
    public static MediaType resolveByExtension(String extension) {
        if (extension == null || extension.isEmpty()) {
            return null;
        }
        for (MediaType type : values()) {
            if (type.accepts(extension)) {
                return type;
            }
        }
        return null;
    }

    /**
     * 根据原始文件名解析媒资类型
     *
     * @param fileName 原始文件名
     * @return 匹配的类型；不在白名单内返回 null
     */
    public static MediaType resolveByFileName(String fileName) {
        return resolveByExtension(extensionOf(fileName));
    }

    /**
     * 大小上限的中文描述，例如 “10MB”
     */
    public String getMaxSizeText() {
        return (maxSize / (1024 * 1024)) + "MB";
    }

    /**
     * 完整白名单提示文案，用于统一异常提示与前端上传说明
     */
    public static String allowListText() {
        StringBuilder sb = new StringBuilder();
        for (MediaType type : values()) {
            if (sb.length() > 0) {
                sb.append("、");
            }
            sb.append(String.join("/", type.getExtensions()))
                    .append("（≤").append(type.getMaxSizeText()).append("）");
        }
        return sb.toString();
    }
}
