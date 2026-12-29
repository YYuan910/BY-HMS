package com.bycd.hospital.support;

import com.bycd.exception.BusinessException;
import com.bycd.result.ReturnCodeEnum;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * @author 贝利亚大王
 * @desc 居民身份解析器。
 *
 * <p>医院服务没有引入 Sa-Token（见 pom），所以居民身份只能从<b>网关校验令牌后写入的
 * 请求头</b>里取：{@code X-Patient-Id} 是居民实名ID，{@code X-User-Id} 是登录账号ID。</p>
 *
 * <p>同时要求两个头都存在，是为了保证"请求真的经过了网关"。
 * 缺任何一个都按未登录处理，避免有人直连 8002 端口读别人的报告。</p>
 *
 * @date 2026/11/15 23:03
 */
@Component
public class ResidentIdentityResolver {

    /** 网关写入的登录账号ID */
    private static final String HEADER_USER_ID = "X-User-Id";
    /** 网关写入的居民实名ID */
    private static final String HEADER_PATIENT_ID = "X-Patient-Id";

    /**
     * 取当前登录居民ID。
     *
     * @throws BusinessException 未登录（401）或未实名（REALNAME_REQUIRED）
     */
    public Long requirePatientId() {
        HttpServletRequest request = currentRequest();
        if (request == null) {
            throw new BusinessException(ReturnCodeEnum.RC401);
        }
        Long accountId = parseLong(request.getHeader(HEADER_USER_ID));
        if (accountId == null) {
            throw new BusinessException(ReturnCodeEnum.RC401);
        }
        Long patientId = parseLong(request.getHeader(HEADER_PATIENT_ID));
        if (patientId == null) {
            throw new BusinessException(ReturnCodeEnum.REALNAME_REQUIRED);
        }
        return patientId;
    }

    /**
     * 取当前操作人，未登录返回 null（管理端场景用）
     */
    public Operator current() {
        HttpServletRequest request = currentRequest();
        if (request == null) {
            return null;
        }
        Long accountId = parseLong(request.getHeader(HEADER_USER_ID));
        if (accountId == null) {
            return null;
        }
        return new Operator(
                accountId,
                parseLong(request.getHeader(HEADER_PATIENT_ID)),
                parseInt(request.getHeader("X-User-Type")),
                parseLong(request.getHeader("X-Hospital-Id")));
    }

    /**
     * 要求医院管理员/平台管理员身份，返回可操作的医院范围。
     *
     * @return 平台管理员返回 null（不限医院），医院管理员返回本院ID
     * @throws BusinessException 非管理端身份（403）
     */
    public Long requireManagerHospitalScope() {
        Operator operator = current();
        if (operator == null) {
            throw new BusinessException(ReturnCodeEnum.RC401);
        }
        // 4 平台管理员：不限医院
        if (operator.userType() != null && operator.userType() == 4) {
            return null;
        }
        // 3 医院管理员：只能操作本院
        if (operator.userType() != null && operator.userType() == 3) {
            if (operator.hospitalId() == null) {
                throw new BusinessException(ReturnCodeEnum.RC403, "当前账号未绑定医院");
            }
            return operator.hospitalId();
        }
        throw new BusinessException(ReturnCodeEnum.RC403, "仅医院管理员或平台管理员可操作");
    }

    public Long requireAccountId() {
        Operator operator = current();
        if (operator == null) {
            throw new BusinessException(ReturnCodeEnum.RC401);
        }
        return operator.accountId();
    }

    /**
     * 要求平台管理员（userType=4），否则 403
     */
    public void requirePlatformAdmin() {
        Operator operator = current();
        if (operator == null) {
            throw new BusinessException(ReturnCodeEnum.RC401);
        }
        if (operator.userType() == null || operator.userType() != 4) {
            throw new BusinessException(ReturnCodeEnum.RC403, "仅平台管理员可操作");
        }
    }

    /**
     * 要求已绑定医院的医院管理员（userType=3 且 hospitalId>0）
     */
    public Long requireBoundHospital() {
        Operator operator = current();
        if (operator == null) {
            throw new BusinessException(ReturnCodeEnum.RC401);
        }
        if (operator.userType() == null || operator.userType() != 3) {
            throw new BusinessException(ReturnCodeEnum.RC403, "仅医院管理员可操作");
        }
        if (operator.hospitalId() == null || operator.hospitalId() <= 0) {
            throw new BusinessException(ReturnCodeEnum.HOSPITAL_SCOPE_REQUIRED);
        }
        return operator.hospitalId();
    }

    private HttpServletRequest currentRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            return attributes.getRequest();
        }
        return null;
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

    /**
     * @param accountId  登录账号ID
     * @param patientId  居民实名ID，未实名为 null
     * @param userType   1居民 2医生 3医院管理员 4平台管理员
     * @param hospitalId 所属医院ID，医生/医院管理员才有
     */
    public record Operator(Long accountId, Long patientId, Integer userType, Long hospitalId) {
    }
}
