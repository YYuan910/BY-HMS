package com.bycd.appointment.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * @author 贝利亚大王
 * @desc 预约详情（聚合展示对象）。
 *
 * <p>把分散在多个服务里的信息组装到一起，前端一跳即可渲染详情页：</p>
 * <ul>
 *     <li>预约单本体（单号、状态、费用、序号、取号密码）</li>
 *     <li>就诊信息快照：医院 / 科室 / 医生 / 就诊人</li>
 *     <li>订单状态跟踪：进度时间轴 + 状态流水</li>
 *     <li>操作权限：能否退号、能否取号、能否评价</li>
 * </ul>
 *
 * <p>医院、科室、医生、就诊人的名称都是"下钻补充"的信息，即使下游服务不可用
 * 也不能让详情页 500 —— 拿不到就留空并降级，保证核心的预约单仍然可见。</p>
 *
 * <p><b>兼容性</b>：该对象同时被 {@code AppointmentFeignApi} 当作
 * {@code AppointmentDTO} 的数据源，评价服务按 JSON 字段名读取
 * {@code patientId / visitDate / timeSlot / hospitalName / deptName / doctorName /
 * status / createTime}，新增字段可以，改名不行。</p>
 *
 * @date 2026/11/15 21:41
 */
@Data
public class AppointmentDetailVO {

    /* ============ 预约单本体 ============ */
    private Long id;
    private String appointmentNo;

    /* ============ 医院 ============ */
    private Long hospitalId;
    private String hospitalName;
    private String hospitalAddress;
    private String hospitalPhone;

    /* ============ 科室 ============ */
    private Long deptId;
    private String deptName;
    private String deptLocation;

    /* ============ 医生 ============ */
    private Long doctorId;
    private String doctorName;
    private String doctorTitle;
    private String doctorSpecialty;

    /* ============ 就诊人 ============ */
    /** 下单居民ID，服务间共享 DTO 的 userId 取这个值 */
    private Long patientId;
    private Long visitPersonId;
    private String visitPersonName;
    private String visitPersonIdCardMask;
    private Integer visitPersonGender;
    private String visitPersonGenderDesc;
    private String visitPersonPhone;
    private String visitPersonRelation;

    /* ============ 就诊安排 ============ */
    private Long scheduleId;
    private Long slotId;
    private LocalDate visitDate;
    private String weekday;
    private Integer period;
    private String periodDesc;
    private String timeSlot;
    private LocalDateTime slotStartAt;
    private LocalDateTime slotEndAt;
    private Integer queueNo;

    /* ============ 费用与状态 ============ */
    private Integer feeCent;
    private Integer status;
    private String statusDesc;
    private String statusGroup;
    private Integer source;

    /* ============ 取号密码：仅待就诊/已取号才返回 ============ */
    private String pickupCode;

    /* ============ 关键时间 ============ */
    private LocalDateTime checkinAt;
    private LocalDateTime visitAt;
    private LocalDateTime cancelAt;
    private String cancelReason;
    private LocalDateTime createdAt;

    /** 兼容评价服务的 createTime 字段名 */
    private LocalDateTime createTime;

    /* ============ 操作权限 ============ */
    /** 能否退号（待就诊 + 未过退号截止时间） */
    private Boolean canCancel;
    /** 能否取号（待就诊 + 在就诊当天时间窗内） */
    private Boolean canCheckin;
    /** 能否评价（已就诊） */
    private Boolean canReview;
    /** 退号截止时间，前端展示"最晚可退至" */
    private LocalDateTime cancelDeadline;
    /** 最晚取号时间 */
    private LocalDateTime checkinDeadline;

    /* ============ 订单状态跟踪 ============ */
    /** 进度时间轴 */
    private AppointmentProgressVO progress;
    /** 状态流水（真实发生的变更） */
    private List<AppointmentLogVO> logs;
}
