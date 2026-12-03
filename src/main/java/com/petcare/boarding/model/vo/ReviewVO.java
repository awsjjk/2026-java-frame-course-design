package com.petcare.boarding.model.vo;

import java.time.LocalDateTime;

/**
 * 服务评价展示对象。
 */
public class ReviewVO {

    private Long reviewId;
    private Long orderId;
    private String orderNo;
    private Long ownerId;
    private String ownerName;
    private Integer rating;
    private String content;
    private String replyContent;
    private LocalDateTime createdAt;

    public Long getReviewId() { return reviewId; }
    public void setReviewId(Long value) { this.reviewId = value; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long value) { this.orderId = value; }
    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String value) { this.orderNo = value; }
    public Long getOwnerId() { return ownerId; }
    public void setOwnerId(Long value) { this.ownerId = value; }
    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String value) { this.ownerName = value; }
    public Integer getRating() { return rating; }
    public void setRating(Integer value) { this.rating = value; }
    public String getContent() { return content; }
    public void setContent(String value) { this.content = value; }
    public String getReplyContent() { return replyContent; }
    public void setReplyContent(String value) { this.replyContent = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { this.createdAt = value; }
}
