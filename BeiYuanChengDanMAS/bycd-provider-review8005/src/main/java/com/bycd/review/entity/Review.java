package com.bycd.review.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12 10:44
 * @Description: 评价实体，对应 bycd_review.review 表。
 */
@Data
@TableName("review")
public class Review {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long appointmentId;
    private String appointmentNo;

    private Long hospitalId;
    private String hospitalName;

    private Long deptId;
    private String deptName;

    private Long doctorId;
    private String doctorName;

    private Long patientId;
    private String patientName;

    private Long visitPersonId;
    private LocalDate visitDate;
    private String timeSlot;

    private Integer score;
    private Integer doctorScore;
    private Integer serviceScore;
    private String content;

    private String images;

    private Integer anonymous;
    private Integer status;

    private Long auditBy;
    private LocalDateTime auditAt;
    private String auditRemark;

    private String replyContent;
    private Long replyBy;
    private LocalDateTime replyAt;

    private Integer likeCount;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
