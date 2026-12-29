package com.bycd.hospital.dto;

import lombok.Data;

import java.util.List;

/**
 * 批量复核排班请求
 */
@Data
public class ScheduleBatchParam {

    private List<Long> ids;

    /** 批量驳回时必填 */
    private String remark;
}
