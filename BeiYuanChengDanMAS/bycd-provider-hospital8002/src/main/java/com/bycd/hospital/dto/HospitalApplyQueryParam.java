package com.bycd.hospital.dto;

import lombok.Data;

/**
 * 平台端入驻申请分页条件。
 *
 * @author 贝利亚大王
 * @date 2026/11/18
 */
@Data
public class HospitalApplyQueryParam {

    /** 审核状态：0待审核 1通过 2驳回 */
    private Integer auditStatus;

    /** 医院名称 / 许可证号 */
    private String keyword;

    private Integer pageNum = 1;

    private Integer pageSize = 20;
}
