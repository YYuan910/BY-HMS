package com.bycd.hospital.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * @author Yuan
 * @desc 停诊/替诊申请（bycd_hospital.schedule_stop_apply）
 * @date 2026/11/17 16:20
 */
@Data
@TableName("schedule_stop_apply")
public class ScheduleStopApply {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long scheduleId;

    private Long doctorId;

    private Long hospitalId;

    private String stopReason;

    /** 1停诊不替诊 2停诊并替诊 */
    private Integer stopType;

    private Long replaceDoctorId;

    private Integer affectedCount;

    /** 替诊实际迁移的预约数 */
    private Integer replacedCount;

    /** 0待审批 1审批通过 2审批驳回 3已撤销 */
    private Integer applyStatus;

    private Long auditBy;

    private LocalDateTime auditAt;

    private String auditRemark;

    /** 医生撤销时间 */
    private LocalDateTime cancelAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
