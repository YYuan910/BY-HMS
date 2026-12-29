package com.bycd.review.client.dto;

import lombok.Data;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12
 * @Description: 当前登录居民信息，来自用户服务 GET /user/patient。
 */
@Data
public class ReviewPatientDTO {

    private Long id;
    private String realName;
    private Integer gender;
    private Integer verifyStatus;
}
