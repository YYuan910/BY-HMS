package com.bycd.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalTime;

/**
 * 排班下的活跃预约摘要，停诊替诊迁移预约时使用。
 *
 * 只包含迁移所需的字段，不暴露患者姓名等敏感信息。
 *
 * @author 贝利亚大王
 * @date 2026/11/19
 */
@Data
public class ScheduleAppointmentDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;

    private Long slotId;

    /** 预约状态：1待就诊 2已取号 */
    private Integer status;

    private Integer queueNo;

    private Long patientId;

    private Long visitPersonId;

    /** 原时段开始时间，用于匹配替诊排班的同名时段 */
    private LocalTime slotStartTime;

    private LocalTime slotEndTime;
}
