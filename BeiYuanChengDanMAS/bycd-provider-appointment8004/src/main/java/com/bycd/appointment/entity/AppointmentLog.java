package com.bycd.appointment.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * @author Yuan
 * @desc   预约状态流水实体/只增不改
 * @date 2026/11/12 9:15
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("appointment_log")
public class AppointmentLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long appointmentId;

    private Integer fromStatus;

    private Integer toStatus;

    private Integer operatorType;

    private Long operatorId;

    private String operatorName;

    private String remark;

    private LocalDateTime createdAt;
}