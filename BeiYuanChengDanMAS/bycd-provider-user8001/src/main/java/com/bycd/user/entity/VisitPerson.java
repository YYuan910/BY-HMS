package com.bycd.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * @author Yuan
 * @desc   就诊人实体类
 * @date 2026/11/11 15:23
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("visit_person")
public class VisitPerson {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long patientId;
    private String personName;
    private String idCardCipher;
    private String idCardMask;
    private String idCardHash;
    private Integer gender;
    private LocalDate birthDate;
    private String phone;
    private String relation;
    private Integer isDefault;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}