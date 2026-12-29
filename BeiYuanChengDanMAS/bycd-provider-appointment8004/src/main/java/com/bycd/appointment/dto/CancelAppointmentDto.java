package com.bycd.appointment.dto;

import lombok.Data;

/**
 * @author Yuan
 * @desc 退号请求，原因可不填
 * @date 2026/11/12 17:20
 */
@Data
public class CancelAppointmentDto {
    private String reason;
}
