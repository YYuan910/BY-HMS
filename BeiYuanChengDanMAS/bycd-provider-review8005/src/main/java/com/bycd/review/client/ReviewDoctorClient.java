package com.bycd.review.client;

import com.bycd.dto.DoctorDTO;
import com.bycd.result.ResultData;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * 医生服务内部接口：按账号查医生档案
 */
@FeignClient(
        name = "bycd-provider-doctor",
        contextId = "reviewDoctorClient",
        path = "/internal/doctor",
        fallback = ReviewDoctorClientFallback.class
)
public interface ReviewDoctorClient {

    @GetMapping("/by-account/{accountId}")
    ResultData<DoctorDTO> getByAccount(@PathVariable("accountId") Long accountId);
}
