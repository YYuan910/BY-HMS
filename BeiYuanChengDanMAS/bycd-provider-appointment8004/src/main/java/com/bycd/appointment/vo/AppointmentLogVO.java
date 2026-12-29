package com.bycd.appointment.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * @author 贝利亚大王
 * @desc 状态流水展示对象。
 *
 * <p>直接返回实体会把 operatorType 的数字和 null 的 operatorName 暴露给前端，
 * 这里做一次翻译：操作者类型转中文，状态码补中文。</p>
 *
 * @date 2026/11/15 21:39
 */
@Data
public class AppointmentLogVO {

    private Long id;

    private Long appointmentId;

    /** 变更前状态码，下单时为 null */
    private Integer fromStatus;
    private String fromStatusDesc;

    /** 变更后状态码 */
    private Integer toStatus;
    private String toStatusDesc;

    /** 操作者类型：1居民 2医生 3医院管理员 4平台管理员 5系统 */
    private Integer operatorType;
    private String operatorTypeDesc;

    private Long operatorId;
    private String operatorName;

    /** 变更说明 */
    private String remark;

    private LocalDateTime createdAt;

    /**
     * 操作者类型 → 中文
     */
    public static String operatorTypeDesc(Integer type) {
        if (type == null) {
            return "未知";
        }
        return switch (type) {
            case 1 -> "本人";
            case 2 -> "医生";
            case 3 -> "医院管理员";
            case 4 -> "平台管理员";
            case 5 -> "系统";
            default -> "未知";
        };
    }
}
