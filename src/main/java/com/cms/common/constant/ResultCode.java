package com.cms.common.constant;

import lombok.Getter;

/**
 * 统一响应状态码枚举（与 SRS 6.1 节契约完全对齐）
 */
@Getter
public enum ResultCode {

    SUCCESS(200, "操作成功"),
    BAD_REQUEST(400, "请求参数校验失败或业务规则不满足"),
    UNAUTHORIZED(401, "未登录或登录已过期，请重新登录"),
    FORBIDDEN(403, "权限不足，拒绝访问"),
    NOT_FOUND(404, "请求的资源不存在"),
    CONFLICT(409, "数据已被他人修改，请刷新页面后重试"),
    INTERNAL_ERROR(500, "系统内部异常，请稍后重试");

    private final int code;
    private final String msg;

    ResultCode(int code, String msg) {
        this.code = code;
        this.msg = msg;
    }
}
