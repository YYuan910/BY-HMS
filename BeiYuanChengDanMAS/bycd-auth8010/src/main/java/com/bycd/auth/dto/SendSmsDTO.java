package com.bycd.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * @author Yuan
 * @desc
 * @date 2026/11/9 9:36
 */


@Data
public class SendSmsDTO {

    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    /** REGISTER / LOGIN / RESET */
    @NotBlank(message = "场景不能为空")
    private String scene;
}