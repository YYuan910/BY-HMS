package com.bycd.auth.vo;

import lombok.Data;

/**
 * @author Yuan
 * @desc
 * @date 2026/11/9 9:38
 */


@Data
public class AccountVO {

    private Long id;

    private String phone;

    private String nickname;

    private String avatarUrl;

    private Integer userType;
}