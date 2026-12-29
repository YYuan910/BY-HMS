package com.bycd.hospital.dto;

import lombok.Data;

import java.time.LocalDate;

/**
 * 医生排班查询条件。
 *
 * @author 贝利亚大王
 * @date 2026/11/19
 */
@Data
public class DoctorScheduleQueryParam {

    /** 开始日期，默认今天 */
    private LocalDate startDate;

    /** 结束日期，默认今天之后 30 天 */
    private LocalDate endDate;

    /** 排班状态，不传表示全部 */
    private Integer status;

    private Integer pageNum = 1;

    private Integer pageSize = 100;
}
