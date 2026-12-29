package com.bycd.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Data
public class PlatformMonitorDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Integer days;
    private LocalDate startDate;
    private LocalDate endDate;
    private Integer totalAppointments;
    private Integer cancelledCount;
    private Integer closedCount;
    private Integer noShowCount;
    private Integer visitedCount;
    private Integer waitingCount;
    private Integer checkedInCount;
    private Integer violationCount;
    private Double cancelRate;
    private Double violationRate;
    private Integer activeBlacklistCount;
    private List<HospitalStatDTO> hospitalStats = new ArrayList<>();
    private List<DailyStatDTO> dailyStats = new ArrayList<>();
}
