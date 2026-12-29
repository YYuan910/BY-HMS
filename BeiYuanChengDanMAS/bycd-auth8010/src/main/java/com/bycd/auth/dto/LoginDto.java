package com.bycd.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * @author Yuan
 * @desc
 * @date 2026/11/9 9:34
 */
@Data
public class LoginDto {
    @NotBlank(message = "手机号不能为空")
    private String phone;

    @NotBlank(message = "密码不能为空")
    private String password;
}
