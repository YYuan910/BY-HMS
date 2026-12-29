package com.bycd.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;

@Data
public class PatientDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long accountId;
    private String realName;
    private String idCardMask;
    private Integer gender;
    private LocalDate birthDate;
    private Integer verifyStatus;
}
