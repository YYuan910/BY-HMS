package com.bycd.doctor.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/11 14:12
 * @Description: 修改医生档案参数。
 *
 * <p>所有字段都可为空：为空表示不修改。审核状态、启用状态不在这里改，
 * 分别使用 audit / status 接口，避免普通资料编辑绕过审核。</p>
 */
@Data
public class DoctorUpdateParam {

    @Min(value = 1, message = "医院ID不能小于1")
    private Long hospitalId;

    @Min(value = 1, message = "科室ID不能小于1")
    private Long deptId;

    @Size(min = 1, max = 32, message = "医生工号不能为空且不能超过32个字符")
    private String doctorCode;

    @Size(min = 1, max = 50, message = "医生姓名不能为空且不能超过50个字符")
    private String doctorName;

    @Pattern(regexp = "[1-4]", message = "职称只能是1（主任医师）、2（副主任医师）、3（主治医师）、4（住院医师）")
    private String titleCode;

    @Min(value = 0, message = "性别只能是0（未知）、1（男）、2（女）")
    @Max(value = 2, message = "性别只能是0（未知）、1（男）、2（女）")
    private Integer gender;

    @Size(max = 255, message = "头像地址不能超过255个字符")
    private String avatarUrl;

    @Size(max = 255, message = "擅长疾病不能超过255个字符")
    private String specialty;

    @Size(max = 5000, message = "个人简介不能超过5000个字符")
    private String intro;

    @Size(max = 64, message = "执业证编号不能超过64个字符")
    private String licenseNo;

    @Size(max = 255, message = "执业证扫描件地址不能超过255个字符")
    private String licenseUrl;

    @Size(max = 5000, message = "资质材料不能超过5000个字符")
    private String certImages;

    @Min(value = 0, message = "挂号费不能为负数")
    private Integer regFeeCent;

    @Min(value = 0, message = "每日最大接诊量不能为负数")
    private Integer maxDailyLimit;

    @Min(value = 1, message = "账号ID不能小于1")
    private Long accountId;

    @Min(value = 0, message = "排序号不能为负数")
    private Integer sortNo;
}
