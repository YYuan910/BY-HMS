package com.bycd.apis;

import com.bycd.dto.DoctorDTO;
import com.bycd.dto.DoctorQueryParam;
import com.bycd.result.PageResult;
import com.bycd.result.ResultData;
import com.bycd.result.ReturnCodeEnum;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@ConditionalOnClass(FeignClient.class)
public class DoctorFeignApiFallback implements DoctorFeignApi {

    @Override
    public ResultData<PageResult<DoctorDTO>> search(DoctorQueryParam param) {
        return ResultData.fail(ReturnCodeEnum.RC503, "医生服务暂不可用");
    }

    @Override
    public ResultData<DoctorDTO> getById(Long doctorId) {
        return ResultData.fail(ReturnCodeEnum.RC503, "医生服务暂不可用");
    }

    @Override
    public ResultData<List<DoctorDTO>> listByIds(List<Long> ids) {
        return ResultData.fail(ReturnCodeEnum.RC503, "医生服务暂不可用");
    }
}