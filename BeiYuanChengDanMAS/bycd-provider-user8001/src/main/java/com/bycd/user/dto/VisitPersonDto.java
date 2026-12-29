package com.bycd.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * @author Yuan
 * @desc
 * @date 2026/11/11 15:36
 */
@Data
public class VisitPersonDto {
    @NotBlank(message = "就诊人姓名不能为空")
    private String personName;

    @NotBlank(message = "身份证号不能为空")
    @Pattern(regexp = "^\\d{17}[\\dXx]$", message = "身份证号格式不正确")
    private String idCard;

    private String phone;

    @NotBlank(message = "与本人关系不能为空")
    private String relation;

    private Integer isDefault;
}
