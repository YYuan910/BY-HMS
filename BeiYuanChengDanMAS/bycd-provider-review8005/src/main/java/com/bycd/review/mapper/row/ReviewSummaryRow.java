package com.bycd.review.mapper.row;

import lombok.Data;

import java.math.BigDecimal;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12 10:47
 * @Description: 医生/医院评分汇总统计行。
 */
@Data
public class ReviewSummaryRow {
    private Long total;
    private BigDecimal avgScore;
    private Long score1Count;
    private Long score2Count;
    private Long score3Count;
    private Long score4Count;
    private Long score5Count;
}
