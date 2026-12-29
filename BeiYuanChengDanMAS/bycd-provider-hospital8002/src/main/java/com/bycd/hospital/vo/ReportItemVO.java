package com.bycd.hospital.vo;

import lombok.Data;

/**
 * @author 贝利亚大王
 * @desc 报告明细项展示对象。
 *
 * <p>{@code abnormalFlag} 会翻译成中文，前端直接按 {@code abnormalFlag > 0} 标红。</p>
 *
 * @date 2026/11/15 22:59
 */
@Data
public class ReportItemVO {

    private Long id;

    private String itemCode;

    private String itemName;

    private String resultValue;

    private String unit;

    private String refRange;

    /** 异常标记：0正常 1偏高 2偏低 */
    private Integer abnormalFlag;

    /** 异常标记中文 */
    private String abnormalDesc;

    private Integer sortNo;

    public static String abnormalDesc(Integer flag) {
        if (flag == null) {
            return "正常";
        }
        return switch (flag) {
            case 1 -> "偏高";
            case 2 -> "偏低";
            default -> "正常";
        };
    }
}
