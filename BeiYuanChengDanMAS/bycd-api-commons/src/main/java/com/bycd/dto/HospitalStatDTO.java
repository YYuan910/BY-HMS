package com.bycd.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

@Data
public class HospitalStatDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long hospitalId;
    private String hospitalName;
    private Integer totalAppointments;
    private Integer cancelledCount;
    private Integer noShowCount;
    private Integer visitedCount;
    private Integer closedCount;
    private Integer violationCount;
    private Double cancelRate;
    private Double violationRate;
}
