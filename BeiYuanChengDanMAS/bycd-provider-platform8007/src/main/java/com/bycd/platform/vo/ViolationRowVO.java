package com.bycd.platform.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class ViolationRowVO {

    private Long id;
    private Long appointmentId;
    private String appointmentNo;
    private Long patientId;
    private String patientName;
    private String phone;
    private String nickname;
    private Long visitPersonId;
    private String visitPersonName;
    private Long hospitalId;
    private String hospitalName;
    private LocalDate violationDate;
    private Integer status;
    private String revokeReason;
    private String remark;
    private LocalDateTime createdAt;
}
