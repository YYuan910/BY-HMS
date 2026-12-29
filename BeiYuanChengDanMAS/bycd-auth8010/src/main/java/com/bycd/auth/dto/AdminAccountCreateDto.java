package com.bycd.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * @author Yuan
 * @desc 医院端创建医生登录账号
 * @date 2026/11/17 15:30
 */
@Data
public class AdminAccountCreateDto {

    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    @NotBlank(message = "初始密码不能为空")
    @Size(min = 8, max = 20, message = "密码长度 8-20 位")
    private String password;

    /** 昵称，不填默认"医生+手机号后四位" */
    private String nickname;
}
