package com.bycd.apis;

import com.bycd.dto.AppointmentDTO;
import com.bycd.result.ResultData;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 预约服务 Feign 契约。
 */
@FeignClient(
        name = "bycd-provider-appointment",
        contextId = "appointmentFeignApi",
        path = "/appointment",
        fallback = AppointmentFeignApiFallback.class
)
public interface AppointmentFeignApi {

    /**
     * 根据预约ID查询预约单
     */
    @GetMapping("/{appointmentId}")
    ResultData<AppointmentDTO> getById(@PathVariable("appointmentId") Long appointmentId);

    /**
     * 统计某个医生的预约量（医生端展示接诊量）
     */
    @GetMapping("/count")
    ResultData<Long> countByDoctor(@RequestParam("doctorId") Long doctorId);
}
