package com.bycd.auth.config;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.stp.StpUtil;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Sa-Token 登录校验。
 *
 * <p>除白名单外，所有接口都必须先登录；登录注册本身放行。</p>
 */
@Configuration
public class SaTokenConfigure implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new SaInterceptor(handle -> StpUtil.checkLogin()))
                .addPathPatterns("/**")
                .excludePathPatterns(
                        // 认证相关：登录、注册、发验证码,忘记密码
                        "/auth/login",
                        "/auth/login/sms",
                        "/auth/register",
                        "/auth/sms/**",
                        "/auth/password/reset",
                        // 接口文档
                        "/doc.html",
                        "/webjars/**",
                        "/v3/api-docs/**",
                        "/swagger-ui/**",
                        "/swagger-resources/**",
                        "/favicon.ico",
                        // 健康检查
                        "/actuator/**",
                        // 服务间内部接口：网关不路由，仅 Feign 调用
                        "/internal/**"
                );
    }
}
