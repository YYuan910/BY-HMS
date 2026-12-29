package com.bycd.appointment.controller;

import com.bycd.appointment.service.AppointmentService;
import com.bycd.appointment.vo.AppointmentListItemVO;
import com.bycd.exception.BusinessException;
import com.bycd.result.PageResult;
import com.bycd.result.ResultData;
import com.bycd.result.ReturnCodeEnum;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/**
 * @author Yuan
 * @desc 医院端/平台端预约查询
 * @date 2026/12/24
 */
@Tag(name = "管理端-预约", description = "医院端预约列表与当日统计")
@RestController
@RequestMapping("/appointment/manage")
@RequiredArgsConstructor
public class AppointmentManageController {

    private final AppointmentService appointmentService;

    @Operation(summary = "医院端预约列表", description = "医院管理员只能看本院预约")
    @GetMapping("/list")
    public ResultData<PageResult<AppointmentListItemVO>> list(
            @RequestHeader(value = "X-User-Type", required = false) Integer userType,
            @RequestHeader(value = "X-Hospital-Id", required = false) Long hospitalId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        LocalDate start = startDate != null ? startDate : date;
        LocalDate end = endDate != null ? endDate : date;
        return ResultData.ok(appointmentService.managePageRange(resolveHospital(userType, hospitalId), start, end, status, pageNum, pageSize));
    }

    @Operation(summary = "医院端当日预约数量")
    @GetMapping("/count")
    public ResultData<Long> count(
            @RequestHeader(value = "X-User-Type", required = false) Integer userType,
            @RequestHeader(value = "X-Hospital-Id", required = false) Long hospitalId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResultData.ok(appointmentService.manageCount(resolveHospital(userType, hospitalId), date));
    }

    private Long resolveHospital(Integer userType, Long hospitalId) {
        if (userType == null || (userType != 3 && userType != 4)) {
            throw new BusinessException(ReturnCodeEnum.RC403);
        }
        if (userType == 4) {
            return null;
        }
        if (hospitalId == null || hospitalId <= 0) {
            throw new BusinessException(ReturnCodeEnum.RC403, "未绑定医院");
        }
        return hospitalId;
    }
}
