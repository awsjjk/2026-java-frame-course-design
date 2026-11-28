package com.petcare.user.model.dto;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.time.LocalDate;

public class VaccineCreateDTO {

    @NotNull(message = "宠物ID不能为空")
    private Long petId;

    @NotBlank(message = "疫苗或驱虫药名称不能为空")
    @Size(max = 100, message = "名称长度不能超过100")
    private String vaccineName;

    @NotNull(message = "免疫类型不能为空")
    @Min(value = 1, message = "免疫类型枚举非法")
    @Max(value = 4, message = "免疫类型枚举非法")
    private Integer vaccineType;

    @NotNull(message = "实际接种日期不能为空")
    private LocalDate vaccinatedDate;

    @NotNull(message = "下次到期日期不能为空")
    private LocalDate nextDueDate;

    @Size(max = 64, message = "批号长度不能超过64")
    private String batchNo;

    @Size(max = 255, message = "备注长度不能超过255")
    private String remark;

    public Long getPetId() {
        return petId;
    }

    public void setPetId(Long petId) {
        this.petId = petId;
    }

    public String getVaccineName() {
        return vaccineName;
    }

    public void setVaccineName(String vaccineName) {
        this.vaccineName = vaccineName;
    }

    public Integer getVaccineType() {
        return vaccineType;
    }

    public void setVaccineType(Integer vaccineType) {
        this.vaccineType = vaccineType;
    }

    public LocalDate getVaccinatedDate() {
        return vaccinatedDate;
    }

    public void setVaccinatedDate(LocalDate vaccinatedDate) {
        this.vaccinatedDate = vaccinatedDate;
    }

    public LocalDate getNextDueDate() {
        return nextDueDate;
    }

    public void setNextDueDate(LocalDate nextDueDate) {
        this.nextDueDate = nextDueDate;
    }

    public String getBatchNo() {
        return batchNo;
    }

    public void setBatchNo(String batchNo) {
        this.batchNo = batchNo;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }
}
