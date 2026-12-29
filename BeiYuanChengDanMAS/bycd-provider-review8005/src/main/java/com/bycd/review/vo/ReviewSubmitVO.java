package com.bycd.review.vo;

import lombok.Data;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12 10:59
 * @Description: 提交评价结果。
 */
@Data
public class ReviewSubmitVO {
    private ReviewVO review;
    private Boolean auditRequired;
    private String tips;
}