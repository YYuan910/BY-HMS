package com.bycd.exception;

import com.bycd.result.ReturnCodeEnum;
import lombok.Getter;

import java.io.Serial;

/**
 * 业务异常。
 */
@Getter
public class BusinessException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 业务状态码
     */
    private final String code;

    public BusinessException(String message) {
        super(message);
        this.code = ReturnCodeEnum.BUSINESS_ERROR.getCode();
    }

    public BusinessException(ReturnCodeEnum returnCode) {
        super(returnCode.getMessage());
        this.code = returnCode.getCode();
    }

    public BusinessException(ReturnCodeEnum returnCode, String message) {
        super(message);
        this.code = returnCode.getCode();
    }

    public BusinessException(String code, String message) {
        super(message);
        this.code = code;
    }
}
