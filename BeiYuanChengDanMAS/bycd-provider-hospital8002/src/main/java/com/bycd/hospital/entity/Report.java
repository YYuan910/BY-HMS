package com.bycd.hospital.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * @author 贝利亚大王
 * @desc 检验检查报告（bycd_hospital.report）。
 *
 * <p>报告由医院出具，居民端只能看 {@code status=1（已发布）} 的，
 * {@code 0 待发布} 和 {@code 2 已作废} 对外不可见。</p>
 *
 * @date 2026/11/15 22:50
 */
@Data
@TableName("report")
public class Report {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 报告编号，医院内唯一 */
    private String reportNo;

    private Long hospitalId;

    /** 出具科室ID */
    private Long deptId;

    /** 开单医生ID，可为空 */
    private Long doctorId;

    /** 居民ID */
    private Long patientId;

    /** 就诊人ID */
    private Long visitPersonId;

    /** 关联预约单ID，可为空 */
    private Long appointmentId;

    /** 类型：1检验 2检查 */
    private Integer reportType;

    /** 报告名称 */
    private String title;

    /** 报告日期 */
    private LocalDate reportDate;

    /** 报告结论或提示 */
    private String conclusion;

    /** 报告文件地址（PDF 或图片） */
    private String fileUrl;

    /** 状态：0待发布 1已发布 2已作废 */
    private Integer status;

    /** 发布时间 */
    private LocalDateTime publishAt;

    /** 录入人ID */
    private Long createdBy;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
