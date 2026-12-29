package com.bycd.auth.vo;

import com.bycd.auth.vo.AccountVO;
import lombok.Data;

/**
 * @author Yuan
 * @desc
 * @date 2026/11/9 9:40
 */


@Data
public class LoginVO {

    private String tokenName;

    private String tokenValue;

    private Long expiresIn;

    private AccountVO account;
}