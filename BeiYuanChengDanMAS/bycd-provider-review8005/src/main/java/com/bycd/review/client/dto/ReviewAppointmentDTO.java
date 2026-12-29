package com.bycd.review.client.dto;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12
 * @Description: 评价模块对预约模块的只读视图，只依赖 JSON 字段。
 */
@Data
public class ReviewAppointmentDTO {

    private Long id;
    private String appointmentNo;

    /** 兼容字段：预约模块可能只返回 userId */
    private Long userId;

    /** 下单居民ID，优先使用 */
    private Long patientId;

    /** 实际就诊人ID */
    private Long visitPersonId;

    private Long hospitalId;
    private String hospitalName;

    private Long deptId;
    private String deptName;

    private Long doctorId;
    private String doctorName;

    /** 预约模块现有字段：就诊日期 */
    private LocalDate appointmentDate;

    /** 新字段：就诊日期，优先使用 */
    private LocalDate visitDate;

    private String timeSlot;

    /** 1待就诊 2已取号 3已就诊 4已退号 5已违约 6已取消 */
    private Integer status;

    private LocalDateTime createTime;
}
