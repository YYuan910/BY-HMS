package com.bycd.hospital.vo;

import lombok.Data;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/9 11:43
 * @Description: 医生某一天的排班（上午/下午各一条）
 */
@Data
public class ScheduleDayVO {

    private LocalDate workDate;
    private String weekday;
    private List<ScheduleVO> schedules = new ArrayList<>();
}
