package com.bycd.appointment.support;

import com.bycd.exception.BusinessException;
import com.bycd.result.ReturnCodeEnum;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * @author 贝利亚大王
 * @desc 从网关写入的请求头解析当前操作人。
 *
 * <p>为什么必须读请求头而不是读请求参数：{@code X-Doctor-Id} 是网关在校验完令牌后
 * 根据登录态写入的，并且 {@code RequestPreprocessFilter} 会先剥掉客户端自己带的同名头。
 * 如果改用 {@code ?doctorId=} 这种参数，居民就能随便填一个医生ID，
 * 把自己的预约标成"已就诊"。</p>
 *
 * @date 2026/11/15 22:45
 */
@Component
public class AppointmentOperatorContext {

    /** 网关写入的操作人ID */
    private static final String HEADER_USER_ID = "X-User-Id";
    /** 网关写入的用户类型：1居民 2医生 3医院管理员 4平台管理员 */
    private static final String HEADER_USER_TYPE = "X-User-Type";
    /** 网关写入的医生ID，只有医生身份才有 */
    private static final String HEADER_DOCTOR_ID = "X-Doctor-Id";

    /**
     * 当前请求的操作人；非 Web 线程（定时任务）返回 null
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
                parseInt(request.getHeader(HEADER_USER_TYPE)),
                parseLong(request.getHeader(HEADER_DOCTOR_ID)));
    }

    /**
     * 取当前医生身份，非医生身份直接拒绝。
     *
     * <p>医生端接口用它代替"相信前端传的 doctorId"。</p>
     */
    public Long requireDoctorId() {
        Operator operator = current();
        if (operator == null) {
            throw new BusinessException(ReturnCodeEnum.RC401);
        }
        if (operator.doctorId() == null) {
            throw new BusinessException(ReturnCodeEnum.RC403, "仅医生可操作");
        }
        return operator.doctorId();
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
     * @param accountId 登录账号ID
     * @param userType  用户类型：1居民 2医生 3医院管理员 4平台管理员
     * @param doctorId  医生ID，非医生为 null
     */
    public record Operator(Long accountId, Integer userType, Long doctorId) {
    }
}
