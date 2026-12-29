package com.bycd.hospital.vo;

import lombok.Data;

import java.time.LocalDate;

/**
 * @author 贝利亚大王
 * @desc 报告列表行。
 *
 * @date 2026/11/15 22:58
 */
@Data
public class ReportListItemVO {

    private Long id;

    /** 报告编号 */
    private String reportNo;

    /** 类型：1检验 2检查 */
    private Integer reportType;
    private String reportTypeDesc;

    /** 报告名称 */
    private String title;

    private LocalDate reportDate;

    private Long hospitalId;
    private String hospitalName;

    private Long deptId;
    private String deptName;

    private Long doctorId;
    private String doctorName;

    private Long visitPersonId;
    private String visitPersonName;

    /** 报告结论摘要 */
    private String conclusion;

    /** 本报告的异常项数量，0 表示全部正常 */
    private Long abnormalCount;

    /** 是否已上传报告单文件 */
    private Boolean hasFile;

    private Integer status;
    private String statusDesc;
}
