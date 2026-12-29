package com.bycd.review.support;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12 10:34
 * @Description: 预约状态枚举，评价只允许已就诊状态。
 */
@Getter
@RequiredArgsConstructor
public enum AppointmentStatus {

    WAITING(1, "待就诊"),
    CHECKED_IN(2, "已取号"),
    VISITED(3, "已就诊"),
    REFUNDED(4, "已退号"),
    NO_SHOW(5, "已违约"),
    CANCELLED(6, "已取消");

    private final int code;
    private final String label;

    public static String labelOf(Integer code) {
        if (code == null) {
            return "未知";
        }
        for (AppointmentStatus status : values()) {
            if (status.code == code) {
                return status.label;
            }
        }
        return "未知";
    }
}
