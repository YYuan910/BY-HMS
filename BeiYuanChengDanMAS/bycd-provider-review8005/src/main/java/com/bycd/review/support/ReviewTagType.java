package com.bycd.review.support;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12 10:33
 * @Description: 评价标签类型枚举。
 */
@Getter
@RequiredArgsConstructor
public enum ReviewTagType {

    GOOD(1, "好评"),
    BAD(2, "差评");

    private final int code;
    private final String label;

    public static String labelOf(Integer code) {
        if (code == null) {
            return "未知";
        }
        for (ReviewTagType type : values()) {
            if (type.code == code) {
                return type.label;
            }
        }
        return "未知";
    }
}
