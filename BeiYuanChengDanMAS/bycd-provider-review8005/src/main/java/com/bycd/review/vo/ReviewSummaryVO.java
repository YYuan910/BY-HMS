package com.bycd.review.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12 11:00
 * @Description: 医生/医院评分汇总。
 */
@Data
public class ReviewSummaryVO {

    private Long doctorId;
    private Long hospitalId;
    private Long total;
    private BigDecimal averageScore;
    private BigDecimal goodRate;
    private Map<Integer, Long> distribution = new LinkedHashMap<>();
    private List<ReviewTagStatVO> topTags = new ArrayList<>();
}
