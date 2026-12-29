package com.bycd.doctor.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/9 10:35
 * @Description: 医生档案实体（bycd_doctor.doctor）。
 *
 * <p>audit_status：0待审核 1审核通过 2审核驳回；
 * status：1正常 0停诊或停用。患者端查询必须同时满足 audit_status=1、status=1。</p>
 */
@Data
@TableName("doctor")
public class Doctor {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long accountId;
    private Long hospitalId;
    private Long deptId;
    private String doctorCode;
    private String doctorName;
    private String titleCode;
    private Integer gender;
    private String avatarUrl;
    private String specialty;
    private String intro;
    /** 执业证编号 */
    private String licenseNo;
    /** 执业证扫描件地址 */
    private String licenseUrl;
    /** 其他资质材料，JSON 数组字符串 */
    private String certImages;
    private Integer regFeeCent;
    private Integer maxDailyLimit;
    private Integer auditStatus;
    private String auditRemark;
    private Integer status;
    private Integer sortNo;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
