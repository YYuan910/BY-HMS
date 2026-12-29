package com.bycd.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
public class BlacklistDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long patientId;
    private Integer violationCount;
    private String reason;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private Integer status;
    private Long operatorId;
    private LocalDateTime releaseAt;
    private String releaseReason;
    private LocalDateTime createdAt;
}
