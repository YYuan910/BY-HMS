package com.bycd.config;

import feign.RequestInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Feign 通用配置：把当前请求的登录令牌透传到下游服务。
 *网关已经校验过令牌，provider 之间互相调用时如果不带令牌，
 * 下游服务的 Sa-Token 拦截器会认为"未登录"。这里统一把 header 复制过去，业务代码无需关心。
 *可通过配置调整 header 名（和 sa-token.token-name 保持一致）
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnClass(RequestInterceptor.class)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class BycdFeignAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(name = "bycdTokenRelayInterceptor")
    public RequestInterceptor bycdTokenRelayInterceptor(
            @Value("${bycd.feign.token-header:satoken}") String tokenHeader) {
        return template -> {
            // 非 Web 线程（异步、定时任务）里拿不到请求，直接跳过
            if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
                return;
            }
            HttpServletRequest request = attributes.getRequest();
            String token = request.getHeader(tokenHeader);
            if (StringUtils.hasText(token)) {
                template.header(tokenHeader, token);
            }
        };
    }
}
