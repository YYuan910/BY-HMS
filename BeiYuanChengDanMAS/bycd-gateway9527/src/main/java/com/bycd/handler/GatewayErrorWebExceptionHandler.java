package com.bycd.handler;

import com.bycd.filter.RequestPreprocessFilter;
import com.bycd.result.ReturnCodeEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.net.ConnectException;
import java.util.concurrent.TimeoutException;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/11 15:15
 * @Description: 网关异常统一处理。
 */
@Slf4j
@Component
@Order(-1)
@RequiredArgsConstructor
public class GatewayErrorWebExceptionHandler implements ErrorWebExceptionHandler {

    private final GatewayResponseWriter writer;

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        if (exchange.getResponse().isCommitted()) {
            return Mono.error(ex);
        }
        String path = exchange.getRequest().getURI().getPath();
        String requestId = exchange.getAttribute(RequestPreprocessFilter.REQUEST_ID_ATTR);

        if (ex instanceof ResponseStatusException statusException) {
            int status = statusException.getStatusCode().value();
            ReturnCodeEnum code = switch (status) {
                case 401 -> ReturnCodeEnum.RC401;
                case 403 -> ReturnCodeEnum.RC403;
                case 404 -> ReturnCodeEnum.RC404;
                case 429 -> ReturnCodeEnum.RC429;
                default -> ReturnCodeEnum.RC500;
            };
            HttpStatus httpStatus = HttpStatus.resolve(status);
            return writer.write(exchange, httpStatus == null ? HttpStatus.INTERNAL_SERVER_ERROR : httpStatus,
                    code.getCode(), statusException.getReason() == null ? code.getMessage() : statusException.getReason());
        }
        if (ex instanceof org.springframework.cloud.gateway.support.NotFoundException) {
            log.warn("网关找不到下游实例：requestId={}, path={}", requestId, path);
            return writer.write(exchange, HttpStatus.SERVICE_UNAVAILABLE, ReturnCodeEnum.RC503);
        }
        if (ex instanceof TimeoutException) {
            log.warn("网关下游响应超时：requestId={}, path={}", requestId, path);
            return writer.write(exchange, HttpStatus.GATEWAY_TIMEOUT, ReturnCodeEnum.RC504);
        }
        if (ex instanceof ConnectException || ex instanceof IOException) {
            log.warn("网关下游连接失败：requestId={}, path={}, message={}", requestId, path, ex.getMessage());
            return writer.write(exchange, HttpStatus.SERVICE_UNAVAILABLE, ReturnCodeEnum.RC503);
        }

        log.error("网关未处理异常：requestId={}, path={}", requestId, path, ex);
        return writer.write(exchange, HttpStatus.INTERNAL_SERVER_ERROR, ReturnCodeEnum.RC500);
    }
}
