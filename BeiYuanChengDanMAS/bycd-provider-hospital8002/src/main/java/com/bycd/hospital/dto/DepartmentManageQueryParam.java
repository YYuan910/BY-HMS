package com.bycd.hospital.dto;

import lombok.Data;

/**
 * 科室管理分页条件。
 *
 * @author 贝利亚大王
 * @date 2026/11/18
 */
@Data
public class DepartmentManageQueryParam {

    /** 审核状态：0待审核 1通过 2驳回 3草稿 */
    private Integer auditStatus;

    /** 启用状态：1启用 0停用 */
    private Integer status;

    /** 科室编码 / 名称 */
    private String keyword;

    private Integer pageNum = 1;

    private Integer pageSize = 20;
}
