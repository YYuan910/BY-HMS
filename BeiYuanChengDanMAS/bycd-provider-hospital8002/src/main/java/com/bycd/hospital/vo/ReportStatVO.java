package com.bycd.hospital.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;

/**
 * @author 贝利亚大王
 * @desc 报告数量统计，用于个人中心角标。
 *
 * @date 2026/11/15 23:01
 */
@Data
public class ReportStatVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 报告总数（已发布） */
    private long total;

    /** 检验类数量 */
    private long inspection;

    /** 检查类数量 */
    private long examination;

    /** 含异常项的报告数 */
    private long abnormal;

    /** 最近一次报告日期 */
    private LocalDate lastReportDate;
}
