package com.bycd.review.client;

import com.bycd.result.ResultData;
import com.bycd.review.client.dto.ReviewAppointmentDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12 9:58
 * @Description: 预约服务 Feign 客户端：读取预约单评价上下文。
 */
@FeignClient(
        name = "bycd-provider-appointment",
        contextId = "reviewAppointmentClient",
        path = "/appointment",
        fallback = ReviewAppointmentClientFallback.class
)
public interface ReviewAppointmentClient {

    @GetMapping("/{appointmentId}")
    ResultData<ReviewAppointmentDTO> getById(@PathVariable("appointmentId") Long appointmentId);
}
