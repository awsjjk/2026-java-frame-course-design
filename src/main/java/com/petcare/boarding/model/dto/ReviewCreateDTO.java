package com.petcare.boarding.model.dto;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * C11 提交评价入参。
 */
public class ReviewCreateDTO {

    @NotNull(message = "订单不能为空")
    private Long orderId;

    @NotNull(message = "评分不能为空")
    @Min(value = 1, message = "评分取值1~5")
    @Max(value = 5, message = "评分取值1~5")
    private Integer rating;

    @Size(max = 500, message = "评价内容不能超过500个字符")
    private String content;

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long value) { this.orderId = value; }
    public Integer getRating() { return rating; }
    public void setRating(Integer value) { this.rating = value; }
    public String getContent() { return content; }
    public void setContent(String value) { this.content = value; }
}
