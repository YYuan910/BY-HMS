package com.bycd.user.support;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * @author Yuan
 * @desc   接收聚合响应
 * @date 2026/11/11 15:30
 */
@Data
public class JuheIdCardResponse {
    @JsonProperty("error_code")
    private Integer errorCode;
    private String reason;
    private Result result;

    @Data
    public static class Result {
        private String realname;
        private String idcard;
        private String res;
    }
}
