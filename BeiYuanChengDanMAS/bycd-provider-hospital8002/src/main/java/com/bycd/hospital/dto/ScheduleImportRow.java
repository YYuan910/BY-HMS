package com.bycd.hospital.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

/**
 * @author Yuan
 * @desc 排班导入行（Excel 表头与字段一一对应）
 * @date 2026/11/17 16:00
 */
@Data
public class ScheduleImportRow {

    @ExcelProperty("医生工号")
    private String doctorCode;

    @ExcelProperty("科室编码")
    private String deptCode;

    @ExcelProperty("出诊日期")
    private String workDate;

    /** 上午 / 下午，或 1 / 2 */
    @ExcelProperty("时段")
    private String period;

    @ExcelProperty("总号源")
    private Integer totalQuota;

    /** 元，例如 50 */
    @ExcelProperty("挂号费(元)")
    private Double regFeeYuan;

    @ExcelProperty("备注")
    private String remark;
}
