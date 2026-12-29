package com.bycd.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 预约单信息（服务间共享）。
 *
 * <p>评价服务要校验"这条预约能不能评价"，消息服务要发"预约成功/取消"通知，
 * 都通过 {@code AppointmentFeignApi} 拿该对象。</p>
 *
 * <p><b>字段命名有两套，都是刻意保留的：</b></p>
 * <ul>
 *     <li>{@code userId} 是历史字段，指下单居民ID；{@code patientId} 是同一含义的新名字，
 *         新代码请用它。评价服务的 {@code ReviewAppointmentDTO} 优先读 patientId，
 *         为空时回落到 userId</li>
 *     <li>{@code appointmentDate} 与 {@code visitDate} 同值，评价服务早期只读前者</li>
 * </ul>
 */
@Data
@Schema(description = "预约单信息")
public class AppointmentDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "预约ID")
    private Long id;

    @Schema(description = "预约单号")
    private String appointmentNo;

    @Schema(description = "下单居民ID（历史字段名，等同 patientId）")
    private Long userId;

    @Schema(description = "下单居民ID")
    private Long patientId;

    @Schema(description = "实际就诊人ID")
    private Long visitPersonId;

    @Schema(description = "就诊人姓名")
    private String userName;

    @Schema(description = "医生ID")
    private Long doctorId;

    @Schema(description = "医生姓名")
    private String doctorName;

    @Schema(description = "医院ID")
    private Long hospitalId;

    @Schema(description = "医院名称")
    private String hospitalName;

    @Schema(description = "科室ID")
    private Long deptId;

    @Schema(description = "科室名称")
    private String deptName;

    @Schema(description = "排班ID")
    private Long scheduleId;

    @Schema(description = "就诊日期（历史字段名，等同 visitDate）")
    private LocalDate appointmentDate;

    @Schema(description = "就诊日期")
    private LocalDate visitDate;

    @Schema(description = "就诊时段，例如 09:00-09:30")
    private String timeSlot;

    @Schema(description = "挂号费，单位：元")
    private BigDecimal fee;

    @Schema(description = "状态：1待就诊 2已取号 3已就诊 4已退号 5已违约 6已取消")
    private Integer status;

    @Schema(description = "备注（取消原因等）")
    private String remark;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
