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
 * @desc   用户实名信息实体类
 * @date 2026/11/11 15:21
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("patient")
public class Patient {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long accountId;
    private String realName;
    private String idCardCipher;
    private String idCardMask;
    private Integer gender;        // 0未知 1男 2女
    private LocalDate birthDate;
    private Integer verifyStatus;  // 0未认证 1已认证 2失败
    private LocalDateTime verifyTime;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
