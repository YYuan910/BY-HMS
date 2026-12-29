package com.bycd.appointment.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * @author 贝利亚大王
 * @desc 预约列表行。
 *
 * <p>列表只放"一屏能看完"的字段：就诊时间、医院/科室/医生、就诊人、状态。
 * 取号密码只在"待就诊/已取号"时返回，退号、违约、取消后置空，避免历史单被批量抓取。</p>
 *
 * @date 2026/11/15 21:35
 */
@Data
public class AppointmentListItemVO {

    private Long id;

    /** 预约单号，前端展示可复制 */
    private String appointmentNo;

    private Long hospitalId;
    private String hospitalName;

    private Long deptId;
    private String deptName;

    private Long doctorId;
    private String doctorName;

    /** 医生职称中文名 */
    private String doctorTitle;

    private Long visitPersonId;
    private String visitPersonName;

    /** 就诊日期 */
    private LocalDate visitDate;

    /** 周几，如"周三" */
    private String weekday;

    /** 1上午 2下午 */
    private Integer period;
    private String periodDesc;

    /** 就诊时段，如 09:00-09:30 */
    private String timeSlot;

    private LocalDateTime slotStartAt;
    private LocalDateTime slotEndAt;

    /** 就诊序号 */
    private Integer queueNo;

    /**
     * 取号密码。
     * 仅"待就诊/已取号"状态返回，其余状态为 null。
     */
    private String pickupCode;

    private Integer feeCent;

    /** 状态码与文案 */
    private Integer status;
    private String statusDesc;

    /** 状态归属的分组，方便前端着色 */
    private String statusGroup;

    /** 当前状态能否退号 */
    private Boolean canCancel;

    /** 当前状态能否评价 */
    private Boolean canReview;

    private Integer source;
    private LocalDateTime createdAt;
}
