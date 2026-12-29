package com.bycd.auth.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * @author Yuan
 * @desc 短信配置属性
 * @date 2026/11/9 11:18
 */

@Data
@Component
@ConfigurationProperties(prefix = "bycd.sms")
public class SmsProperties {

    /** 是否使用 Mock */
    private boolean mock = true;

    /** 赠送签名名称 */
    private String signName;

    /** 赠送模板 Code */
    private String templateCode;

    /** 验证码有效期（秒） */
    private long validTime = 300;

    /** 发送间隔（秒） */
    private long interval = 60;

    /** 阿里云 AccessKey */
    private String accessKeyId;

    /** 阿里云 AccessKeySecret */
    private String accessKeySecret;
}