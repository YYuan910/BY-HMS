package com.bycd.support;

import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.StpUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.security.auth.login.LoginContext;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/11 15:16
 * @Description: 从 Sa-Token 的 Token Session 中读取登录用户信息。
 *auth 服务登录时必须写入：userType、roles、hospitalId、doctorId、patientId。
 * 网关只读，不写 Session。
 */
@Component
public class TokenSessionReader {

    @Value("${sa-token.token-name:satoken}")
    private String tokenHeader;

    public String getTokenHeader() {
        return tokenHeader;
    }

    // 返回 null 表示 Token 无对应登录态；Token 非法/过期时可能抛 NotLoginException。
    public LoginContext read(String token) {
        Object loginId = StpUtil.getLoginIdByToken(token);
        if (loginId == null) {
            return null;
        }
        // 网关不是 Sa-Token 的 WebFilter，需要手动检查并续期 active-timeout
        StpUtil.getStpLogic().checkActiveTimeout(token);
        StpUtil.getStpLogic().updateLastActiveToNow(token);

        SaSession session = StpUtil.getTokenSessionByToken(token);
        if (session == null) {
            return null;
        }
        return new LoginContext(
                loginId,
                toInt(session.get("userType")),
                toStringList(session.get("roles")),
                toLong(session.get("hospitalId")),
                toLong(session.get("doctorId")),
                toLong(session.get("patientId"))
        );
    }

    private Integer toInt(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return Integer.valueOf(String.valueOf(value));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Long toLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return Long.valueOf(String.valueOf(value));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private List<String> toStringList(Object value) {
        if (value == null) {
            return List.of();
        }
        if (value instanceof Collection<?> collection) {
            List<String> result = new ArrayList<>();
            for (Object item : collection) {
                if (item != null) {
                    result.add(String.valueOf(item));
                }
            }
            return result;
        }
        String text = String.valueOf(value);
        if (text.isBlank()) {
            return List.of();
        }
        String[] parts = text.split(",");
        List<String> result = new ArrayList<>();
        for (String part : parts) {
            if (!part.isBlank()) {
                result.add(part.trim());
            }
        }
        return result;
    }

    // 网关解析出的登录上下文。
    public record LoginContext(
            Object userId,
            Integer userType,
            List<String> roles,
            Long hospitalId,
            Long doctorId,
            Long patientId
    ) {
    }
}
