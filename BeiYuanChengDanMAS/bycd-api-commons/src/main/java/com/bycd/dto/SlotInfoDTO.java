package com.bycd.dto;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * @author Yuan
 * @desc 号源时段详情（服务间共享）。
 * <p>预约服务创建预约前，用它拿到时段、排班、医生、挂号费和剩余号源。</p>
 * @date 2026/11/12 9:45
 */
@Data
public class SlotInfoDTO {

    private Long slotId;
    private Long scheduleId;
    private Long hospitalId;
    private Long deptId;
    private Long doctorId;

    /** 就诊日期 */
    private LocalDate workDate;

    /** 1上午 2下午 */
    private Integer period;

    private LocalTime startTime;
    private LocalTime endTime;

    /** 就诊时段开始时间 = workDate + startTime */
    private LocalDateTime slotStartAt;

    /** 就诊时段结束时间 = workDate + endTime */
    private LocalDateTime slotEndAt;

    /** 挂号费，单位：分 */
    private Integer feeCent;

    private Integer quota;
    private Integer usedCount;

    /** 剩余号源 */
    private Integer remainCount;

    /** 时段状态：1可用 0停用 */
    private Integer status;
}
