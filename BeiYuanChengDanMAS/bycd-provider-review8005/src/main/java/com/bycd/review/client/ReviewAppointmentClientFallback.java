package com.bycd.review.client;

import com.bycd.result.ResultData;
import com.bycd.result.ReturnCodeEnum;
import com.bycd.review.client.dto.ReviewAppointmentDTO;
import org.springframework.stereotype.Component;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12 10:00
 * @Description: 预约服务 Feign 降级兜底。
 */
@Component
public class ReviewAppointmentClientFallback implements ReviewAppointmentClient {

    @Override
    public ResultData<ReviewAppointmentDTO> getById(Long appointmentId) {
        return ResultData.fail(ReturnCodeEnum.RC503, "预约服务暂不可用");
    }
}
