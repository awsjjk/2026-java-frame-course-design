package com.petcare.boarding.constant;

/**
 * 模块C 寄养业务常量。状态取值与 DESIGN.md、前端 constants.js 严格一致。
 */
public final class BoardingConstants {

    /* ---------- 笼位物理状态 boarding_cage.status ---------- */
    public static final int CAGE_DISABLED = 0;
    public static final int CAGE_AVAILABLE = 1;
    public static final int CAGE_OCCUPIED = 2;
    public static final int CAGE_TO_DISINFECT = 3;

    /* ---------- 寄养订单状态 boarding_order.status ---------- */
    public static final int ORDER_PENDING_CHECKIN = 0;
    public static final int ORDER_CHECKED_IN = 1;
    public static final int ORDER_PENDING_SETTLE = 2;
    public static final int ORDER_COMPLETED = 3;
    public static final int ORDER_CANCELLED = 4;

    /* ---------- 房型 room_type ---------- */
    public static final int ROOM_CAT_STANDARD = 1;
    public static final int ROOM_CAT_VILLA = 2;
    public static final int ROOM_DOG_STANDARD = 3;
    public static final int ROOM_DOG_LARGE = 4;
    public static final int ROOM_MEDICAL_ISOLATION = 5;

    /* ---------- 照护状态 appetite_status / stool_status ---------- */
    public static final int CARE_NORMAL = 1;
    public static final int CARE_SLIGHT = 2;
    public static final int CARE_ABNORMAL = 3;

    /* ---------- 评价星级 ---------- */
    public static final int RATING_MIN = 1;
    public static final int RATING_MAX = 5;

    /* ---------- 业务常量 ---------- */
    public static final String ORDER_NO_PREFIX = "BD";
    public static final String DELETED_FLAG = "is_deleted = 0";

    private BoardingConstants() {
    }
}
