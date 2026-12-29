package com.bycd.platform.vo;

import lombok.Data;

@Data
public class BlacklistAddParam {

    private String phone;
    private Integer days;
    private String reason;
}
