package com.petcare.common.constant;

public final class StatusConstants {

    // 通用逻辑删除
    public static final int NOT_DELETED = 0;
    public static final int DELETED = 1;

    // sys_user.status
    public static final int USER_DISABLED = 0;
    public static final int USER_ACTIVE = 1;

    // pet_profile.gender
    public static final int PET_GENDER_UNKNOWN = 0;
    public static final int PET_GENDER_MALE = 1;
    public static final int PET_GENDER_FEMALE = 2;

    // pet_vaccine_record.vaccine_type
    public static final int VACCINE_CORE = 1;
    public static final int VACCINE_RABIES = 2;
    public static final int VACCINE_INTERNAL_DEWORM = 3;
    public static final int VACCINE_EXTERNAL_DEWORM = 4;

    private StatusConstants() {
    }
}
