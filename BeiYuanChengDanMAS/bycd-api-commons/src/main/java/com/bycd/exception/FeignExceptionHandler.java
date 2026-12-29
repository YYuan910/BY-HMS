package com.bycd.exception;

import com.bycd.result.ResultData;
import com.bycd.result.ReturnCodeEnum;
import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Feign 调用异常处理。
 *只有引用了 openfeign 的服务才会生效（@ConditionalOnClass 保证 auth 等未引入 Feign 的服务不会加载本类）。
 */
@Slf4j
@RestControllerAdvice
@ConditionalOnClass(FeignException.class)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class FeignExceptionHandler {

    @ExceptionHandler(FeignException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ResultData<Void> handleFeignException(FeignException e) {
        String url = e.request() == null ? "" : e.request().url();
        log.error("远程服务调用失败：status={}, url={}, message={}", e.status(), url, e.getMessage());
        return ResultData.fail(ReturnCodeEnum.RC503);
    }
}
