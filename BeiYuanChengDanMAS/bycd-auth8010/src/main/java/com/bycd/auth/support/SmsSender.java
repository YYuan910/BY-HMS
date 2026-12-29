package com.bycd.auth.support;

/**
 * @author Yuan
 * @desc 短信发送器
 * @date 2026/11/9 9:43
 */

public interface SmsSender {

    /**
     * 发送验证码。
     *
     * @param phone 手机号
     * @param scene REGISTER / LOGIN / RESET，用于选择模板
     */
    void send(String phone, String scene);

    /**
     * 校验验证码，true 表示通过。
     */
    boolean verify(String phone, String scene, String code);
}