package com.bycd.hospital.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/**
 * 医生提交的单条排班计划。
 *
 * @author 贝利亚大王
 * @date 2026/11/19
 */
@Data
public class DoctorScheduleSubmitParam {

    @NotNull(message = "出诊日期不能为空")
    private LocalDate workDate;

    /** 1上午 2下午 */
    @NotNull(message = "时段不能为空")
    @Min(value = 1, message = "时段只能是 1 或 2")
    @Max(value = 2, message = "时段只能是 1 或 2")
    private Integer period;

    /** 科室不传时默认取医生所属科室 */
    private Long deptId;

    @NotNull(message = "号源数不能为空")
    @Min(value = 1, message = "号源数至少为 1")
    @Max(value = 100, message = "单条排班号源数不能超过 100")
    private Integer totalQuota;

    /** 挂号费，单位分；不传按 0 处理 */
    @Min(value = 0, message = "挂号费不能为负数")
    @Max(value = 1000000, message = "挂号费超出上限")
    private Integer regFeeCent;

    @Size(max = 255, message = "备注不能超过 255 字")
    private String remark;
}
