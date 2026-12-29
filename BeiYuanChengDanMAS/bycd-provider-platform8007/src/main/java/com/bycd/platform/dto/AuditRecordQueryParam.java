package com.bycd.platform.dto;

import lombok.Data;

/**
 * 审核记录分页查询条件。
 *
 * @author 贝利亚大王
 * @date 2026/11/18
 */
@Data
public class AuditRecordQueryParam {

    /** 业务类型：1医院入驻 2科室 */
    private Integer bizType;

    /** 审核结果：1通过 2驳回 */
    private Integer auditStatus;

    private Long bizId;

    private Integer pageNum = 1;

    private Integer pageSize = 20;
}
