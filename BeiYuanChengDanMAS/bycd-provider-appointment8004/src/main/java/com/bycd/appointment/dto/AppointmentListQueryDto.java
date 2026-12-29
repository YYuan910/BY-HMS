package com.bycd.appointment.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/**
 * @author 贝利亚大王
 * @desc 我的预约列表查询条件。
 *
 * <p>筛选维度：</p>
 * <ul>
 *     <li>{@code status}：精确状态码 1-6，见 {@code AppointmentStatus}</li>
 *     <li>{@code statusGroup}：状态分组 PENDING/VISITED/CANCELLED/NO_SHOW/CLOSED/INVALID/ALL，
 *         给列表顶部 Tab 用；两者同时传时以 {@code status} 为准</li>
 *     <li>{@code dateScope}：相对日期范围 TODAY/UPCOMING/HISTORY，与 {@code visitDateFrom/To} 互斥</li>
 *     <li>{@code keyword}：预约单号 / 取号密码，模糊匹配</li>
 * </ul>
 *
 * @date 2026/11/15 21:34
 */
@Data
public class AppointmentListQueryDto {

    /** 精确状态码：1待就诊 2已取号 3已就诊 4已退号 5已违约 6已取消 */
    @Min(value = 1, message = "状态码不合法")
    @Max(value = 6, message = "状态码不合法")
    private Integer status;

    /** 状态分组，见 AppointmentStatusGroup */
    private String statusGroup;

    /** 相对日期范围：TODAY 今天 / UPCOMING 今天及以后 / HISTORY 今天以前 */
    private String dateScope;

    /** 就诊日期起，含 */
    private LocalDate visitDateFrom;

    /** 就诊日期止，含 */
    private LocalDate visitDateTo;

    /** 预约单号 / 取号密码关键字 */
    @Size(max = 32, message = "关键字不能超过32个字符")
    private String keyword;

    /** 只看某个就诊人的预约 */
    private Long visitPersonId;

    /** 只看某家医院的预约 */
    private Long hospitalId;

    /** 排序：SLOT_ASC / SLOT_DESC / CREATED_DESC；不传按状态自动选择 */
    private String sort;

    @Min(value = 1, message = "页码从1开始")
    private long page = 1;

    @Min(value = 1, message = "每页条数至少1")
    @Max(value = 50, message = "每页最多50条")
    private long size = 10;
}
