package com.bycd.dto;
import lombok.Data;

import java.time.LocalDate;

/**
 * @author Yuan
 * @desc 就诊人信息（服务间共享，不含身份证明文）。
 * @date 2026/11/12 9:47
 */
@Data
public class VisitPersonDTO {

    private Long id;
    private Long patientId;
    private Long accountId;
    private String personName;
    private String idCardMask;
    private Integer gender;
    private LocalDate birthDate;
    private String phone;
    private String relation;
}
