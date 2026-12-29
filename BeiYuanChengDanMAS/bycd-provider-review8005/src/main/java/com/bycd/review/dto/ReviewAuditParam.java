package com.bycd.review.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12 10:54
 * @Description: 评价审核参数。
 */
@Data
public class ReviewAuditParam {

    @NotNull(message = "审核结果不能为空")
    @Min(value = 1, message = "审核结果只能是1/2/3")
    @Max(value = 3, message = "审核结果只能是1/2/3")
    private Integer status;

    @Size(max = 255, message = "审核意见不能超过255字")
    private String remark;
}