package com.bycd.review.support;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12 10:36
 * @Description: 评价资格判断结果枚举。
 */
@Getter
@RequiredArgsConstructor
public enum ReviewEligibility {

    OK(null),
    STATUS_NOT_ALLOWED("只有已就诊的预约才能评价"),
    ALREADY_REVIEWED("该预约已评价"),
    EXPIRED("已超过可评价时间"),
    INFO_INCOMPLETE("预约信息不完整，暂不能评价");

    private final String message;
}
