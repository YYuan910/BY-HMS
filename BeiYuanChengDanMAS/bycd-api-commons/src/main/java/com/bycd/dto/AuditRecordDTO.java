package com.bycd.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 审核记录（bycd_platform.audit_record）。
 *
 * <p>平台服务负责落库，业务服务只通过 Feign 写/读，避免跨库直连。</p>
 *
 * @author 贝利亚大王
 * @date 2026/11/18
 */
@Data
public class AuditRecordDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;

    /** 业务类型：1医院入驻 2科室 3医生资质 4排班 5停诊申请 6评论 */
    private Integer bizType;

    /** 业务ID */
    private Long bizId;

    /** 审核结果：1通过 2驳回 */
    private Integer auditStatus;

    private String auditRemark;

    private Long auditorId;

    /** 审核人名称快照 */
    private String auditorName;

    /** 审核时间，由平台服务落库时生成 */
    private LocalDateTime createdAt;
}
