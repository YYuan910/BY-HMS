package com.bycd.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

@Data
public class BlacklistCreateDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long patientId;
    private Integer days;
    private String reason;
    private Long operatorId;
}
