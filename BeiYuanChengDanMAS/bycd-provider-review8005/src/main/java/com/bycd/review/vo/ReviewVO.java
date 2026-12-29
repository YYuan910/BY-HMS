package com.bycd.review.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12 10:58
 * @Description: 评价展示对象。
 */
@Data
public class ReviewVO {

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
    private List<String> images = new ArrayList<>();

    private Boolean anonymous;
    private Integer status;
    private String statusName;

    private String auditRemark;
    private Long auditBy;
    private LocalDateTime auditAt;

    private String replyContent;
    private Long replyBy;
    private LocalDateTime replyAt;

    private Integer likeCount;

    private List<ReviewTagVO> tags = new ArrayList<>();
    private Boolean mine;
    private Boolean canReply;

    private LocalDateTime createdAt;
}
