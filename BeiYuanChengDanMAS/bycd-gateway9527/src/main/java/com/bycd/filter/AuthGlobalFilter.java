package com.bycd.filter;

import cn.dev33.satoken.exception.NotLoginException;
import com.bycd.config.GatewayProperties;
import com.bycd.handler.GatewayResponseWriter;
import com.bycd.result.ReturnCodeEnum;
import com.bycd.support.AntPathRuleMatcher;
import com.bycd.support.TokenSessionReader;
import com.bycd.support.TokenSessionReader.LoginContext;
import lombok.RequiredArgsConstructor;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.cors.reactive.CorsUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.List;
import java.util.Optional;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/11 15:12
 * @Description: 登录校验、用户头、角色规则。
 */
@Component
@Order(-200)
@RequiredArgsConstructor
public class AuthGlobalFilter implements GlobalFilter, Ordered {

    public static final String ATTR_USER_ID = "bycd.userId";
    public static final String ATTR_USER_TYPE = "bycd.userType";

    private final GatewayProperties properties;
    private final TokenSessionReader tokenSessionReader;
    private final GatewayResponseWriter writer;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        if (CorsUtils.isPreFlightRequest(request)) {
            return chain.filter(exchange);
        }

        GatewayProperties.Auth auth = properties.getAuth();
        if (!auth.isEnabled()) {
            return chain.filter(exchange);
        }

        String path = request.getURI().getPath();
        String method = request.getMethod() == null ? "" : request.getMethod().name();
        if (AntPathRuleMatcher.firstMatch(auth.getWhitelist(), path, method) != null) {
            return chain.filter(exchange);
        }

        String token = request.getHeaders().getFirst(tokenSessionReader.getTokenHeader());
        if (!StringUtils.hasText(token)) {
            return writer.write(exchange, HttpStatus.UNAUTHORIZED, ReturnCodeEnum.RC401);
        }

        // Sa-Token 的 Redis 访问是同步的，必须切到 boundedElastic，避免阻塞 Netty 事件循环。
        // 注意：只把“读 Token”阶段的异常转成 401，不要吞掉下游路由阶段的异常，
        // 否则下游超时/连接失败会被错误地包装成 500。
        Mono<Optional<LoginContext>> loginMono = Mono.fromCallable(
                        () -> Optional.ofNullable(tokenSessionReader.read(token)))
                .subscribeOn(Schedulers.boundedElastic())
                .onErrorResume(NotLoginException.class, e -> Mono.just(Optional.empty()));

        return loginMono.flatMap(optional -> {
            if (optional.isEmpty()) {
                return writer.write(exchange, HttpStatus.UNAUTHORIZED, ReturnCodeEnum.RC401);
            }
            LoginContext login = optional.get();
            if (!isAllowed(auth.getRules(), path, method, login)) {
                return writer.write(exchange, HttpStatus.FORBIDDEN, ReturnCodeEnum.RC403);
            }
            exchange.getAttributes().put(ATTR_USER_ID, login.userId());
            exchange.getAttributes().put(ATTR_USER_TYPE, login.userType());
            return chain.filter(exchange.mutate().request(withUserHeaders(request, login)).build());
        });
    }

    private boolean isAllowed(List<GatewayProperties.Rule> rules, String path, String method,
                              LoginContext login) {
        GatewayProperties.Rule rule = AntPathRuleMatcher.firstMatch(rules, path, method);
        if (rule == null) {
            // 没有配置具体规则时，只要求登录
            return true;
        }
        if (!rule.getUserTypes().isEmpty()) {
            if (login.userType() == null || !rule.getUserTypes().contains(login.userType())) {
                return false;
            }
        }
        if (!rule.getRoles().isEmpty()) {
            List<String> roles = login.roles() == null ? List.of() : login.roles();
            if (roles.stream().noneMatch(rule.getRoles()::contains)) {
                return false;
            }
        }
        return true;
    }

    private ServerHttpRequest withUserHeaders(ServerHttpRequest request, LoginContext login) {
        return request.mutate()
                .headers(headers -> {
                    headers.set("X-User-Id", String.valueOf(login.userId()));
                    if (login.userType() != null) {
                        headers.set("X-User-Type", String.valueOf(login.userType()));
                    }
                    if (login.roles() != null && !login.roles().isEmpty()) {
                        headers.set("X-Roles", String.join(",", login.roles()));
                    }
                    if (login.hospitalId() != null) {
                        headers.set("X-Hospital-Id", String.valueOf(login.hospitalId()));
                    }
                    if (login.doctorId() != null) {
                        headers.set("X-Doctor-Id", String.valueOf(login.doctorId()));
                    }
                    if (login.patientId() != null) {
                        headers.set("X-Patient-Id", String.valueOf(login.patientId()));
                    }
                })
                .build();
    }

    @Override
    public int getOrder() {
        return -200;
    }
}
