package com.bycd.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author 贝利亚大王
 * @desc 科室信息（服务间共享）。
 *
 * <p>预约列表/详情要展示"心血管内科"这样的科室名，而科室表在
 * {@code bycd_hospital} 库，所以通过 {@code HospitalQueryFeignApi} 批量取。</p>
 *
 * @date 2026/11/15 21:20
 */
@Data
@Schema(description = "科室信息")
public class DepartmentDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "科室ID")
    private Long id;

    @Schema(description = "医院ID")
    private Long hospitalId;

    @Schema(description = "父科室ID，一级科室为 0")
    private Long parentId;

    @Schema(description = "科室编码")
    private String deptCode;

    @Schema(description = "科室名称")
    private String deptName;

    @Schema(description = "科室位置，例如 门诊楼3层")
    private String location;

    @Schema(description = "科室电话")
    private String phone;

    @Schema(description = "状态：1-正常 0-停用")
    private Integer status;
}
