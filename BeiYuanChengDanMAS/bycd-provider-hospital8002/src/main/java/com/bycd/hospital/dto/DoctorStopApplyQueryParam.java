package com.bycd.hospital.dto;

import lombok.Data;

/**
 * 医生停诊申请查询条件。
 *
 * @author 贝利亚大王
 * @date 2026/11/19
 */
@Data
public class DoctorStopApplyQueryParam {

    /** 0待审批 1已通过 2已驳回 3已撤销，不传表示全部 */
    private Integer applyStatus;

    private Integer pageNum = 1;

    private Integer pageSize = 20;
}
