package com.bycd.appointment.enums;

import lombok.Getter;

import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * @author Yuan
 * @desc 就诊状态枚举 + 状态机。
 *
 * <p>状态流转只有下面这几条路，任何其它跳转都属于非法操作，统一抛
 * {@code APPOINTMENT_STATUS_ERROR}：</p>
 *
 * <pre>
 *                ┌──────────────► CANCELLED 已退号（本人/管理端退号）
 *                │
 *   (下单) ──► WAITING ──► CHECKED_IN ──► VISITED 已就诊
 *                │              │
 *                ├──────────────┴──────► NO_SHOW 已违约（超时未取号，定时任务）
 *                └──────────────────────► CLOSED  已取消（停诊/管理端取消）
 * </pre>
 *
 * <p>终态（{@link #isFinal()}）：已就诊、已退号、已违约、已取消，进入后不可再变更。</p>
 *
 * @date 2026/11/12 9:00
 */
@Getter
public enum AppointmentStatus {

    /** 已下单，等待就诊 */
    WAITING(1, "待就诊"),
    /** 已到院取号，等待叫号 */
    CHECKED_IN(2, "已取号"),
    /** 医生已接诊 */
    VISITED(3, "已就诊"),
    /** 用户/管理端退号，号源已释放 */
    CANCELLED(4, "已退号"),
    /** 超时未取号，系统判定违约 */
    NO_SHOW(5, "已违约"),
    /** 停诊或管理端取消 */
    CLOSED(6, "已取消");

    private final int code;
    private final String desc;

    private static final Map<Integer, AppointmentStatus> BY_CODE;

    /** 允许的状态流转：key 当前状态，value 可到达状态 */
    private static final Map<AppointmentStatus, Set<AppointmentStatus>> TRANSITIONS;

    static {
        Map<Integer, AppointmentStatus> byCode = new HashMap<>();
        for (AppointmentStatus status : values()) {
            byCode.put(status.code, status);
        }
        BY_CODE = Collections.unmodifiableMap(byCode);

        Map<AppointmentStatus, Set<AppointmentStatus>> transitions = new HashMap<>();
        // 待就诊：可以取号、退号、被判违约、被管理端取消
        transitions.put(WAITING, EnumSet.of(CHECKED_IN, CANCELLED, NO_SHOW, CLOSED));
        // 已取号：只能被接诊（已到院的用户不应再判违约）
        transitions.put(CHECKED_IN, EnumSet.of(VISITED));
        // 终态不可再流转
        transitions.put(VISITED, EnumSet.noneOf(AppointmentStatus.class));
        transitions.put(CANCELLED, EnumSet.noneOf(AppointmentStatus.class));
        transitions.put(NO_SHOW, EnumSet.noneOf(AppointmentStatus.class));
        transitions.put(CLOSED, EnumSet.noneOf(AppointmentStatus.class));
        TRANSITIONS = Collections.unmodifiableMap(transitions);
    }

    AppointmentStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 按状态码反查，找不到返回 null
     */
    public static AppointmentStatus of(Integer code) {
        return code == null ? null : BY_CODE.get(code);
    }

    /**
     * 按状态码取中文描述，未知状态返回"未知"
     */
    public static String descOf(Integer code) {
        AppointmentStatus status = of(code);
        return status == null ? "未知" : status.getDesc();
    }

    /**
     * 是否是合法状态码
     */
    public static boolean isValid(Integer code) {
        return code != null && BY_CODE.containsKey(code);
    }

    /**
     * 当前状态能否流转到目标状态
     */
    public boolean canTransitionTo(Integer targetCode) {
        AppointmentStatus target = of(targetCode);
        if (target == null) {
            return false;
        }
        return TRANSITIONS.getOrDefault(this, Collections.emptySet()).contains(target);
    }

    /**
     * 是否终态：终态不允许任何变更
     */
    public boolean isFinal() {
        return TRANSITIONS.getOrDefault(this, Collections.emptySet()).isEmpty();
    }

    /**
     * 是否仍在有效期内（待就诊 / 已取号），用于统计与同院限制
     */
    public boolean isActive() {
        return this == WAITING || this == CHECKED_IN;
    }
}
