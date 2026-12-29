package com.bycd.appointment.entity;

import com.baomidou.mybatisplus.annotation.IdType;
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
 * @desc    违约实体
 * @date 2026/11/12 9:16
 */

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("violation_record")
public class ViolationRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long appointmentId;

    private Long patientId;

    private Long visitPersonId;

    private Long hospitalId;

    private LocalDate violationDate;

    private Integer status;

    private Long revokeBy;

    private LocalDateTime revokeAt;

    private String revokeReason;

    private String remark;

    private LocalDateTime createdAt;
}
