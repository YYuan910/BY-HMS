package com.bycd.review.mapper.row;

import lombok.Data;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12 10:48
 * @Description: 评价标签统计行。
 */
@Data
public class ReviewTagStatRow {
    private Long tagId;
    private String tagName;
    private Integer tagType;
    private Long tagCount;
}
