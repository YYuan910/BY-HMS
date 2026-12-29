package com.bycd.appointment.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * @author Yuan
 * @desc 创建预约请求
 * @date 2026/11/12 16:24
 */

@Data
public class CreateAppointmentDto {

    /** 号源时段ID */
    @NotNull(message = "号源不能为空")
    private Long slotId;

    /** 就诊人ID */
    @NotNull(message = "就诊人不能为空")
    private Long visitPersonId;
}