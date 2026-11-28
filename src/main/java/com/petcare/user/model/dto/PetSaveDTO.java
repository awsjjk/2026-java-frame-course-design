package com.petcare.user.model.dto;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public class PetSaveDTO {

    private Long ownerId;

    @NotBlank(message = "宠物昵称不能为空")
    @Size(max = 64, message = "宠物昵称长度不能超过64")
    private String petName;

    @NotBlank(message = "物种不能为空")
    @Size(max = 32, message = "物种长度不能超过32")
    private String species;

    @Size(max = 64, message = "品种长度不能超过64")
    private String breed;

    @Min(value = 0, message = "性别枚举非法")
    @Max(value = 2, message = "性别枚举非法")
    private Integer gender;

    private LocalDate birthDate;

    @DecimalMin(value = "0.00", message = "体重不能为负数")
    private BigDecimal weightKg;

    @Min(value = 0, message = "绝育枚举非法")
    @Max(value = 1, message = "绝育枚举非法")
    private Integer isNeutered;

    @Size(max = 255, message = "过敏史备注长度不能超过255")
    private String allergyNote;

    @Size(max = 255, message = "照片路径长度不能超过255")
    private String photoUrl;

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }

    public String getPetName() {
        return petName;
    }

    public void setPetName(String petName) {
        this.petName = petName;
    }

    public String getSpecies() {
        return species;
    }

    public void setSpecies(String species) {
        this.species = species;
    }

    public String getBreed() {
        return breed;
    }

    public void setBreed(String breed) {
        this.breed = breed;
    }

    public Integer getGender() {
        return gender;
    }

    public void setGender(Integer gender) {
        this.gender = gender;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public void setBirthDate(LocalDate birthDate) {
        this.birthDate = birthDate;
    }

    public BigDecimal getWeightKg() {
        return weightKg;
    }

    public void setWeightKg(BigDecimal weightKg) {
        this.weightKg = weightKg;
    }

    public Integer getIsNeutered() {
        return isNeutered;
    }

    public void setIsNeutered(Integer isNeutered) {
        this.isNeutered = isNeutered;
    }

    public String getAllergyNote() {
        return allergyNote;
    }

    public void setAllergyNote(String allergyNote) {
        this.allergyNote = allergyNote;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    public void setPhotoUrl(String photoUrl) {
        this.photoUrl = photoUrl;
    }
}
