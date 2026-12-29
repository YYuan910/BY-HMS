package com.bycd.hospital.dto;

import lombok.Data;

/**
 * @author Yuan
 * @desc 停诊审批请求
 * @date 2026/11/17 16:22
 */
@Data
public class StopApplyAuditDto {

    /** 审批意见，驳回时必填 */
    private String remark;
}
