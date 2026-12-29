package com.bycd.support;

import com.bycd.config.GatewayProperties;
import org.springframework.util.AntPathMatcher;

import java.util.List;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/11 15:16
 * @Description: 路径 + 方法匹配工具，供白名单和角色规则共用。
 */
public final class AntPathRuleMatcher {

    private static final AntPathMatcher MATCHER = new AntPathMatcher();

    private AntPathRuleMatcher() {
    }

    public static boolean matchesPath(String pattern, String path) {
        return pattern != null && path != null && MATCHER.match(pattern, path);
    }

    public static boolean matchesMethod(List<String> methods, String method) {
        if (methods == null || methods.isEmpty()) {
            return true;
        }
        return method != null && methods.stream().anyMatch(item -> item.equalsIgnoreCase(method));
    }

    public static boolean matches(GatewayProperties.Rule rule, String path, String method) {
        return rule != null
                && matchesPath(rule.getPath(), path)
                && matchesMethod(rule.getMethods(), method);
    }

    // 返回第一条命中的规则；没有命中返回 null。
    public static GatewayProperties.Rule firstMatch(List<GatewayProperties.Rule> rules,
                                                    String path, String method) {
        if (rules == null || rules.isEmpty()) {
            return null;
        }
        return rules.stream().filter(rule -> matches(rule, path, method)).findFirst().orElse(null);
    }
}
