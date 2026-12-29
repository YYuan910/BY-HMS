package com.bycd.review.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.Data;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12 10:52
 * @Description: 公开评价分页查询参数。
 */
@Data
public class ReviewQueryParam {

    @Min(value = 1, message = "评分最低1星")
    @Max(value = 5, message = "评分最高5星")
    private Integer score;

    @Positive(message = "标签ID不合法")
    private Long tagId;

    /** latest / highest */
    private String sortBy = "latest";

    @Min(value = 1, message = "页码从1开始")
    private Long pageNum = 1L;

    @Min(value = 1, message = "每页条数至少1")
    @Max(value = 50, message = "每页最多50条")
    private Long pageSize = 10L;
}
