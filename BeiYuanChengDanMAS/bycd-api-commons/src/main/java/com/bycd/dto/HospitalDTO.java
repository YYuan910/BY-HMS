package com.bycd.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 医院信息（服务间共享）。
 */
@Data
@Schema(description = "医院信息")
public class HospitalDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "医院ID")
    private Long id;

    @Schema(description = "医院名称")
    private String name;

    @Schema(description = "医院等级：三甲/三乙/二甲……")
    private String level;

    @Schema(description = "医院地址")
    private String address;

    @Schema(description = "联系电话")
    private String phone;

    @Schema(description = "Logo 地址")
    private String logo;

    @Schema(description = "状态：1-正常 0-停用")
    private Integer status;
}
