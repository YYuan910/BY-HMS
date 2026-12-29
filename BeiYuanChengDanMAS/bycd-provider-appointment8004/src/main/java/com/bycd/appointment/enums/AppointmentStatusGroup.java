package com.bycd.appointment.enums;

import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * @author 贝利亚大王
 * @desc 预约列表的状态分组筛选。
 *
 * <p>前端列表一般按"待就诊 / 已就诊 / 已失效"三个 Tab 展示，而不是逐个状态点选。
 * 分组把多状态收敛成一个参数，避免前端拼 {@code status=1&status=2}。</p>
 *
 * <p>传空或 {@code ALL} 表示不筛选；传数字状态码时走精确匹配。</p>
 *
 * @date 2026/11/15 21:30
 */
@Getter
public enum AppointmentStatusGroup {

    /** 全部：不追加状态条件 */
    ALL("全部"),
    /** 待就诊：已下单或已取号，还没看诊 */
    PENDING("待就诊", AppointmentStatus.WAITING, AppointmentStatus.CHECKED_IN),
    /** 已就诊：完成看诊 */
    VISITED("已就诊", AppointmentStatus.VISITED),
    /** 已退号 */
    CANCELLED("已退号", AppointmentStatus.CANCELLED),
    /** 已违约 */
    NO_SHOW("已违约", AppointmentStatus.NO_SHOW),
    /** 已取消 */
    CLOSED("已取消", AppointmentStatus.CLOSED),
    /** 已失效：退号 + 违约 + 取消，列表"无效单"聚合 */
    INVALID("已失效", AppointmentStatus.CANCELLED, AppointmentStatus.NO_SHOW, AppointmentStatus.CLOSED);

    private final String desc;
    private final List<Integer> codes;

    AppointmentStatusGroup(String desc, AppointmentStatus... statuses) {
        this.desc = desc;
        this.codes = Arrays.stream(statuses).map(AppointmentStatus::getCode).toList();
    }

    /**
     * 是否需要追加状态条件
     */
    public boolean isFiltering() {
        return !this.codes.isEmpty();
    }

    /**
     * 宽松解析：忽略大小写与首尾空格，支持中文描述，非法值返回 {@code null}
     */
    public static AppointmentStatusGroup parse(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        String normalized = trimmed.toUpperCase(Locale.ROOT);
        for (AppointmentStatusGroup group : values()) {
            if (group.name().equals(normalized) || group.desc.equals(trimmed)) {
                return group;
            }
        }
        return null;
    }

    /**
     * 单个状态码归属的分组，用于列表着色；{@code ALL}/{@code INVALID} 这类聚合分组不参与
     *
     * @return 未知状态返回 {@code null}
     */
    public static String nameOfStatus(Integer statusCode) {
        if (statusCode == null) {
            return null;
        }
        for (AppointmentStatusGroup group : values()) {
            if (group != ALL && group != INVALID && group.codes.contains(statusCode)) {
                return group.name();
            }
        }
        return null;
    }
}
