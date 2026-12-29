package com.bycd.review.support;

import com.bycd.exception.BusinessException;
import com.bycd.result.ReturnCodeEnum;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12
 * @Description: 从网关写入的请求头解析当前操作人、角色和医院/医生范围。
 */
@Component
public class OperatorContext {

    public Operator current() {
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            throw new BusinessException(ReturnCodeEnum.RC401);
        }
        HttpServletRequest request = attributes.getRequest();

        Long accountId = parseLong(request.getHeader("X-User-Id"));
        if (accountId == null) {
            throw new BusinessException(ReturnCodeEnum.RC401);
        }

        Set<String> roles = parseRoles(request.getHeader("X-Roles"));
        if (roles.isEmpty()) {
            roles = rolesOf(parseInt(request.getHeader("X-User-Type")));
        }

        return new Operator(
                accountId,
                roles,
                parseLong(request.getHeader("X-Hospital-Id")),
                parseLong(request.getHeader("X-Doctor-Id"))
        );
    }

    public Operator requirePlatformAdmin() {
        Operator operator = current();
        if (!operator.isSuperAdmin()) {
            throw new BusinessException(ReturnCodeEnum.RC403, "仅平台管理员可操作");
        }
        return operator;
    }

    public Operator requireStaff() {
        Operator operator = current();
        if (!operator.hasRole("SUPER_ADMIN")
                && !operator.hasRole("HOSPITAL_ADMIN")
                && !operator.hasRole("DOCTOR")) {
            throw new BusinessException(ReturnCodeEnum.RC403, "仅医生/医院管理员/平台管理员可操作");
        }
        return operator;
    }

    private Set<String> parseRoles(String value) {
        if (!StringUtils.hasText(value)) {
            return Collections.emptySet();
        }
        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .map(String::toUpperCase)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private Set<String> rolesOf(Integer userType) {
        if (userType == null) {
            return Collections.emptySet();
        }
        return switch (userType) {
            case 1 -> Set.of("RESIDENT");
            case 2 -> Set.of("DOCTOR");
            case 3 -> Set.of("HOSPITAL_ADMIN");
            case 4 -> Set.of("SUPER_ADMIN");
            default -> Collections.emptySet();
        };
    }

    private Long parseLong(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return Long.valueOf(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Integer parseInt(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return Integer.valueOf(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public record Operator(Long accountId, Set<String> roles, Long hospitalId, Long doctorId) {

        public boolean hasRole(String role) {
            return roles != null && roles.contains(role);
        }

        public boolean isSuperAdmin() {
            return hasRole("SUPER_ADMIN");
        }
    }
}
