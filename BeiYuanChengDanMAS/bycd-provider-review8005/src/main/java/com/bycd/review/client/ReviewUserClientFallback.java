package com.bycd.review.client;

import com.bycd.result.ResultData;
import com.bycd.result.ReturnCodeEnum;
import com.bycd.review.client.dto.ReviewPatientDTO;
import org.springframework.stereotype.Component;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12 10:22
 * @Description: 用户服务 Feign 降级兜底。
 */
@Component
public class ReviewUserClientFallback implements ReviewUserClient {

    @Override
    public ResultData<ReviewPatientDTO> currentPatient() {
        return ResultData.fail(ReturnCodeEnum.RC503, "用户服务暂不可用");
    }
}
