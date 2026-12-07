package com.cms.portal.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 媒资上传结果对象。
 * <p>
 * instantUpload = true 表示命中 MD5 秒传：服务端未重复落盘，直接复用已有素材记录。
 */
@Data
public class MediaUploadResultVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 素材 ID（秒传时返回已存在素材的 ID） */
    private Long id;

    private String fileName;

    private String fileUrl;

    private String fileType;

    private Long fileSize;

    /** 是否命中 MD5 秒传 */
    private boolean instantUpload;

    /** 提示文案 */
    private String message;
}
