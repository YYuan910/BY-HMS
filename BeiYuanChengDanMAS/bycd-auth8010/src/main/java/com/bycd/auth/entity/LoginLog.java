package com.bycd.auth.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * @author Yuan
 * @desc
 * @date 2026/11/9 9:28
 */


@Data
@TableName("login_log")
public class LoginLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long accountId;

    private String phone;

    private Integer userType;

    private String loginIp;

    private String userAgent;

    /** 1密码 2验证码 */
    private Integer loginType;

    /** 1成功 0失败 */
    private Integer result;

    private String failReason;

    private LocalDateTime createdAt;
}