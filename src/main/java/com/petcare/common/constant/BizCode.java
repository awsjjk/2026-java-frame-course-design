package com.petcare.common.constant;

public final class BizCode {

    public static final int SUCCESS = 200;

    // 10000-19999: 公共与鉴权
    public static final int PARAM_ERROR = 10001;
    public static final int UNAUTHORIZED = 10002;
    public static final int FORBIDDEN = 10003;
    public static final int NOT_FOUND = 10004;
    public static final int CONFLICT = 10005;
    public static final int SYSTEM_ERROR = 19999;

    // 20000-29999: 模块 A (用户与宠物档案)
    public static final int LOGIN_FAILED = 20001;
    public static final int USER_DISABLED = 20002;
    public static final int USER_ALREADY_EXISTS = 20003;
    public static final int PET_NOT_OWNED = 20004;
    public static final int ROLE_NOT_FOUND = 20005;

    // 30000-39999: 模块 B (挂号诊疗)
    public static final int SCHEDULE_ALREADY_EXISTS = 30001;
    public static final int QUOTA_INSUFFICIENT = 30002;
    public static final int APPOINTMENT_STATUS_INVALID = 30003;
    public static final int EMR_ALREADY_EXISTS = 30004;
    public static final int APPOINTMENT_DOCTOR_MISMATCH = 30005;

    // 40000-49999: 模块 C (寄养照护)
    public static final int BOARDING_DATE_INVALID = 40001;
    public static final int CAGE_UNAVAILABLE = 40002;
    public static final int BOARDING_STATUS_INVALID = 40003;
    public static final int REVIEW_NOT_ALLOWED = 40004;
    public static final int REVIEW_ALREADY_EXISTS = 40005;

    // 50000-59999: 模块 D (库存财务)
    public static final int SKU_ALREADY_EXISTS = 50001;
    public static final int STOCK_INSUFFICIENT = 50002;
    public static final int ITEM_OFF_SHELF = 50003;
    public static final int BILL_STATUS_INVALID = 50004;
    public static final int BILL_ALREADY_EXISTS = 50005;

    private BizCode() {
    }
}
