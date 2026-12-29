package com.bycd.hospital.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/**
 * @author 贝利亚大王
 * @desc 居民端报告列表查询条件。
 *
 * <p>只允许查自己的报告，{@code patientId} 由网关请求头决定，不接受前端传参。</p>
 *
 * @date 2026/11/15 22:55
 */
@Data
public class ReportQueryParam {

    /** 类型：1检验 2检查，不传查全部 */
    @Min(value = 1, message = "报告类型不合法")
    @Max(value = 2, message = "报告类型不合法")
    private Integer reportType;

    /** 报告日期起，含 */
    private LocalDate dateFrom;

    /** 报告日期止，含 */
    private LocalDate dateTo;

    /** 只看某个就诊人的报告 */
    private Long visitPersonId;

    /** 报告名称 / 报告编号关键字 */
    @Size(max = 50, message = "关键字不能超过50个字符")
    private String keyword;

    @Min(value = 1, message = "页码从1开始")
    private long page = 1;

    @Min(value = 1, message = "每页条数至少1")
    @Max(value = 50, message = "每页最多50条")
    private long size = 10;
}
