package com.bycd.doctor.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/11 14:12
 * @Description: 新增医生档案参数。
 *
 * <p>审核状态和启用状态不接受前端传值：新增后默认“待审核 + 正常”，
 * 审核由 {@code PUT /doctor/{doctorId}/audit} 单独完成。</p>
 */
@Data
public class DoctorCreateParam {

    @Min(value = 1, message = "医院ID不能小于1")
    /** 医院ID：医院管理员由网关头强制覆盖，平台管理员必填 */
    private Long hospitalId;

    @NotNull(message = "科室ID不能为空")
    @Min(value = 1, message = "科室ID不能小于1")
    private Long deptId;

    @NotBlank(message = "医生工号不能为空")
    @Size(max = 32, message = "医生工号不能超过32个字符")
    private String doctorCode;

    @NotBlank(message = "医生姓名不能为空")
    @Size(max = 50, message = "医生姓名不能超过50个字符")
    private String doctorName;

    @NotBlank(message = "职称不能为空")
    @Pattern(regexp = "[1-4]", message = "职称只能是1（主任医师）、2（副主任医师）、3（主治医师）、4（住院医师）")
    private String titleCode;

    @NotNull(message = "性别不能为空")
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

    @NotNull(message = "挂号费不能为空")
    @Min(value = 0, message = "挂号费不能为负数")
    private Integer regFeeCent;

    @Min(value = 0, message = "每日最大接诊量不能为负数")
    /** 每日最大接诊量，不填默认 0（不限制） */
    private Integer maxDailyLimit;

    /**
     * 关联登录账号ID，可为空；为空表示该医生暂未开通登录账号
     */
    @Min(value = 1, message = "账号ID不能小于1")
    private Long accountId;

    @Min(value = 0, message = "排序号不能为负数")
    private Integer sortNo;
}
