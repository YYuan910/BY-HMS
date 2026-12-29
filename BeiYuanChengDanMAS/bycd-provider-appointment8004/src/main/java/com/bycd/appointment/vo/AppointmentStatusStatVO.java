package com.bycd.appointment.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author 贝利亚大王
 * @desc 我的预约各状态数量，用于列表 Tab 角标。
 *
 * <p>口径与列表筛选一致：{@code pending} 是待就诊 + 已取号，
 * {@code invalid} 是退号 + 违约 + 取消，{@code total} 是全部。</p>
 *
 * @date 2026/11/15 22:05
 */
@Data
public class AppointmentStatusStatVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 全部 */
    private long total;

    /** 待就诊（含已取号） */
    private long pending;

    /** 已就诊 */
    private long visited;

    /** 已退号 */
    private long cancelled;

    /** 已违约 */
    private long noShow;

    /** 已取消 */
    private long closed;

    /** 已失效（退号 + 违约 + 取消） */
    private long invalid;
}
