package com.bycd.hospital.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 医生端停诊申请，含排班与审批信息。
 *
 * @author 贝利亚大王
 * @date 2026/11/19
 */
@Data
public class DoctorStopApplyVO {

    private Long id;

    private Long scheduleId;

    private LocalDate workDate;

    private Integer period;

    private String periodName;

    private Long doctorId;

    private String doctorName;

    private String stopReason;

    /** 1停诊不替诊 2停诊并替诊 */
    private Integer stopType;

    private String stopTypeName;

    private Long replaceDoctorId;

    private String replaceDoctorName;

    /** 停诊影响或替诊迁移的预约数 */
    private Integer affectedCount;

    /** 替诊实际迁移的预约数 */
    private Integer replacedCount;

    /** 0待审批 1已通过 2已驳回 3已撤销 */
    private Integer applyStatus;

    private String applyStatusName;

    private String auditRemark;

    private LocalDateTime auditAt;

    private LocalDateTime createdAt;

    private LocalDateTime cancelAt;

    /** 待审批时可以撤销 */
    private Boolean canCancel;
}
