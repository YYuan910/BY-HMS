package com.bycd.review.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12 10:53
 * @Description: 我的评价分页查询参数。
 */
@Data
public class MyReviewQueryParam {

    @Min(value = 0, message = "状态不合法")
    @Max(value = 3, message = "状态不合法")
    private Integer status;

    @Min(value = 1, message = "页码从1开始")
    private Long pageNum = 1L;

    @Min(value = 1, message = "每页条数至少1")
    @Max(value = 50, message = "每页最多50条")
    private Long pageSize = 10L;
}
