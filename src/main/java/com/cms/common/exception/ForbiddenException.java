package com.cms.common.exception;

import com.cms.common.constant.ResultCode;

/**
 * 403 权限不足异常（由 Spring AOP PermissionAspect 抛出）
 */
public class ForbiddenException extends BusinessException {

    private static final long serialVersionUID = 1L;

    public ForbiddenException() {
        super(ResultCode.FORBIDDEN);
    }

    public ForbiddenException(String message) {
        super(ResultCode.FORBIDDEN, message);
    }
}
