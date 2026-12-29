package com.bycd.apis;

import com.bycd.dto.HospitalDTO;
import com.bycd.result.ResultData;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * 医院服务 Feign 契约。
 */
@FeignClient(
        name = "bycd-provider-hospital",
        contextId = "hospitalFeignApi",
        path = "/hospital",
        fallback = HospitalFeignApiFallback.class
)
public interface HospitalFeignApi {

    /**
     * 根据医院ID查询医院信息
     */
    @GetMapping("/{hospitalId}")
    ResultData<HospitalDTO> getById(@PathVariable("hospitalId") Long hospitalId);
}
