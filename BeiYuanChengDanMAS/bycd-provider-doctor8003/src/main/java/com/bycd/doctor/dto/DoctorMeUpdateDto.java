package com.bycd.doctor.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * @author Yuan
 * @desc 医生维护自己的资料（只能改这些字段）
 * @date 2026/11/18 14:35
 */
@Data
public class DoctorMeUpdateDto {

    @Size(max = 50, message = "姓名不能超过50个字符")
    private String doctorName;

    @Size(max = 20, message = "职称编码不能超过20个字符")
    private String titleCode;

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
}
