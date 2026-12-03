package com.petcare.boarding.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

@TableName("service_review")
public class ServiceReview {

    @TableId(value = "review_id", type = IdType.AUTO)
    private Long reviewId;
    private Long orderId;
    private Long ownerId;
    private Integer rating;
    private String content;
    private String replyContent;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getReviewId() { return reviewId; }
    public void setReviewId(Long value) { this.reviewId = value; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long value) { this.orderId = value; }
    public Long getOwnerId() { return ownerId; }
    public void setOwnerId(Long value) { this.ownerId = value; }
    public Integer getRating() { return rating; }
    public void setRating(Integer value) { this.rating = value; }
    public String getContent() { return content; }
    public void setContent(String value) { this.content = value; }
    public String getReplyContent() { return replyContent; }
    public void setReplyContent(String value) { this.replyContent = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { this.createdAt = value; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime value) { this.updatedAt = value; }
}
