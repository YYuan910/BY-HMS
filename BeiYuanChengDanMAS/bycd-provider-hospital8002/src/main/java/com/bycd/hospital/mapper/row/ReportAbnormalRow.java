package com.bycd.hospital.mapper.row;

/**
 * @author 贝利亚大王
 * @desc 报告异常项数量统计行（report_item 聚合结果）。
 * @date 2026/11/15 22:53
 */
public class ReportAbnormalRow {

    private Long reportId;

    private Long abnormalCount;

    public Long getReportId() {
        return reportId;
    }

    public void setReportId(Long reportId) {
        this.reportId = reportId;
    }

    public Long getAbnormalCount() {
        return abnormalCount;
    }

    public void setAbnormalCount(Long abnormalCount) {
        this.abnormalCount = abnormalCount;
    }
}
