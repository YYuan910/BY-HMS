package com.bycd.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/17 16:02
 * @Description: 修改头像参数，avatarUrl 由文件服务上传后返回
 */
@Data
public class AvatarParam {

    @NotBlank(message = "头像地址不能为空")
    @Size(max = 255, message = "头像地址不能超过255个字符")
    @Pattern(regexp = "^https?://.+", message = "头像地址必须是 http 或 https 链接")
    private String avatarUrl;
}
