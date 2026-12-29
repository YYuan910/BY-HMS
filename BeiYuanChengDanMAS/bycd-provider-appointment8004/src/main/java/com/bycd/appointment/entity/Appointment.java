package com.bycd.appointment.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * @author Yuan
 * @desc    预约挂号实体
 * @date 2026/11/12 9:01
 */

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("appointment")
public class Appointment {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String appointmentNo;

    private Long hospitalId;

    private Long deptId;

    private Long doctorId;

    private Long scheduleId;

    private Long slotId;

    private Long patientId;

    private Long visitPersonId;

    private LocalDate visitDate;

    private Integer period;

    private LocalDateTime slotStartAt;

    private LocalDateTime slotEndAt;

    private Integer queueNo;

    private String pickupCode;

    private Integer feeCent;

    private Integer status;

    private Integer source;

    private LocalDateTime checkinAt;

    private LocalDateTime visitAt;

    private LocalDateTime cancelAt;

    private String cancelReason;

    private Long cancelOperator;

    /**
     * 生成列，数据库自动计算，插入/更新都不能带它
     */
    @TableField(value = "active_flag",
            insertStrategy = FieldStrategy.NEVER,
            updateStrategy = FieldStrategy.NEVER)
    private Integer activeFlag;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}