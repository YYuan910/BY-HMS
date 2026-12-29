package com.bycd.hospital.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 医院入驻申请视图（申请人端 + 平台端共用）。
 *
 * @author 贝利亚大王
 * @date 2026/11/18
 */
@Data
public class HospitalApplyVO {

    private Long id;

    private String hospitalCode;

    private String name;

    private String shortName;

    private String levelCode;

    private String levelName;

    private String categoryCode;

    private String categoryName;

    private String areaCode;

    private String address;

    private BigDecimal longitude;

    private BigDecimal latitude;

    private String contactName;

    private String contactPhone;

    private String licenseNo;

    private String licenseUrl;

    private String intro;

    /** 0待审核 1通过 2驳回 */
    private Integer auditStatus;

    private String auditStatusName;

    private String auditRemark;

    /** 1启用 0停用 */
    private Integer status;

    private Integer submitCount;

    private Integer rejectCount;

    private LocalDateTime lastSubmitAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    /** 前端按钮控制：驳回后可改可重提 */
    private Boolean canEdit;

    private Boolean canResubmit;

    /** 审核中时给前端的提示，例如"预计 48 小时内完成审核" */
    private String auditHint;
}
