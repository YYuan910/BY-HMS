package com.bycd.review.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12 10:56
 * @Description: 评价标签新增/修改参数。
 */
@Data
public class ReviewTagSaveParam {

    @Size(max = 20, message = "标签名称不能超过20字")
    private String tagName;

    @Min(value = 1, message = "标签类型只能是1/2")
    @Max(value = 2, message = "标签类型只能是1/2")
    private Integer tagType;

    private Integer sortNo;

    @Min(value = 0, message = "状态只能是0/1")
    @Max(value = 1, message = "状态只能是0/1")
    private Integer status;
}
