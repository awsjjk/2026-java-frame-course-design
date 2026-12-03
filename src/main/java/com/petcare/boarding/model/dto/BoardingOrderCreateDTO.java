package com.petcare.boarding.model.dto;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.time.LocalDate;

/**
 * C04 寄养预约入参。接口开放给 OWNER（自助下单）与 STAFF（前台代订），ADMIN 走同一入口但前端不展示。
 */
public class BoardingOrderCreateDTO {

    @NotNull(message = "笼位不能为空")
    private Long cageId;

    @NotNull(message = "宠物不能为空")
    private Long petId;

    /**
     * 前台代订可显式指定宠主；不传时按宠物档案归属自动解析。
     * OWNER 自助下单时该字段被忽略，后端取当前登录用户。
     */
    private Long ownerId;

    @NotNull(message = "入住日期不能为空")
    private LocalDate checkInDate;

    @NotNull(message = "离店日期不能为空")
    private LocalDate checkOutDate;

    @Size(max = 500, message = "特殊叮嘱不能超过500个字符")
    private String specialNote;

    public Long getCageId() { return cageId; }
    public void setCageId(Long value) { this.cageId = value; }
    public Long getPetId() { return petId; }
    public void setPetId(Long value) { this.petId = value; }
    public Long getOwnerId() { return ownerId; }
    public void setOwnerId(Long value) { this.ownerId = value; }
    public LocalDate getCheckInDate() { return checkInDate; }
    public void setCheckInDate(LocalDate value) { this.checkInDate = value; }
    public LocalDate getCheckOutDate() { return checkOutDate; }
    public void setCheckOutDate(LocalDate value) { this.checkOutDate = value; }
    public String getSpecialNote() { return specialNote; }
    public void setSpecialNote(String value) { this.specialNote = value; }
}
