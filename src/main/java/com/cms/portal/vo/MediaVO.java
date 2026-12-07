package com.cms.portal.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 媒资素材列表/详情响应对象。
 * <p>
 * 不暴露服务器物理路径（filePath），避免泄露磁盘目录结构。
 */
@Data
public class MediaVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    /** 原始文件名（仅用于展示，落盘文件名已替换为 UUID） */
    private String fileName;

    /** 对外访问 URL，例如 /uploads/2026/12/07/xxxx.png */
    private String fileUrl;

    /** 文件类型：image / pdf / video */
    private String fileType;

    /** 素材分组 */
    private String mediaGroup;

    /** 文件大小（字节） */
    private Long fileSize;

    /** 上传人账号 */
    private String createBy;

    /** 上传时间 */
    private LocalDateTime createTime;

    /**
     * 文件大小的人类可读文本（由 getter 动态计算，供前端直接展示）
     */
    public String getFileSizeText() {
        if (fileSize == null || fileSize <= 0) {
            return "0 B";
        }
        if (fileSize < 1024) {
            return fileSize + " B";
        }
        if (fileSize < 1024 * 1024) {
            return String.format("%.1f KB", fileSize / 1024.0);
        }
        return String.format("%.1f MB", fileSize / (1024.0 * 1024.0));
    }

    /**
     * 是否为图片素材（前端据此决定是否展示缩略图与“选图”按钮）
     */
    public boolean isImage() {
        return "image".equals(fileType);
    }
}
