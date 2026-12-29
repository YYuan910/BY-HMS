package com.bycd.hospital.dto;

import lombok.Data;

/**
 * @author Yuan
 * @desc 排班复核请求
 * @date 2026/11/17 15:41
 */
@Data
public class ScheduleAuditDto {

    /** 复核意见，驳回时必填 */
    private String remark;
}
