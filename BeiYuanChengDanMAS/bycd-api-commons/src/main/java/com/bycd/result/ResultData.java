package com.bycd.result;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 统一响应结果。
 */
@Data
public class ResultData<T> implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 业务状态码，取值见 {@link ReturnCodeEnum}
     */
    private String code;

    /**
     * 提示信息，可直接展示给用户
     */
    private String message;

    /**
     * 业务数据
     */
    private T data;

    /**
     * 服务器时间戳（毫秒），便于前端排查问题
     */
    private long timestamp;

    public ResultData() {
        this.timestamp = System.currentTimeMillis();
    }

    public static <T> ResultData<T> ok() {
        return ok(null);
    }

    public static <T> ResultData<T> ok(T data) {
        ResultData<T> resultData = new ResultData<>();
        resultData.setCode(ReturnCodeEnum.RC200.getCode());
        resultData.setMessage(ReturnCodeEnum.RC200.getMessage());
        resultData.setData(data);
        return resultData;
    }

    /**
     * 兼容教程里的旧写法，等价于 {@link #ok(Object)}
     */
    public static <T> ResultData<T> success(T data) {
        return ok(data);
    }

    public static <T> ResultData<T> fail(ReturnCodeEnum returnCode) {
        return fail(returnCode.getCode(), returnCode.getMessage());
    }

    public static <T> ResultData<T> fail(ReturnCodeEnum returnCode, String message) {
        return fail(returnCode.getCode(), message);
    }

    public static <T> ResultData<T> fail(String code, String message) {
        ResultData<T> resultData = new ResultData<>();
        resultData.setCode(code);
        resultData.setMessage(message);
        return resultData;
    }

    /**
     * 未登录 / 令牌无效
     */
    public static <T> ResultData<T> noAuth() {
        return fail(ReturnCodeEnum.RC401);
    }

    /**
     * 是否有权限
     */
    public static <T> ResultData<T> forbidden() {
        return fail(ReturnCodeEnum.RC403);
    }

    public boolean isSuccess() {
        return ReturnCodeEnum.RC200.getCode().equals(this.code);
    }
}
