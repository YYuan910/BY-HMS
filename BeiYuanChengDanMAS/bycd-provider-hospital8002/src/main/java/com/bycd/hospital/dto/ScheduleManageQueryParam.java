package com.bycd.hospital.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * @author Yuan
 * @desc 医院端排班查询条件
 * @date 2026/11/17 15:40
 */
@Data
public class ScheduleManageQueryParam {

    /** 0待复核 1已放号 2已停诊 3已过期；不传查全部 */
    private Integer status;

    private Long doctorId;

    private Long deptId;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate workDate;

    private long pageNum = 1;

    private long pageSize = 10;
}
