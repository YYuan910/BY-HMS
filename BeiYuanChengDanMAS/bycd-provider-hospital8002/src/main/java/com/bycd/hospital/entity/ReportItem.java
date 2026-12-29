package com.bycd.hospital.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * @author 贝利亚大王
 * @desc 报告明细项（bycd_hospital.report_item）。
 *
 * <p>{@code abnormalFlag}：0 正常 / 1 偏高 / 2 偏低，前端据此标红。</p>
 *
 * @date 2026/11/15 22:51
 */
@Data
@TableName("report_item")
public class ReportItem {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long reportId;

    /** 项目编码 */
    private String itemCode;

    /** 项目名称 */
    private String itemName;

    /** 检验结果值 */
    private String resultValue;

    /** 结果单位 */
    private String unit;

    /** 参考范围 */
    private String refRange;

    /** 异常标记：0正常 1偏高 2偏低 */
    private Integer abnormalFlag;

    /** 排序号 */
    private Integer sortNo;
}
