package com.bycd.exception;

import com.bycd.result.ResultData;
import com.bycd.result.ReturnCodeEnum;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.util.StringUtils;
import org.springframework.validation.BindException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.stream.Collectors;

/**
 * 全局异常处理。
 */
@Slf4j
@RestControllerAdvice
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class GlobalExceptionHandler {

    /**
     * 业务异常：预付费、号源已满、重复预约等可预期错误
     */
    @ExceptionHandler(BusinessException.class)
    public ResultData<Void> handleBusinessException(BusinessException e) {
        log.warn("业务异常：code={}, message={}", e.getCode(), e.getMessage());
        return ResultData.fail(e.getCode(), e.getMessage());
    }

    /**
     * 请求体/表单参数校验失败（@Valid + MethodArgumentNotValidException 是它的子类）
     */
    @ExceptionHandler(BindException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResultData<Void> handleBindException(BindException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + " " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        if (!StringUtils.hasText(message)) {
            message = e.getBindingResult().getGlobalErrors().stream()
                    .map(DefaultMessageSourceResolvable::getDefaultMessage)
                    .collect(Collectors.joining("; "));
        }
        log.warn("参数校验失败：{}", message);
        return ResultData.fail(ReturnCodeEnum.RC400.getCode(),
                StringUtils.hasText(message) ? message : ReturnCodeEnum.RC400.getMessage());
    }

    /**
     * 方法参数校验失败（类上 @Validated + 参数上 @NotBlank/@Min 等）
     */
    @ExceptionHandler(ConstraintViolationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResultData<Void> handleConstraintViolationException(ConstraintViolationException e) {
        String message = e.getConstraintViolations().stream()
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.joining("; "));
        log.warn("参数校验失败：{}", message);
        return ResultData.fail(ReturnCodeEnum.RC400.getCode(),
                StringUtils.hasText(message) ? message : ReturnCodeEnum.RC400.getMessage());
    }

    /**
     * 缺少必填参数、参数类型不匹配、请求体无法解析
     */
    @ExceptionHandler({
            MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class,
            HttpMessageNotReadableException.class
    })
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResultData<Void> handleBadRequest(Exception e) {
        log.warn("请求参数错误：{}", e.getMessage());
        return ResultData.fail(ReturnCodeEnum.RC400.getCode(), "请求参数错误：" + e.getMessage());
    }

    /**
     * 请求方式不支持，例如用 GET 调 POST 接口
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    @ResponseStatus(HttpStatus.METHOD_NOT_ALLOWED)
    public ResultData<Void> handleMethodNotSupported(HttpRequestMethodNotSupportedException e) {
        log.warn("请求方式不支持：{}", e.getMessage());
        return ResultData.fail(ReturnCodeEnum.RC405.getCode(), "不支持的请求方式：" + e.getMethod());
    }

    /**
     * 静态资源/未知路径：favicon、H5 埋点等无关请求，返回 404 即可，不打全栈
     */
    @ExceptionHandler(NoResourceFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ResultData<Void> handleNoResourceFound(NoResourceFoundException e) {
        log.debug("静态资源不存在：{}", e.getResourcePath());
        return ResultData.fail(ReturnCodeEnum.RC404);
    }

    /**
     * 上传文件超过 spring.servlet.multipart.max-file-size 限制。
     * 不单独处理的话会落到下面的兜底异常，前端只看到 500 系统异常。
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    @ResponseStatus(HttpStatus.PAYLOAD_TOO_LARGE)
    public ResultData<Void> handleMaxUploadSize(MaxUploadSizeExceededException e) {
        log.warn("上传文件过大：{}", e.getMessage());
        return ResultData.fail(ReturnCodeEnum.RC413);
    }

    /**
     * 兜底：未预料到的异常，打全栈方便排查
     */
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ResultData<Void> handleException(Exception e) {
        log.error("系统异常：", e);
        return ResultData.fail(ReturnCodeEnum.RC500);
    }

}
