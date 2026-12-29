package com.bycd.hospital.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * @author Yuan
 * @desc 停诊申请列表行
 * @date 2026/11/17 16:23
 */
@Data
public class StopApplyVO {

    private Long id;
    private Long scheduleId;
    private Long doctorId;
    private String doctorName;
    private Long hospitalId;
    private String stopReason;
    private Integer stopType;
    private Long replaceDoctorId;
    private Integer affectedCount;
    private Integer applyStatus;
    private String applyStatusDesc;
    private String auditRemark;
    private LocalDateTime auditAt;
    private LocalDateTime createdAt;
    private LocalDate workDate;
    private Integer period;
    private String periodDesc;
}
