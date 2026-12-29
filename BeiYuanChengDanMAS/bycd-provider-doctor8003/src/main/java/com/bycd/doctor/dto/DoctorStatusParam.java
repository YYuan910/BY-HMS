package com.bycd.doctor.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/11 14:12
 * @Description: 医生启用/停用参数。
 */
@Data
public class DoctorStatusParam {

    /**
     * 状态：1正常 0停诊或停用
     */
    @NotNull(message = "状态不能为空")
    @Min(value = 0, message = "状态只能是0或1")
    @Max(value = 1, message = "状态只能是0或1")
    private Integer status;
}
