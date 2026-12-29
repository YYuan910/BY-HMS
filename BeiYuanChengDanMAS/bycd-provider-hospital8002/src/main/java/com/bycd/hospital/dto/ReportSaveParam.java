package com.bycd.hospital.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * @author 贝利亚大王
 * @desc 管理端录入报告参数（报告头 + 明细项一次性提交）。
 *
 * <p>录入后默认 {@code status=0 待发布}，需要显式调发布接口才对居民可见，
 * 避免录错的数据直接暴露给患者。</p>
 *
 * @date 2026/11/15 22:56
 */
@Data
public class ReportSaveParam {

    /** 报告编号，医院内唯一；不传则自动生成 */
    @Size(max = 32, message = "报告编号不能超过32个字符")
    private String reportNo;

    /** 出具科室ID */
    @NotNull(message = "出具科室不能为空")
    private Long deptId;

    /** 开单医生ID，可为空 */
    private Long doctorId;

    /** 就诊人ID */
    @NotNull(message = "就诊人不能为空")
    private Long visitPersonId;

    /** 关联预约单ID，可为空 */
    private Long appointmentId;

    /** 类型：1检验 2检查 */
    @NotNull(message = "报告类型不能为空")
    private Integer reportType;

    /** 报告名称 */
    @NotBlank(message = "报告名称不能为空")
    @Size(max = 100, message = "报告名称不能超过100个字符")
    private String title;

    /** 报告日期 */
    @NotNull(message = "报告日期不能为空")
    private LocalDate reportDate;

    /** 报告结论 */
    @Size(max = 500, message = "报告结论不能超过500个字符")
    private String conclusion;

    /** 报告文件地址 */
    @Size(max = 255, message = "文件地址不能超过255个字符")
    private String fileUrl;

    /** 明细项，至少 1 个 */
    @Valid
    @NotNull(message = "明细项不能为空")
    @Size(min = 1, message = "报告至少需要一个明细项")
    private List<Item> items;

    /**
     * 明细项。
     */
    @Data
    public static class Item {

        @Size(max = 32, message = "项目编码不能超过32个字符")
        private String itemCode;

        @NotBlank(message = "项目名称不能为空")
        @Size(max = 100, message = "项目名称不能超过100个字符")
        private String itemName;

        @Size(max = 100, message = "结果值不能超过100个字符")
        private String resultValue;

        @Size(max = 20, message = "单位不能超过20个字符")
        private String unit;

        @Size(max = 100, message = "参考范围不能超过100个字符")
        private String refRange;

        /** 异常标记：0正常 1偏高 2偏低，不传按 0 */
        private Integer abnormalFlag;

        /** 排序号，不传按提交顺序 */
        private Integer sortNo;
    }
}
