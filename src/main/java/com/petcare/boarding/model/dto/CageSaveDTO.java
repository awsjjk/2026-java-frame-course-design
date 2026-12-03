package com.petcare.boarding.model.dto;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * C01 笼位新增/修改入参。
 */
public class CageSaveDTO {

    @NotBlank(message = "笼位编号不能为空")
    @Size(max = 32, message = "笼位编号不能超过32个字符")
    private String cageCode;

    @NotNull(message = "房型不能为空")
    @Min(value = 1, message = "房型取值1~5")
    @Max(value = 5, message = "房型取值1~5")
    private Integer roomType;

    @NotBlank(message = "适用物种不能为空")
    @Size(max = 32, message = "适用物种不能超过32个字符")
    private String suitableSpecies;

    @NotNull(message = "每日单价不能为空")
    @DecimalMin(value = "0.00", inclusive = true, message = "每日单价不能为负数")
    private BigDecimal dailyPrice;

    @Size(max = 255, message = "描述不能超过255个字符")
    private String description;

    public String getCageCode() { return cageCode; }
    public void setCageCode(String value) { this.cageCode = value; }
    public Integer getRoomType() { return roomType; }
    public void setRoomType(Integer value) { this.roomType = value; }
    public String getSuitableSpecies() { return suitableSpecies; }
    public void setSuitableSpecies(String value) { this.suitableSpecies = value; }
    public BigDecimal getDailyPrice() { return dailyPrice; }
    public void setDailyPrice(BigDecimal value) { this.dailyPrice = value; }
    public String getDescription() { return description; }
    public void setDescription(String value) { this.description = value; }
}
