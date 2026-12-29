package com.bycd.util;

import com.bycd.exception.BusinessException;
import com.bycd.result.ResultData;
import com.bycd.result.ReturnCodeEnum;

public final class ResultDataUtils {

    private ResultDataUtils() {
    }

    public static <T> T getData(ResultData<T> resultData) {
        if (resultData == null) {
            throw new BusinessException(ReturnCodeEnum.RC503);
        }
        if (!resultData.isSuccess()) {
            throw new BusinessException(resultData.getCode(), resultData.getMessage());
        }
        return resultData.getData();
    }
}