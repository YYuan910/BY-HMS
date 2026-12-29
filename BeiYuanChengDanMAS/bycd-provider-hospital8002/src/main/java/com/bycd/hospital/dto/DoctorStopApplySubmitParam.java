package com.bycd.hospital.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 医生提交停诊申请。
 *
 * @author 贝利亚大王
 * @date 2026/11/19
 */
@Data
public class DoctorStopApplySubmitParam {

    @NotNull(message = "排班ID不能为空")
    private Long scheduleId;

    @NotBlank(message = "停诊原因不能为空")
    @Size(min = 2, max = 255, message = "停诊原因需在 2 到 255 字之间")
    private String stopReason;

    /** 1停诊不替诊 2停诊并替诊 */
    @NotNull(message = "停诊类型不能为空")
    @Min(value = 1, message = "停诊类型只能是 1 或 2")
    @Max(value = 2, message = "停诊类型只能是 1 或 2")
    private Integer stopType;

    /** 替诊医生ID，停诊并替诊时必填 */
    private Long replaceDoctorId;
}
