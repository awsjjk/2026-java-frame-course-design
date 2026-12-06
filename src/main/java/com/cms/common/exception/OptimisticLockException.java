package com.cms.common.exception;

import com.cms.common.constant.ResultCode;

/**
 * 409 乐观锁并发冲突异常
 */
public class OptimisticLockException extends BusinessException {

    private static final long serialVersionUID = 1L;

    public OptimisticLockException() {
        super(ResultCode.CONFLICT);
    }

    public OptimisticLockException(String message) {
        super(ResultCode.CONFLICT, message);
    }
}
