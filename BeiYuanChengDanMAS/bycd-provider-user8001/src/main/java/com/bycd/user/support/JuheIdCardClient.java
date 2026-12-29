package com.bycd.user.support;

import com.bycd.exception.BusinessException;
import com.bycd.result.ReturnCodeEnum;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import static cn.dev33.satoken.SaManager.log;

/**
 * @author Yuan
 * @desc   调用聚合接口
 * @date 2026/11/11 15:32
 */
@Component
public class JuheIdCardClient {
    private final RestClient restClient;
    private final String url;
    private final String key;

    public JuheIdCardClient(RestClient.Builder builder,
                            @Value("${bycd.realname.juhe.url}") String url,
                            @Value("${bycd.realname.juhe.key}") String key,
                            @Value("${bycd.realname.juhe.timeout:3000}") int timeout) {
        this.restClient = builder.build();
        this.url = url;
        this.key = key;
    }

    public boolean verify(String realName, String idCard) {
        JuheIdCardResponse resp;
        try {
            resp = restClient.get()
                    .uri(url + "?key={key}&realname={realname}&idcard={idcard}",
                            key, realName, idCard)
                    .retrieve()
                    .body(JuheIdCardResponse.class);
        } catch (Exception e) {
            log.error("调用聚合实名接口失败", e);
            throw new BusinessException(ReturnCodeEnum.RC503, "实名认证服务暂不可用");
        }

        if (resp == null || resp.getErrorCode() == null || resp.getErrorCode() != 0) {
            throw new BusinessException(ReturnCodeEnum.UNSUPPORTED_GRANT_TYPE,
                    resp == null ? "实名认证服务无响应" : resp.getReason());
        }
        return resp.getResult() != null && "1".equals(resp.getResult().getRes());
    }
}
