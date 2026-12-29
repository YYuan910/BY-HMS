package com.bycd.hospital.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * @author Yuan
 * @desc 医院端手工新增排班
 * @date 2026/12/24
 */
@Data
public class HospitalScheduleCreateParam {

    private Long doctorId;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate workDate;

    /** 1 上午 2 下午 */
    private Integer period;

    private Integer totalQuota;

    /** 挂号费（分），不传则用医生默认挂号费 */
    private Integer regFeeCent;

    private String remark;
}
