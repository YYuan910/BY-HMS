package com.bycd.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

@Data
public class AccountBriefDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;
    private String phone;
    private String nickname;
    private Integer userType;
    private Integer status;
}
