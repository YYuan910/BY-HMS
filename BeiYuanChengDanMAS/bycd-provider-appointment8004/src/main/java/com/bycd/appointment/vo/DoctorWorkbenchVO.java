package com.bycd.appointment.vo;

import lombok.Data;

import java.time.LocalDate;

/**
 * @author Yuan
 * @desc 医生工作台当日概览
 * @date 2026/11/18 14:45
 */
@Data
public class DoctorWorkbenchVO {

    private LocalDate date;

    /** 当日预约总数 */
    private long total;

    /** 待就诊 */
    private long waiting;

    /** 已取号（候诊中） */
    private long checkedIn;

    /** 已就诊 */
    private long visited;
}
