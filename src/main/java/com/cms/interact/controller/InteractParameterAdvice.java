package com.cms.interact.controller;

import com.cms.common.result.Result;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** 仅处理 D 模块的参数类型错误，不影响其他模块异常行为。 */
@Order(0)
@RestControllerAdvice(basePackages = "com.cms.interact.controller")
public class InteractParameterAdvice {
  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  @ResponseStatus(HttpStatus.BAD_REQUEST)
  public Result<Void> typeMismatch(MethodArgumentTypeMismatchException exception) {
    return Result.fail(400, "参数格式不正确：" + exception.getName());
  }
}
