package com.cms.common.exception;

import com.cms.common.constant.ResultCode;
import com.cms.common.result.Result;
import com.cms.common.util.SessionUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.NoHandlerFoundException;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.validation.ConstraintViolation;
import javax.validation.ConstraintViolationException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;

/**
 * 全局异常统一处理器
 * 自动区分 RESTful API / Ajax 异步请求与普通 JSP 同步页面请求：
 * - API / Ajax 请求：返回标准 JSON Result<T>
 * - 普通页面请求：转发至对应的 error/403.jsp、error/404.jsp、error/500.jsp
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @Autowired(required = false)
    private ObjectMapper objectMapper;

    /**
     * JSR-303 @RequestBody 参数校验异常
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ModelAndView handleMethodArgumentNotValid(MethodArgumentNotValidException e,
                                                     HttpServletRequest request,
                                                     HttpServletResponse response) throws IOException {
        FieldError fieldError = e.getBindingResult().getFieldError();
        String msg = fieldError != null ? fieldError.getDefaultMessage() : ResultCode.BAD_REQUEST.getMsg();
        log.warn("参数校验失败 [{}]: {}", request.getRequestURI(), msg);
        return renderError(request, response, ResultCode.BAD_REQUEST.getCode(), msg);
    }

    /**
     * 表单对象绑定/校验异常
     */
    @ExceptionHandler(BindException.class)
    public ModelAndView handleBindException(BindException e,
                                            HttpServletRequest request,
                                            HttpServletResponse response) throws IOException {
        FieldError fieldError = e.getBindingResult().getFieldError();
        String msg = fieldError != null ? fieldError.getDefaultMessage() : ResultCode.BAD_REQUEST.getMsg();
        log.warn("参数绑定失败 [{}]: {}", request.getRequestURI(), msg);
        return renderError(request, response, ResultCode.BAD_REQUEST.getCode(), msg);
    }

    /**
     * 方法级 @Validated 参数校验异常
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ModelAndView handleConstraintViolation(ConstraintViolationException e,
                                                  HttpServletRequest request,
                                                  HttpServletResponse response) throws IOException {
        Set<ConstraintViolation<?>> violations = e.getConstraintViolations();
        String msg = violations.isEmpty() ? ResultCode.BAD_REQUEST.getMsg() : violations.iterator().next().getMessage();
        log.warn("约束校验失败 [{}]: {}", request.getRequestURI(), msg);
        return renderError(request, response, ResultCode.BAD_REQUEST.getCode(), msg);
    }

    /**
     * 401 未登录异常
     */
    @ExceptionHandler(UnauthorizedException.class)
    public ModelAndView handleUnauthorized(UnauthorizedException e,
                                           HttpServletRequest request,
                                           HttpServletResponse response) throws IOException {
        if (SessionUtil.isApiOrAjaxRequest(request)) {
            writeJson(response, HttpServletResponse.SC_UNAUTHORIZED, Result.fail(ResultCode.UNAUTHORIZED, e.getMessage()));
            return null;
        }
        response.sendRedirect(request.getContextPath() + "/admin/login");
        return null;
    }

    /**
     * 403 AOP 权限拦截异常
     */
    @ExceptionHandler(ForbiddenException.class)
    public ModelAndView handleForbidden(ForbiddenException e,
                                        HttpServletRequest request,
                                        HttpServletResponse response) throws IOException {
        log.warn("越权访问被拦截 [{}]: {}", request.getRequestURI(), e.getMessage());
        return renderError(request, response, ResultCode.FORBIDDEN.getCode(), e.getMessage());
    }

    /**
     * 409 乐观锁并发冲突异常
     */
    @ExceptionHandler(OptimisticLockException.class)
    public ModelAndView handleOptimisticLock(OptimisticLockException e,
                                             HttpServletRequest request,
                                             HttpServletResponse response) throws IOException {
        log.warn("乐观锁并发冲突 [{}]: {}", request.getRequestURI(), e.getMessage());
        return renderError(request, response, ResultCode.CONFLICT.getCode(), e.getMessage());
    }

    /**
     * 自定义业务异常
     */
    @ExceptionHandler(BusinessException.class)
    public ModelAndView handleBusinessException(BusinessException e,
                                                HttpServletRequest request,
                                                HttpServletResponse response) throws IOException {
        log.warn("业务异常 [{}]: {}", request.getRequestURI(), e.getMessage());
        return renderError(request, response, e.getCode(), e.getMessage());
    }

    /**
     * 404 路由不存在
     */
    @ExceptionHandler(NoHandlerFoundException.class)
    public ModelAndView handleNotFound(NoHandlerFoundException e,
                                       HttpServletRequest request,
                                       HttpServletResponse response) throws IOException {
        return renderError(request, response, ResultCode.NOT_FOUND.getCode(), "请求的资源不存在: " + e.getRequestURL());
    }

    /**
     * 请求格式、缺失参数、上传超限等客户端错误
     */
    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MissingServletRequestParameterException.class,
            HttpRequestMethodNotSupportedException.class,
            MaxUploadSizeExceededException.class,
            IllegalArgumentException.class
    })
    public ModelAndView handleBadClientRequest(Exception e,
                                               HttpServletRequest request,
                                               HttpServletResponse response) throws IOException {
        String msg;
        if (e instanceof MaxUploadSizeExceededException) {
            msg = "上传文件大小超过系统限制（最大 100MB）";
        } else if (e instanceof HttpRequestMethodNotSupportedException) {
            msg = "不支持的请求方式: " + ((HttpRequestMethodNotSupportedException) e).getMethod();
        } else if (e instanceof MissingServletRequestParameterException) {
            msg = "缺少必填参数: " + ((MissingServletRequestParameterException) e).getParameterName();
        } else if (e instanceof HttpMessageNotReadableException) {
            msg = "请求体 JSON 格式不正确";
        } else {
            msg = e.getMessage();
        }
        log.warn("客户端请求异常 [{}]: {}", request.getRequestURI(), msg);
        return renderError(request, response, ResultCode.BAD_REQUEST.getCode(), msg);
    }

    /**
     * 兜底捕获未知系统异常
     */
    @ExceptionHandler(Exception.class)
    public ModelAndView handleUnknownException(Exception e,
                                               HttpServletRequest request,
                                               HttpServletResponse response) throws IOException {
        log.error("系统未捕获异常 [{}]", request.getRequestURI(), e);
        return renderError(request, response, ResultCode.INTERNAL_ERROR.getCode(), ResultCode.INTERNAL_ERROR.getMsg());
    }

    private ModelAndView renderError(HttpServletRequest request,
                                     HttpServletResponse response,
                                     int code,
                                     String msg) throws IOException {
        if (SessionUtil.isApiOrAjaxRequest(request)) {
            int httpStatus = (code >= 400 && code < 600) ? code : HttpServletResponse.SC_OK;
            writeJson(response, httpStatus, Result.fail(code, msg));
            return null;
        }
        // 页面请求：把错误码与提示放入请求域后交由容器按 web.xml 的 <error-page> 渲染错误页。
        // 不能采用“response.setStatus + 转发到 error/xxx.jsp 视图”的写法：容器会把该状态视为
        // 需要错误分派的错误状态，在响应已提交时再次分派错误页，最终把 403/404 覆盖成 500。
        int httpStatus = (code >= 400 && code < 600) ? code : HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
        request.setAttribute("errorCode", httpStatus);
        request.setAttribute("errorMsg", msg);
        response.sendError(httpStatus, msg);
        return null;
    }

    private void writeJson(HttpServletResponse response, int httpStatus, Result<?> body) throws IOException {
        response.setStatus(httpStatus);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8");
        ObjectMapper mapper = this.objectMapper != null ? this.objectMapper : new ObjectMapper();
        response.getWriter().write(mapper.writeValueAsString(body));
        response.getWriter().flush();
    }
}
