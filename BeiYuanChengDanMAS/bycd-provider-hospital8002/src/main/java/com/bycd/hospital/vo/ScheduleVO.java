package com.bycd.hospital.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/9 11:43
 * @Description: 排班号源（号源查询主列表 / 医生排班详情）
 */
@Data
public class ScheduleVO {

    private Long id;
    private Long hospitalId;
    private String hospitalName;
    private Long deptId;
    private String deptName;
    private Long doctorId;
    private String doctorName;
    private String doctorTitleCode;
    private String doctorTitleName;
    private String avatarUrl;
    private String specialty;

    private LocalDate workDate;
    /**
     * 周一、周二……
     */
    private String weekday;
    /**
     * 时段：1上午 2下午
     */
    private Integer period;
    private String periodName;

    private Integer regFeeCent;
    /**
     * 挂号费（元），由分转换，保留两位小数
     */
    private BigDecimal regFeeYuan;

    private Integer totalQuota;
    private Integer bookedCount;
    /**
     * 剩余号源：优先按时段汇总，没有时段数据时用 totalQuota-bookedCount
     */
    private Integer remainingCount;
    /**
     * 状态：1已放号 2已停诊 3已过期
     */
    private Integer status;
    private String statusName;
    private Boolean soldOut;

    /**
     * 时段列表；主列表不返回，详情接口返回
     */
    private List<TimeSlotVO> slots;
}
