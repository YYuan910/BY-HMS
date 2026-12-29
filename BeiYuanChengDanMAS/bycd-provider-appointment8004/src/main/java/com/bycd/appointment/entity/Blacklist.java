package com.bycd.appointment.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * @author Yuan
 * @desc    黑名单实体
 * @date 2026/11/12 9:17
 */

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("blacklist")
public class Blacklist {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long patientId;

    private Integer violationCount;

    private String reason;

    private LocalDateTime startAt;

    private LocalDateTime endAt;

    private Integer status;

    private Long operatorId;

    private LocalDateTime releaseAt;

    private String releaseReason;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
