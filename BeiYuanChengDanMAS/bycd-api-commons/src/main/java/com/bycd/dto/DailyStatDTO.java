package com.bycd.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;

@Data
public class DailyStatDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private LocalDate statDate;
    private Integer totalAppointments;
    private Integer cancelledCount;
    private Integer noShowCount;
    private Integer violationCount;
}
