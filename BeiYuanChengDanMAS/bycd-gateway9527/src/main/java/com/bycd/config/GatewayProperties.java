package com.bycd.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/11 15:10
 * @Description: 网关业务配置（Nacos: bycd.gateway）
 */
@Data
@ConfigurationProperties(prefix = "bycd.gateway")
public class GatewayProperties {

    private boolean trustForwarded = false;

    private Auth auth = new Auth();
    private Cors cors = new Cors();
    private RateLimit rateLimit = new RateLimit();

    // 鉴权
    @Data
    public static class Auth {
        private boolean enabled = true;
        private List<Rule> whitelist = new ArrayList<>();
        private List<Rule> rules = new ArrayList<>();

        public Auth() {
            whitelist.add(rule("/auth/login", "POST"));
            whitelist.add(rule("/auth/register", "POST"));
            whitelist.add(rule("/auth/captcha", "GET"));
            whitelist.add(rule("/auth/sms/send", "POST"));
            whitelist.add(rule("/auth/password/reset", "POST"));
            whitelist.add(rule("/hospital/query/**", "GET"));
            whitelist.add(rule("/doctor/search", "POST"));
            whitelist.add(rule("/doctor/batch", "GET"));
            whitelist.add(rule("/doctor/*", "GET"));
            whitelist.add(rule("/fallback/**"));

            rules.add(rule("/platform/**", null, 4));
            rules.add(rule("/auth/admin/**", null, 3, 4));
            rules.add(rule("/hospital/manage/applies/**", null, 4));
            rules.add(rule("/hospital/manage/**", null, 3, 4));
            rules.add(rule("/appointment/manage/**", null, 3, 4));
            rules.add(rule("/doctor/self/**", null, 2));
            rules.add(rule("/doctor/manage/**", null, 3, 4));
            rules.add(rule("/doctor", new String[]{"POST"}, 3, 4));
            rules.add(rule("/doctor/*", new String[]{"PUT"}, 2, 3, 4));
            rules.add(rule("/doctor/*", new String[]{"DELETE"}, 3, 4));
            // 报告管理端：仅医院管理员(3)/平台管理员(4)；居民端 /report/list 等只要求登录
            rules.add(rule("/report/manage/**", null, 3, 4));
        }

        private static Rule rule(String path, String... methods) {
            Rule rule = new Rule();
            rule.setPath(path);
            if (methods != null) {
                rule.setMethods(new ArrayList<>(Arrays.asList(methods)));
            }
            return rule;
        }

        private static Rule rule(String path, String[] methods, Integer... userTypes) {
            Rule rule = rule(path, methods);
            rule.setUserTypes(new ArrayList<>(Arrays.asList(userTypes)));
            return rule;
        }
    }

    @Data
    public static class Rule {
        // 风格路径
        private String path;

        // 允许的方法；空表示不限制方法
        private List<String> methods = new ArrayList<>();

        // 允许的用户类型：1居民 2医生 3医院管理员 4平台管理员；空表示不限制
        private List<Integer> userTypes = new ArrayList<>();

        // 允许的角色编码，例如 SUPER_ADMIN；空表示不限制
        private List<String> roles = new ArrayList<>();
    }

    // 跨域

    @Data
    public static class Cors {
        private List<String> allowedOrigins = new ArrayList<>(List.of(
                "http://localhost:5173",
                "http://127.0.0.1:5173",
                "http://localhost:5174",
                "http://127.0.0.1:5174"
        ));
        private List<String> allowedMethods = new ArrayList<>(List.of(
                "GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"
        ));
        private List<String> allowedHeaders = new ArrayList<>(List.of(
                "satoken", "Content-Type", "X-Request-Id", "Authorization"
        ));
        private List<String> exposedHeaders = new ArrayList<>(List.of(
                "X-Request-Id", "Content-Disposition"
        ));
        private boolean allowCredentials = false;
        private long maxAge = 3600;
    }

    // 限流

    @Data
    public static class RateLimit {
        private boolean enabled = true;
        private List<RateLimitRule> rules = new ArrayList<>();

        public RateLimit() {
            rules.add(rateLimitRule("auth-login", "/auth/login", 10, 60, new String[]{"POST"}));
            rules.add(rateLimitRule("general", "/**", 120, 60, null));
        }

        private static RateLimitRule rateLimitRule(String id, String path, long limit,
                                                   long windowSeconds, String[] methods) {
            RateLimitRule rule = new RateLimitRule();
            rule.setId(id);
            rule.setPath(path);
            rule.setLimit(limit);
            rule.setWindowSeconds(windowSeconds);
            if (methods != null) {
                rule.setMethods(new ArrayList<>(Arrays.asList(methods)));
            }
            return rule;
        }
    }

    @Data
    public static class RateLimitRule {
        private String id = "default";
        private String path = "/**";
        private List<String> methods = new ArrayList<>();
        private long limit = 120;
        private long windowSeconds = 60;

        // 限流维度：USER_OR_IP、USER、IP
        private String key = "USER_OR_IP";
    }
}
