package com.bycd.review.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12 10:51
 * @Description: 提交评价参数。
 */
@Data
public class ReviewCreateParam {

    @NotNull(message = "预约ID不能为空")
    @Positive(message = "预约ID不合法")
    private Long appointmentId;

    @NotNull(message = "综合评分不能为空")
    @Min(value = 1, message = "综合评分最低1星")
    @Max(value = 5, message = "综合评分最高5星")
    private Integer score;

    @Min(value = 1, message = "医生评分最低1星")
    @Max(value = 5, message = "医生评分最高5星")
    private Integer doctorScore;

    @Min(value = 1, message = "服务评分最低1星")
    @Max(value = 5, message = "服务评分最高5星")
    private Integer serviceScore;

    @Size(max = 1000, message = "评价内容不能超过1000字")
    private String content;

    @Size(max = 9, message = "最多上传9张图片")
    private List<@NotBlank(message = "图片地址不能为空")
    @Size(max = 500, message = "图片地址过长") String> images;

    private Boolean anonymous;

    @Size(max = 5, message = "最多选择5个标签")
    private List<@Positive(message = "标签ID不合法") Long> tagIds;
}
