package com.bycd.review.client;

import com.bycd.dto.DoctorDTO;
import com.bycd.result.ResultData;
import com.bycd.result.ReturnCodeEnum;
import org.springframework.stereotype.Component;

@Component
public class ReviewDoctorClientFallback implements ReviewDoctorClient {

    @Override
    public ResultData<DoctorDTO> getByAccount(Long accountId) {
        return ResultData.fail(ReturnCodeEnum.RC503, "医生服务暂不可用");
    }
}
