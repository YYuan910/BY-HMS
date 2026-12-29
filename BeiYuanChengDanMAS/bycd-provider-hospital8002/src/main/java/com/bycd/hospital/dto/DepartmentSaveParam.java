package com.bycd.hospital.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 科室新增 / 修改参数。
 *
 * @author 贝利亚大王
 * @date 2026/11/18
 */
@Data
public class DepartmentSaveParam {

    @NotBlank(message = "科室编码不能为空")
    @Pattern(regexp = "^[A-Za-z0-9_-]{2,32}$", message = "科室编码只能包含字母、数字、下划线、短横线，长度 2-32")
    private String deptCode;

    @NotBlank(message = "科室名称不能为空")
    @Size(min = 2, max = 64, message = "科室名称长度需在 2-64 字之间")
    private String deptName;

    /** 上级科室ID，0 表示一级科室 */
    private Long parentId;

    /** 对应平台标准科室ID，可空 */
    private Long stdDeptId;

    @Size(max = 500, message = "科室简介不能超过 500 字")
    private String intro;

    @Size(max = 100, message = "科室位置不能超过 100 字")
    private String location;

    @Size(max = 20, message = "科室电话不能超过 20 位")
    private String phone;

    @Min(value = 0, message = "排序号不能小于 0")
    private Integer sortNo;

    /** true=保存并提交审核；false/null=仅保存草稿（已通过科室修改时忽略该值，强制重新审核） */
    private Boolean submit;
}
