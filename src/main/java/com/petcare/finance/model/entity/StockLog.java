package com.petcare.finance.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 药品出入库流水（stock_log），不可变明细表，只增不改
 */
@TableName("stock_log")
public class StockLog {

    @TableId(value = "log_id", type = IdType.AUTO)
    private Long logId;
    private Long itemId;
    private Integer changeType;
    private Integer changeQty;
    private Integer beforeQty;
    private Integer afterQty;
    private String refBizType;
    private Long refBizId;
    private Long operatorId;
    private String remark;
    private LocalDateTime createdAt;

    public Long getLogId() {
        return logId;
    }

    public void setLogId(Long logId) {
        this.logId = logId;
    }

    public Long getItemId() {
        return itemId;
    }

    public void setItemId(Long itemId) {
        this.itemId = itemId;
    }

    public Integer getChangeType() {
        return changeType;
    }

    public void setChangeType(Integer changeType) {
        this.changeType = changeType;
    }

    public Integer getChangeQty() {
        return changeQty;
    }

    public void setChangeQty(Integer changeQty) {
        this.changeQty = changeQty;
    }

    public Integer getBeforeQty() {
        return beforeQty;
    }

    public void setBeforeQty(Integer beforeQty) {
        this.beforeQty = beforeQty;
    }

    public Integer getAfterQty() {
        return afterQty;
    }

    public void setAfterQty(Integer afterQty) {
        this.afterQty = afterQty;
    }

    public String getRefBizType() {
        return refBizType;
    }

    public void setRefBizType(String refBizType) {
        this.refBizType = refBizType;
    }

    public Long getRefBizId() {
        return refBizId;
    }

    public void setRefBizId(Long refBizId) {
        this.refBizId = refBizId;
    }

    public Long getOperatorId() {
        return operatorId;
    }

    public void setOperatorId(Long operatorId) {
        this.operatorId = operatorId;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
