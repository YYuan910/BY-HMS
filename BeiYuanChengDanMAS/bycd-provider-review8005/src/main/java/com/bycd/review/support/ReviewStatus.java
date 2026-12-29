package com.bycd.review.support;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12 10:32
 * @Description: 评价状态枚举。
 */
@Getter
@RequiredArgsConstructor
public enum ReviewStatus {

    PENDING(0, "待审核"),
    PUBLISHED(1, "已发布"),
    HIDDEN(2, "已隐藏"),
    VIOLATION(3, "违规");

    private final int code;
    private final String label;

    public static String labelOf(Integer code) {
        if (code == null) {
            return "未知";
        }
        for (ReviewStatus status : values()) {
            if (status.code == code) {
                return status.label;
            }
        }
        return "未知";
    }
}