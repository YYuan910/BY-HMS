package com.bycd.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/17 17:20
 * @Description: 修改个人资料参数。目前只开放昵称，头像走单独的 /auth/avatar。
 */
@Data
public class NicknameParam {

    @NotBlank(message = "昵称不能为空")
    @Size(min = 1, max = 20, message = "昵称长度 1-20 个字符")
    private String nickname;
}
