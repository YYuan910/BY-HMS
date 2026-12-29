package com.bycd.hospital.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 审核请求（医院入驻 / 科室通用）。
 *
 * @author 贝利亚大王
 * @date 2026/11/18
 */
@Data
public class AuditParam {

    /** 1通过 2驳回 */
    @NotNull(message = "审核结果不能为空")
    @Min(value = 1, message = "审核结果只能是 1 或 2")
    @Max(value = 2, message = "审核结果只能是 1 或 2")
    private Integer auditStatus;

    @Size(max = 255, message = "审核意见不能超过 255 字")
    private String auditRemark;
}
