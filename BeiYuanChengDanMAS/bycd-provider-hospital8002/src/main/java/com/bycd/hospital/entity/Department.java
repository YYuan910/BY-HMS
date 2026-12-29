package com.bycd.hospital.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/9 11:40
 * @Description: 医院科室表（bycd_hospital.department）
 */
@Data
@TableName("department")
public class Department {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long hospitalId;
    private Long parentId;
    private String deptCode;
    private String deptName;
    private Long stdDeptId;
    private String intro;
    private String location;
    private String phone;
    private Integer sortNo;
    private Integer auditStatus;
    private String auditRemark;
    private Integer submitCount;
    private LocalDateTime lastSubmitAt;
    private Integer rejectCount;
    private Integer version;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
