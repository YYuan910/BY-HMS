package com.bycd.hospital.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/9 11:40
 * @Description: 医院信息表（bycd_hospital.hospital）
 */
@Data
@TableName("hospital")
public class Hospital {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String hospitalCode;
    private String name;
    private String shortName;
    private String levelCode;
    private String categoryCode;
    private String areaCode;
    private String address;
    private BigDecimal longitude;
    private BigDecimal latitude;
    private String contactName;
    private String contactPhone;
    private String licenseNo;
    private String licenseUrl;
    private String intro;
    private Integer auditStatus;
    private String auditRemark;
    private Integer submitCount;
    private LocalDateTime lastSubmitAt;
    private Integer rejectCount;
    private Integer version;
    private Integer status;
    private Integer sortNo;
    private Long createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
