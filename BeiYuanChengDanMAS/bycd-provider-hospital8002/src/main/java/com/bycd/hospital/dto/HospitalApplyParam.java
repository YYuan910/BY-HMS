package com.bycd.hospital.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 医院入驻资料（首次提交 / 驳回后重提共用）。
 *
 * <p>机构编码由平台生成，审核状态由服务端维护，前端都传不了。</p>
 *
 * @author 贝利亚大王
 * @date 2026/11/18
 */
@Data
public class HospitalApplyParam {

    @NotBlank(message = "医院全称不能为空")
    @Size(min = 2, max = 100, message = "医院全称长度需在 2-100 字之间")
    private String name;

    @Size(max = 50, message = "医院简称不能超过 50 字")
    private String shortName;

    @NotBlank(message = "医院等级不能为空")
    @Pattern(regexp = "^[1-9]$", message = "医院等级不合法")
    private String levelCode;

    @NotBlank(message = "医院类别不能为空")
    @Pattern(regexp = "^[1-5]$", message = "医院类别不合法")
    private String categoryCode;

    @NotBlank(message = "行政区划不能为空")
    @Pattern(regexp = "^\\d{6}$", message = "行政区划编码应为 6 位数字")
    private String areaCode;

    @Size(max = 200, message = "详细地址不能超过 200 字")
    private String address;

    @DecimalMin(value = "-180", message = "经度不合法")
    @DecimalMax(value = "180", message = "经度不合法")
    private BigDecimal longitude;

    @DecimalMin(value = "-90", message = "纬度不合法")
    @DecimalMax(value = "90", message = "纬度不合法")
    private BigDecimal latitude;

    @NotBlank(message = "联系人不能为空")
    @Size(min = 2, max = 50, message = "联系人长度需在 2-50 字之间")
    private String contactName;

    @NotBlank(message = "联系电话不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "联系电话格式不正确")
    private String contactPhone;

    @NotBlank(message = "执业许可证编号不能为空")
    @Size(min = 6, max = 64, message = "执业许可证编号长度需在 6-64 位之间")
    private String licenseNo;

    @NotBlank(message = "执业许可证扫描件不能为空")
    @Size(max = 255, message = "扫描件地址过长")
    @Pattern(regexp = "^https?://.+", message = "扫描件地址不合法")
    private String licenseUrl;

    @Size(max = 2000, message = "医院简介不能超过 2000 字")
    private String intro;
}
