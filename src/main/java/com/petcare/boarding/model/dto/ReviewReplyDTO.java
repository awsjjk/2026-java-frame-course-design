package com.petcare.boarding.model.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

/**
 * C11 评价回复入参。
 */
public class ReviewReplyDTO {

    @NotBlank(message = "回复内容不能为空")
    @Size(max = 500, message = "回复内容不能超过500个字符")
    private String replyContent;

    public String getReplyContent() { return replyContent; }
    public void setReplyContent(String value) { this.replyContent = value; }
}
