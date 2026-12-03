package com.petcare.boarding.model.vo;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 每日照护日志展示对象。
 */
public class CareLogVO {

    private Long logId;
    private Long orderId;
    private Long caretakerId;
    private String caretakerName;
    private LocalDate logDate;
    private Integer appetiteStatus;
    private Integer stoolStatus;
    private String activityNote;
    private String photoUrl;
    private LocalDateTime createdAt;

    public Long getLogId() { return logId; }
    public void setLogId(Long value) { this.logId = value; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long value) { this.orderId = value; }
    public Long getCaretakerId() { return caretakerId; }
    public void setCaretakerId(Long value) { this.caretakerId = value; }
    public String getCaretakerName() { return caretakerName; }
    public void setCaretakerName(String value) { this.caretakerName = value; }
    public LocalDate getLogDate() { return logDate; }
    public void setLogDate(LocalDate value) { this.logDate = value; }
    public Integer getAppetiteStatus() { return appetiteStatus; }
    public void setAppetiteStatus(Integer value) { this.appetiteStatus = value; }
    public Integer getStoolStatus() { return stoolStatus; }
    public void setStoolStatus(Integer value) { this.stoolStatus = value; }
    public String getActivityNote() { return activityNote; }
    public void setActivityNote(String value) { this.activityNote = value; }
    public String getPhotoUrl() { return photoUrl; }
    public void setPhotoUrl(String value) { this.photoUrl = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { this.createdAt = value; }
}
