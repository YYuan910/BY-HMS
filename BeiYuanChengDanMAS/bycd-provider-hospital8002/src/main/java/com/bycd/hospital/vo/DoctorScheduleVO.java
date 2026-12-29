package com.bycd.hospital.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/9 11:43
 * @Description: 医生排班日历（查看医生排班与时段）
 */
@Data
public class DoctorScheduleVO {

    private Long doctorId;
    private String doctorName;
    private String doctorTitleCode;
    private String doctorTitleName;
    private String avatarUrl;
    private String specialty;

    private Long hospitalId;
    private String hospitalName;
    private Long deptId;
    private String deptName;

    private Integer regFeeCent;
    private BigDecimal regFeeYuan;

    private LocalDate startDate;
    private LocalDate endDate;
    private List<ScheduleDayVO> days = new ArrayList<>();
}
