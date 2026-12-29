package com.bycd.apis;

import com.bycd.dto.AppointmentDTO;
import com.bycd.result.ResultData;
import com.bycd.result.ReturnCodeEnum;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.stereotype.Component;

/**
 * 预约服务降级兜底。
 */
@Component
@ConditionalOnClass(FeignClient.class)
public class AppointmentFeignApiFallback implements AppointmentFeignApi {

    @Override
    public ResultData<AppointmentDTO> getById(Long appointmentId) {
        return ResultData.fail(ReturnCodeEnum.RC503, "预约服务暂不可用");
    }

    @Override
    public ResultData<Long> countByDoctor(Long doctorId) {
        return ResultData.fail(ReturnCodeEnum.RC503, "预约服务暂不可用");
    }
}
