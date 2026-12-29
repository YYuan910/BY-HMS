package com.bycd.appointment.controller;

import com.bycd.apis.DoctorInternalFeignApi;
import com.bycd.appointment.service.AppointmentService;
import com.bycd.appointment.vo.AppointmentListItemVO;
import com.bycd.appointment.vo.DoctorWorkbenchVO;
import com.bycd.dto.DoctorDTO;
import com.bycd.exception.BusinessException;
import com.bycd.result.PageResult;
import com.bycd.result.ResultData;
import com.bycd.result.ReturnCodeEnum;
import com.bycd.util.ResultDataUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/**
 * @author Yuan
 * @desc 医生端预约接口：工作台、当日患者、完成接诊
 * @date 2026/11/18 14:50
 */
@Tag(name = "医生端-预约", description = "工作台、当日患者、接诊完成")
@RestController
@RequestMapping("/appointment/doctor")
@RequiredArgsConstructor
public class DoctorAppointmentController {

    private final AppointmentService appointmentService;
    private final DoctorInternalFeignApi doctorInternalFeignApi;

    @Operation(summary = "医生端预约列表", description = "按日期/状态筛选自己的预约")
    @GetMapping("/list")
    public ResultData<PageResult<AppointmentListItemVO>> list(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        Long doctorId = currentDoctorId(userId);
        LocalDate start = startDate != null ? startDate : date;
        LocalDate end = endDate != null ? endDate : date;
        return ResultData.ok(appointmentService.doctorPageRange(doctorId, start, end, status, pageNum, pageSize));
    }

    @Operation(summary = "医生工作台当日概览")
    @GetMapping("/workbench")
    public ResultData<DoctorWorkbenchVO> workbench(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        Long doctorId = currentDoctorId(userId);
        return ResultData.ok(appointmentService.doctorWorkbench(doctorId, date));
    }

    @Operation(summary = "完成接诊", description = "只允许操作自己的预约")
    @PostMapping("/{id}/complete")
    public ResultData<Void> complete(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @PathVariable Long id) {
        appointmentService.completeVisit(id, currentDoctorId(userId));
        return ResultData.ok();
    }

    /**
     * 登录账号 → 医生档案ID
     */
    private Long currentDoctorId(Long userId) {
        if (userId == null) {
            throw new BusinessException(ReturnCodeEnum.RC403);
        }
        DoctorDTO doctor = ResultDataUtils.getData(doctorInternalFeignApi.getByAccount(userId));
        if (doctor == null) {
            throw new BusinessException(ReturnCodeEnum.RC403, "医生档案不存在，请联系医院管理员");
        }
        return doctor.getId();
    }
}
