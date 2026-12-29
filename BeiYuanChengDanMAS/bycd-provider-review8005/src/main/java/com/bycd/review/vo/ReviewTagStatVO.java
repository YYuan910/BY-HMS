package com.bycd.review.vo;

import lombok.Data;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12 11:00
 * @Description: 标签统计结果。
 */
@Data
public class ReviewTagStatVO {
    private Long tagId;
    private String tagName;
    private Integer tagType;
    private Long count;
}
