package com.bycd.hospital.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 医生本人视角的一条排班，包含待复核和驳回状态。
 *
 * @author 贝利亚大王
 * @date 2026/11/19
 */
@Data
public class DoctorSelfScheduleVO {

    private Long id;

    private Long hospitalId;

    private Long deptId;
    /** 科室名称 */
    private String deptName;

    private LocalDate workDate;

    /** 1上午 2下午 */
    private Integer period;

    private String periodName;

    /** 0待复核 1已放号 2已停诊 3已过期 4已驳回 */
    private Integer status;

    private String statusName;

    private Integer regFeeCent;

    private Integer totalQuota;

    private Integer bookedCount;

    private Integer remainCount;

    /** 1医生提交 2医院导入 3医院代排 */
    private Integer source;

    private String auditRemark;

    private LocalDateTime auditAt;

    private LocalDateTime createdAt;

    /** 已生成的时间段，未放号时为空 */
    private List<TimeSlotVO> slots;

    /** 被驳回，可修改后重新提交 */
    private Boolean canResubmit;

    /** 已放号，可以申请停诊 */
    private Boolean canStop;
}
