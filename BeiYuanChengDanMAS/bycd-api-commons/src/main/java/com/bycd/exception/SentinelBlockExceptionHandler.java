package com.bycd.exception;

import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.bycd.result.ResultData;
import com.bycd.result.ReturnCodeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Sentinel 限流/降级异常处理。
 *
 * 只有引用了 sentinel 的服务才会生效。
 */
@Slf4j
@RestControllerAdvice
@ConditionalOnClass(name = "com.alibaba.csp.sentinel.slots.block.BlockException")
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class SentinelBlockExceptionHandler {

    @ExceptionHandler(BlockException.class)
    @ResponseStatus(HttpStatus.TOO_MANY_REQUESTS)
    public ResultData<Void> handleBlockException(BlockException e) {
        log.warn("Sentinel 触发保护：{}", e.getClass().getSimpleName());
        return ResultData.fail(ReturnCodeEnum.RC429);
    }
}
