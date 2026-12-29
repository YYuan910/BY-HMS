package com.bycd.hospital.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/9 11:40
 * @Description: 医生排班表（bycd_hospital.schedule）
 *
 * <p>号源查询的主表。status=1（已放号）的排班才对患者可见，
 * 剩余号源 = total_quota - booked_count，具体到时段则以 time_slot 为准。</p>
 */
@Data
@TableName("schedule")
public class Schedule {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long hospitalId;
    private Long deptId;
    private Long doctorId;
    private LocalDate workDate;
    /**
     * 时段：1上午 2下午
     */
    private Integer period;
    private Integer regFeeCent;
    private Integer totalQuota;
    private Integer bookedCount;
    /**
     * 状态：0待复核 1已放号 2已停诊 3已过期
     */
    private Integer status;
    /**
     * 来源：1医生提交 2医院导入 3医院代排
     */
    private Integer source;
    private Long auditBy;
    private LocalDateTime auditAt;
    private String auditRemark;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
