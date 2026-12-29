package com.bycd.doctor.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/11 14:12
 * @Description: 医生管理端分页查询条件（可查待审核、驳回、停用数据）。
 */
@Data
public class DoctorManageQueryParam {

    /**
     * 关键字：医生姓名、工号、擅长疾病
     */
    private String keyword;
    private Long hospitalId;
    private Long deptId;
    @Pattern(regexp = "[1-4]", message = "职称只能是1（主任医师）、2（副主任医师）、3（主治医师）、4（住院医师）")
    private String titleCode;

    /**
     * 审核状态：0待审核 1审核通过 2审核驳回
     */
    @Min(value = 0, message = "审核状态不能小于0")
    @Max(value = 2, message = "审核状态不能大于2")
    private Integer auditStatus;

    /**
     * 状态：1正常 0停诊或停用
     */
    @Min(value = 0, message = "状态只能是0或1")
    @Max(value = 1, message = "状态只能是0或1")
    private Integer status;

    @Min(value = 1, message = "页码不能小于1")
    private Long pageNum = 1L;

    @Min(value = 1, message = "每页条数不能小于1")
    @Max(value = 100, message = "每页条数不能超过100")
    private Long pageSize = 10L;
}
