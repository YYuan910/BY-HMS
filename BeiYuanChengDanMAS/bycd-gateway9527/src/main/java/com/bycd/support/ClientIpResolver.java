package com.bycd.support;

import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.util.StringUtils;

import java.net.InetSocketAddress;
import java.util.List;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/11 15:16
 * @Description: 客户端 IP 解析。
 *直连网关时使用 remoteAddress；只有明确配置了 trustForwarded=true（前面有可信 Nginx/SLB）时，
 * 才从 X-Forwarded-For 取第一个 IP，避免客户端伪造 IP 绕过限流。
 */
public final class ClientIpResolver {

    private ClientIpResolver() {
    }

    public static String resolve(ServerHttpRequest request, boolean trustForwarded) {
        if (trustForwarded) {
            String forwarded = request.getHeaders().getFirst("X-Forwarded-For");
            if (StringUtils.hasText(forwarded)) {
                List<String> parts = List.of(forwarded.split(","));
                for (String part : parts) {
                    String ip = part.trim();
                    if (StringUtils.hasText(ip) && !"unknown".equalsIgnoreCase(ip)) {
                        return ip;
                    }
                }
            }
        }
        InetSocketAddress remoteAddress = request.getRemoteAddress();
        if (remoteAddress != null) {
            if (remoteAddress.getAddress() != null) {
                return remoteAddress.getAddress().getHostAddress();
            }
            if (StringUtils.hasText(remoteAddress.getHostString())) {
                return remoteAddress.getHostString();
            }
        }
        return "unknown";
    }
}
