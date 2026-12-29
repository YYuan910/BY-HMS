package com.bycd.review.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12 10:59
 * @Description: 评价页上下文：资格、截止时间、预约、标签、已有评价。
 */
@Data
public class ReviewContextVO {

    private boolean eligible;
    private String reasonCode;
    private String reasonMessage;
    private int allowDays;
    private LocalDateTime deadline;

    private ReviewAppointmentVO appointment;
    private ReviewVO existingReview;
    private List<ReviewTagVO> tags = new ArrayList<>();
}
