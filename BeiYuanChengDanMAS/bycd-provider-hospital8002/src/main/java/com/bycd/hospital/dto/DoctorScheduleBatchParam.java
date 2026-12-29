package com.bycd.hospital.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 医生批量提交排班计划的请求体。
 *
 * 单独包一层是因为直接在 List 上做元素校验在 Spring 里不生效。
 *
 * @author 贝利亚大王
 * @date 2026/11/19
 */
@Data
public class DoctorScheduleBatchParam {

    @NotEmpty(message = "请至少提交一条排班")
    @Size(max = 31, message = "单次最多提交 31 条排班")
    private List<@Valid DoctorScheduleSubmitParam> items;
}
