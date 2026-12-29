package com.bycd.auth.support;

import com.aliyun.dypnsapi20170525.Client;
import com.aliyun.dypnsapi20170525.models.CheckSmsVerifyCodeRequest;
import com.aliyun.dypnsapi20170525.models.CheckSmsVerifyCodeResponse;
import com.aliyun.dypnsapi20170525.models.SendSmsVerifyCodeRequest;
import com.aliyun.dypnsapi20170525.models.SendSmsVerifyCodeResponse;
import com.bycd.auth.config.SmsProperties;
import com.bycd.exception.BusinessException;
import com.bycd.result.ReturnCodeEnum;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import com.aliyun.teaopenapi.models.Config;
import jakarta.annotation.PostConstruct;

/**
 * @author Yuan
 * @desc
 * @date 2026/11/10 1:31
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AliyunSmsSender implements SmsSender {

    private final SmsProperties props;
    private Client client;

    @PostConstruct
    void init() throws Exception {
        client = new Client(new Config()
                .setAccessKeyId(props.getAccessKeyId())
                .setAccessKeySecret(props.getAccessKeySecret())
                .setEndpoint("dypnsapi.aliyuncs.com"));
    }

    @Override
    public void send(String phone, String scene) {
        try {
            SendSmsVerifyCodeRequest request = new SendSmsVerifyCodeRequest()
                    .setPhoneNumber(phone)
                    .setSignName(props.getSignName())
                    .setTemplateCode(props.getTemplateCode())
                    // ##code## 交给阿里云生成，不要写死
                    .setTemplateParam("{\"code\":\"##code##\",\"min\":\"5\"}")
                    .setCodeLength(6L)
                    .setCodeType(1L)          // 纯数字
                    .setValidTime(props.getValidTime())
                    .setInterval(props.getInterval())
                    .setDuplicatePolicy(1L)   // 新码覆盖旧码
                    .setReturnVerifyCode(false);

            SendSmsVerifyCodeResponse response = client.sendSmsVerifyCode(request);

            if (response.getBody() == null
                    || !Boolean.TRUE.equals(response.getBody().getSuccess())
                    || !"OK".equals(response.getBody().getCode())) {
                log.error("短信发送失败：code={}, message={}",
                        response.getBody() == null ? "null" : response.getBody().getCode(),
                        response.getBody() == null ? "null" : response.getBody().getMessage());
                throw new BusinessException(ReturnCodeEnum.MESSAGE_SEND_FAILED);
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("调用阿里云短信认证接口异常", e);
            throw new BusinessException(ReturnCodeEnum.MESSAGE_SEND_FAILED);
        }
    }

    @Override
    public boolean verify(String phone, String scene, String code) {
        try {
            CheckSmsVerifyCodeRequest request = new CheckSmsVerifyCodeRequest()
                    .setPhoneNumber(phone)
                    .setVerifyCode(code);

            CheckSmsVerifyCodeResponse response = client.checkSmsVerifyCode(request);

            if (response.getBody() == null || response.getBody().getModel() == null) {
                return false;
            }
            // PASS 才算通过，UNKNOWN 就是验证码错误
            return "PASS".equalsIgnoreCase(response.getBody().getModel().getVerifyResult());

        } catch (Exception e) {
            // 调用失败不是"验证码错"，而是服务异常，走统一异常返回
            log.error("校验短信验证码异常", e);
            throw new BusinessException(ReturnCodeEnum.MESSAGE_SEND_FAILED, "验证码校验失败，请稍后重试");
        }
    }
}
