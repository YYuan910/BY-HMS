package com.bycd.filter;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.UUID;
import java.util.regex.Pattern;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/11 15:11
 * @Description: 请求预处理：生成/透传 X-Request-Id，剥离客户端伪造的用户头。
 */
@Component
@Order(-300)
public class RequestPreprocessFilter implements GlobalFilter, Ordered {

    public static final String REQUEST_ID_HEADER = "X-Request-Id";
    public static final String REQUEST_ID_ATTR = "bycd.requestId";

    private static final Pattern VALID_REQUEST_ID = Pattern.compile("^[A-Za-z0-9-]{1,64}$");

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String requestId = request.getHeaders().getFirst(REQUEST_ID_HEADER);
        if (requestId == null || !VALID_REQUEST_ID.matcher(requestId).matches()) {
            requestId = UUID.randomUUID().toString().replace("-", "");
        }
        String finalRequestId = requestId;

        ServerHttpRequest mutated = request.mutate()
                .headers(headers -> {
                    // 这些头只能由网关写入，客户端传入的一律丢弃
                    headers.remove("X-User-Id");
                    headers.remove("X-User-Type");
                    headers.remove("X-Roles");
                    headers.remove("X-Hospital-Id");
                    headers.remove("X-Doctor-Id");
                    headers.remove("X-Patient-Id");
                    headers.set(REQUEST_ID_HEADER, finalRequestId);
                })
                .build();

        exchange.getAttributes().put(REQUEST_ID_ATTR, finalRequestId);
        exchange.getResponse().getHeaders().set(REQUEST_ID_HEADER, finalRequestId);
        return chain.filter(exchange.mutate().request(mutated).build());
    }

    @Override
    public int getOrder() {
        return -300;
    }
}
