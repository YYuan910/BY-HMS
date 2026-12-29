package com.bycd.apis;

import com.bycd.dto.HospitalDTO;
import com.bycd.result.ResultData;
import com.bycd.result.ReturnCodeEnum;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.stereotype.Component;

/**
 * 医院服务降级兜底。
 */
@Component
@ConditionalOnClass(FeignClient.class)
public class HospitalFeignApiFallback implements HospitalFeignApi {

    @Override
    public ResultData<HospitalDTO> getById(Long hospitalId) {
        return ResultData.fail(ReturnCodeEnum.RC503, "医院服务暂不可用");
    }
}
