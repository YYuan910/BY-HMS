package com.bycd.hospital.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 科室管理视图（医院端 + 平台审核端）。
 *
 * @author 贝利亚大王
 * @date 2026/11/18
 */
@Data
public class DepartmentManageVO {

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

    /** 0待审核 1通过 2驳回 3草稿 */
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

    /** 是否可编辑：草稿/驳回可编辑；审核中不可编辑 */
    private Boolean canEdit;

    /** 是否可提交：草稿/驳回可提交 */
    private Boolean canSubmit;
}
