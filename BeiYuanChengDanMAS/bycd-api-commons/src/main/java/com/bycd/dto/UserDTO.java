package com.bycd.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户信息（服务间共享）。
 *
 * <p>预约服务、评价服务、消息服务需要展示"谁下的单/谁评价的"，通过
 * {@code UserFeignApi#getById(Long)} 拿到该对象。</p>
 *
 * <p>注意：DTO 只放跨服务需要的字段，密码、盐值等敏感字段绝不放进 DTO。</p>
 */
@Data
@Schema(description = "用户信息")
public class UserDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "用户ID")
    private Long id;

    @Schema(description = "登录名")
    private String username;

    @Schema(description = "昵称")
    private String nickname;

    @Schema(description = "真实姓名")
    private String realName;

    @Schema(description = "手机号")
    private String phone;

    @Schema(description = "头像地址")
    private String avatar;

    @Schema(description = "性别：0-未知 1-男 2-女")
    private Integer gender;

    @Schema(description = "用户类型：1-患者 2-医生 3-管理员")
    private Integer userType;

    @Schema(description = "状态：1-正常 0-禁用")
    private Integer status;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
