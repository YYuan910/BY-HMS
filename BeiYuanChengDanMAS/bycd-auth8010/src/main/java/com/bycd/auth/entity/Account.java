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
@TableName("account")
public class Account {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String phone;

    private String passwordHash;

    /** 1居民 2医生 3医院管理员 4平台管理员 */
    private Integer userType;

    private String nickname;

    private String avatarUrl;

    /** 1正常 0禁用 */
    private Integer status;

    private LocalDateTime pwdUpdateAt;

    private LocalDateTime lastLoginAt;

    private String lastLoginIp;

    private Integer loginFailCnt;

    private LocalDateTime lockUntil;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}