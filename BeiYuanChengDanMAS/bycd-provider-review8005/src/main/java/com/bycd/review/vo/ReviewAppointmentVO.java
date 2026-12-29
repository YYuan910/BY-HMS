package com.bycd.review.vo;

import lombok.Data;

import java.time.LocalDate;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12 10:58
 * @Description: 评价页预约信息快照。
 */
@Data
public class ReviewAppointmentVO {
    private Long id;
    private String appointmentNo;
    private Long hospitalId;
    private String hospitalName;
    private Long deptId;
    private String deptName;
    private Long doctorId;
    private String doctorName;
    private LocalDate visitDate;
    private String timeSlot;
    private Integer status;
    private String statusName;
}
