package com.bycd.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class ViolationRecordDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long appointmentId;
    private String appointmentNo;
    private Long patientId;
    private Long visitPersonId;
    private Long hospitalId;
    private LocalDate violationDate;
    private Integer status;
    private String revokeReason;
    private String remark;
    private LocalDateTime createdAt;
}
