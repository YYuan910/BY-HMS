package com.bycd.apis;

import com.bycd.dto.DoctorDTO;
import com.bycd.result.ResultData;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * @author Yuan
 * @desc 医生服务内部接口：按登录账号查医生档案
 * @date 2026/11/18 14:30
 */
@FeignClient(
        name = "bycd-provider-doctor",
        contextId = "doctorInternalFeignApi",
        path = "/internal/doctor"
)
public interface DoctorInternalFeignApi {

    /**
     * 根据登录账号ID查医生档案；不存在返回 null
     */
    @GetMapping("/by-account/{accountId}")
    ResultData<DoctorDTO> getByAccount(@PathVariable("accountId") Long accountId);
}
