package com.bycd.user.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * @author Yuan
 * @desc 用户身份vo
 * @date 2026/11/11 15:35
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PatientVO {
    private Long id;
    private String realName;
    private String idCardMask;
    private Integer gender;
    private LocalDate birthDate;
    private Integer verifyStatus;
}
