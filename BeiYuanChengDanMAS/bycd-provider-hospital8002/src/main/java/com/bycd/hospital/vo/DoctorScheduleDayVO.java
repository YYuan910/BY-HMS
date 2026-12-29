package com.bycd.hospital.vo;

import lombok.Data;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 按日期分组的医生排班。
 *
 * @author 贝利亚大王
 * @date 2026/11/19
 */
@Data
public class DoctorScheduleDayVO {

    private LocalDate date;

    private String weekday;

    private List<DoctorSelfScheduleVO> schedules = new ArrayList<>();
}
