package com.bycd.review.support;

import com.bycd.exception.BusinessException;
import com.bycd.result.ReturnCodeEnum;
import com.bycd.review.client.ReviewUserClient;
import com.bycd.review.client.dto.ReviewPatientDTO;
import com.bycd.util.ResultDataUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12
 * @Description: 当前登录账号对应的居民信息提供者，未实名时抛出 1012。
 */
@Component
@RequiredArgsConstructor
public class CurrentPatientProvider {

    private final ReviewUserClient reviewUserClient;

    public ReviewPatientDTO require() {
        ReviewPatientDTO patient = ResultDataUtils.getData(reviewUserClient.currentPatient());
        if (patient == null || patient.getId() == null) {
            throw new BusinessException(ReturnCodeEnum.REALNAME_REQUIRED);
        }
        return patient;
    }
}
