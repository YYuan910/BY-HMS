package com.bycd.filter;

import com.bycd.config.GatewayProperties;
import com.bycd.handler.GatewayResponseWriter;
import com.bycd.result.ReturnCodeEnum;
import com.bycd.support.AntPathRuleMatcher;
import com.bycd.support.ClientIpResolver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.cors.reactive.CorsUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/11 15:12
 * @Description: Redis 固定窗口限流。
 *登录限流按 IP；普通接口优先按 X-User-Id，没有用户头时按 IP。
 * Redis 不可用时 fail-open（放行并告警），避免限流组件拖垮整个网关。
 */
@Slf4j
@Component
@Order(-150)
@RequiredArgsConstructor
public class RateLimitFilter implements GlobalFilter, Ordered {

    private final GatewayProperties properties;
    private final GatewayResponseWriter writer;
    private final ReactiveStringRedisTemplate redisTemplate;
    private final DefaultRedisScript<Long> rateLimitScript;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (CorsUtils.isPreFlightRequest(exchange.getRequest()) || !properties.getRateLimit().isEnabled()) {
            return chain.filter(exchange);
        }

        String path = exchange.getRequest().getURI().getPath();
        String method = exchange.getRequest().getMethod() == null
                ? "" : exchange.getRequest().getMethod().name();
        GatewayProperties.RateLimitRule rule = findRule(path, method);
        if (rule == null) {
            return chain.filter(exchange);
        }

        long window = Math.max(1, rule.getWindowSeconds());
        String subject = resolveSubject(exchange, rule.getKey());
        long windowId = Instant.now().getEpochSecond() / window;
        String key = "bycd:rl:" + rule.getId() + ":" + subject + ":" + windowId;

        // 只在 Redis 这一段兜底；下游路由异常不能被当成“限流 Redis 异常”吞掉
        Mono<Long> countMono = redisTemplate.execute(rateLimitScript, List.of(key), String.valueOf(window))
                .next()
                .defaultIfEmpty(0L)
                .onErrorResume(e -> {
                    log.warn("网关限流 Redis 异常，本次放行：{}", e.getMessage());
                    return Mono.just(-1L);
                });

        return countMono.flatMap(count -> {
            if (count < 0) {
                return chain.filter(exchange);
            }
            if (count > rule.getLimit()) {
                exchange.getResponse().getHeaders().set("Retry-After", String.valueOf(window));
                log.warn("网关限流触发：rule={}, subject={}, count={}, limit={}",
                        rule.getId(), subject, count, rule.getLimit());
                return writer.write(exchange, HttpStatus.TOO_MANY_REQUESTS, ReturnCodeEnum.RC429);
            }
            return chain.filter(exchange);
        });
    }

    private GatewayProperties.RateLimitRule findRule(String path, String method) {
        return properties.getRateLimit().getRules().stream()
                .filter(rule -> AntPathRuleMatcher.matchesPath(rule.getPath(), path)
                        && AntPathRuleMatcher.matchesMethod(rule.getMethods(), method))
                .findFirst()
                .orElse(null);
    }

    private String resolveSubject(ServerWebExchange exchange, String keyMode) {
        String userId = exchange.getRequest().getHeaders().getFirst("X-User-Id");
        String ip = ClientIpResolver.resolve(exchange.getRequest(), properties.isTrustForwarded());
        if ("IP".equalsIgnoreCase(keyMode)) {
            return "ip:" + ip;
        }
        if ("USER".equalsIgnoreCase(keyMode)) {
            return StringUtils.hasText(userId) ? "user:" + userId : "ip:" + ip;
        }
        return StringUtils.hasText(userId) ? "user:" + userId : "ip:" + ip;
    }

    @Override
    public int getOrder() {
        return -150;
    }
}
