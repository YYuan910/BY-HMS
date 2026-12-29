package com.bycd.platform.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class BlacklistRowVO {

    private Long id;
    private Long patientId;
    private String patientName;
    private String phone;
    private String nickname;
    private Integer violationCount;
    private String reason;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private Integer status;
    private Long operatorId;
    private LocalDateTime releaseAt;
    private String releaseReason;
    private LocalDateTime createdAt;
    private Boolean active;
}
