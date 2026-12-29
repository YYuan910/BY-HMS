package com.bycd.user.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * @author Yuan
 * @desc    就诊人员VO
 * @date 2026/11/11 16:30
 */

@NoArgsConstructor
@AllArgsConstructor
@Data
public class VisitPersonVO {
    private Long id;
    private String personName;
    private String idCardMask;
    private Integer gender;
    private LocalDate birthDate;
    private String phone;
    private String relation;
    private Integer isDefault;
}
