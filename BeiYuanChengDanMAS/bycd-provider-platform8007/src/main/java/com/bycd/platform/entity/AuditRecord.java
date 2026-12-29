package com.bycd.platform.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 审核记录（bycd_platform.audit_record）。
 *
 * @author 贝利亚大王
 * @date 2026/11/18
 */
@Data
@TableName("audit_record")
public class AuditRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 业务类型：1医院入驻 2科室 3医生资质 4排班 5停诊申请 6评论 */
    private Integer bizType;

    private Long bizId;

    /** 审核结果：1通过 2驳回 */
    private Integer auditStatus;

    private String auditRemark;

    private Long auditorId;

    private String auditorName;

    private LocalDateTime createdAt;
}
