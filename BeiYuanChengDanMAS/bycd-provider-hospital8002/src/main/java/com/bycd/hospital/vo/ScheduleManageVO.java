package com.bycd.hospital.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * @author Yuan
 * @desc 医院端排班列表行
 * @date 2026/11/17 15:42
 */
@Data
public class ScheduleManageVO {

    private Long id;
    private Long hospitalId;
    private Long deptId;
    private String deptName;
    private Long doctorId;
    private String doctorName;
    private LocalDate workDate;
    private Integer period;
    private String periodDesc;
    private Integer regFeeCent;
    private Integer totalQuota;
    private Integer bookedCount;
    private Integer status;
    private String statusDesc;
    private Integer source;
    private String auditRemark;
    private LocalDateTime auditAt;
    private LocalDateTime createdAt;
    /** 已生成的时段数量，0 表示还没放号 */
    private Long slotCount;
}
