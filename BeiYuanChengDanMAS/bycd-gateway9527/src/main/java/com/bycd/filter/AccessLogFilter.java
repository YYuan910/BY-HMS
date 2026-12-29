package com.bycd.filter;

import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/11 15:14
 * @Description: 访问日志：方法、路径、状态、耗时、请求 ID、用户 ID、路由。
 * 只记录元数据，不记录请求体，不记录 satoken。
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class AccessLogFilter implements GlobalFilter, Ordered {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        long start = System.currentTimeMillis();
        return chain.filter(exchange).doFinally(signal -> {
            long cost = System.currentTimeMillis() - start;
            HttpStatusCode status = exchange.getResponse().getStatusCode();
            Route route = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR);
            String requestId = exchange.getAttribute(RequestPreprocessFilter.REQUEST_ID_ATTR);
            Object attrUserId = exchange.getAttribute(AuthGlobalFilter.ATTR_USER_ID);
            String userId = attrUserId != null
                    ? String.valueOf(attrUserId)
                    : exchange.getRequest().getHeaders().getFirst("X-User-Id");
            String method = exchange.getRequest().getMethod() == null
                    ? "-" : exchange.getRequest().getMethod().name();
            String path = exchange.getRequest().getURI().getPath();
            MDC.put("event", "GW_ACCESS");
            MDC.put("requestId", requestId == null ? "-" : requestId);
            MDC.put("method", method);
            MDC.put("path", path);
            MDC.put("status", status == null ? "-" : String.valueOf(status.value()));
            MDC.put("costMs", String.valueOf(cost));
            MDC.put("userId", userId == null ? "-" : userId);
            MDC.put("route", route == null ? "-" : route.getId());
            MDC.put("signal", String.valueOf(signal));
            try {
                log.info("gw_access rid={} method={} path={} status={} cost={}ms userId={} route={} signal={}",
                        requestId, method, path, status == null ? "-" : status.value(), cost,
                        userId == null ? "-" : userId, route == null ? "-" : route.getId(), signal);
            } finally {
                MDC.remove("event");
                MDC.remove("requestId");
                MDC.remove("method");
                MDC.remove("path");
                MDC.remove("status");
                MDC.remove("costMs");
                MDC.remove("userId");
                MDC.remove("route");
                MDC.remove("signal");
            }
        });
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }
}
