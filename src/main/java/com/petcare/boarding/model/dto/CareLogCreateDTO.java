package com.petcare.boarding.model.dto;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.time.LocalDate;

/**
 * C09 每日照护打卡入参。
 */
public class CareLogCreateDTO {

    @NotNull(message = "记录日期不能为空")
    private LocalDate logDate;

    @NotNull(message = "进食状态不能为空")
    @Min(value = 1, message = "进食状态取值1~3")
    @Max(value = 3, message = "进食状态取值1~3")
    private Integer appetiteStatus;

    @NotNull(message = "排便状态不能为空")
    @Min(value = 1, message = "排便状态取值1~3")
    @Max(value = 3, message = "排便状态取值1~3")
    private Integer stoolStatus;

    @NotBlank(message = "照护记录不能为空")
    @Size(max = 500, message = "照护记录不能超过500个字符")
    private String activityNote;

    @Size(max = 255, message = "照片路径不能超过255个字符")
    private String photoUrl;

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
}
