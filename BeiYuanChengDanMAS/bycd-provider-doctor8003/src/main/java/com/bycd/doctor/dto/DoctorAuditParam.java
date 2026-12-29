package com.bycd.doctor.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/11 14:12
 * @Description: 医生资质审核参数。
 */
@Data
public class DoctorAuditParam {

    /**
     * 审核结果：1审核通过 2审核驳回
     */
    @NotNull(message = "审核结果不能为空")
    @Min(value = 1, message = "审核结果只能是1（通过）或2（驳回）")
    @Max(value = 2, message = "审核结果只能是1（通过）或2（驳回）")
    private Integer auditStatus;

    @Size(max = 255, message = "审核意见不能超过255个字符")
    private String auditRemark;
}
