package com.bycd.hospital.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * @author 贝利亚大王
 * @desc 报告详情（报告头 + 明细项 + 关联就诊信息）。
 *
 * <p>医院/科室从本库直接查，医生名走 Feign 补全（失败降级为空，不影响详情可读）。</p>
 *
 * @date 2026/11/15 23:00
 */
@Data
public class ReportDetailVO {

    private Long id;

    private String reportNo;

    private Integer reportType;
    private String reportTypeDesc;

    private String title;

    private LocalDate reportDate;

    private LocalDateTime publishAt;

    /* ============ 医院 / 科室 / 医生 ============ */
    private Long hospitalId;
    private String hospitalName;

    private Long deptId;
    private String deptName;

    private Long doctorId;
    private String doctorName;
    private String doctorTitle;

    /* ============ 就诊人 ============ */
    private Long patientId;
    private Long visitPersonId;
    private String visitPersonName;
    private String visitPersonIdCardMask;
    private Integer visitPersonGender;
    private String visitPersonGenderDesc;

    /* ============ 关联预约 ============ */
    private Long appointmentId;
    private String appointmentNo;
    private LocalDate appointmentDate;

    /* ============ 报告内容 ============ */
    private String conclusion;

    /** 报告文件地址，可能为空（只有结论没有文件） */
    private String fileUrl;

    /** 异常项数量 */
    private Long abnormalCount;

    private Integer status;
    private String statusDesc;

    /** 明细项，按 sort_no 正序 */
    private List<ReportItemVO> items;
}
