package com.bycd.review.client;

import com.bycd.result.ResultData;
import com.bycd.review.client.dto.ReviewPatientDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12 10:22
 * @Description: 用户服务 Feign 客户端：查询当前登录居民。
 */
@FeignClient(
        name = "bycd-provider-user",
        contextId = "reviewUserClient",
        path = "/user",
        fallback = ReviewUserClientFallback.class
)
public interface ReviewUserClient {

    /**
     * 用户服务已有接口：GET /user/patient
     */
    @GetMapping("/patient")
    ResultData<ReviewPatientDTO> currentPatient();
}
