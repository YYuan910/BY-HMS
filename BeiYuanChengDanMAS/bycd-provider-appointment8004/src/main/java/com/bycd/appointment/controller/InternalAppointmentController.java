package com.bycd.appointment.controller;

import com.bycd.appointment.service.AppointmentService;
import com.bycd.appointment.support.AppointmentToDtoConverter;
import com.bycd.appointment.vo.AppointmentDetailVO;
import com.bycd.dto.AppointmentDTO;
import com.bycd.dto.ScheduleAppointmentDTO;
import com.bycd.result.ResultData;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 预约服务内部接口，只给其它服务调用。
 *
 * 路径前缀 /internal/** 不在网关路由表里，公网访问不到，
 * 所以这里不做居民登录态校验，鉴权由调用方基于返回的 patientId 自己做。
 *
 * @author 贝利亚大王
 * @date 2026/11/15
 */
@Tag(name = "预约-内部", description = "服务间调用，不对外暴露")
@RestController
@RequestMapping("/internal/appointment")
@RequiredArgsConstructor
public class InternalAppointmentController {

    private final AppointmentService appointmentService;
    private final AppointmentToDtoConverter toDtoConverter;

    @Operation(summary = "预约详情（服务间调用）", description = "不做归属校验，调用方自行核对 patientId")
    @GetMapping("/{id}")
    public ResultData<AppointmentDetailVO> detail(@PathVariable Long id) {
        return ResultData.ok(appointmentService.detailForInternal(id));
    }

    @Operation(summary = "预约快照（服务间调用）", description = "返回 AppointmentDTO，供评价/消息服务使用")
    @GetMapping("/{id}/snapshot")
    public ResultData<AppointmentDTO> snapshot(@PathVariable Long id) {
        return ResultData.ok(toDtoConverter.toDto(appointmentService.detailForInternal(id)));
    }

    @Operation(summary = "按排班批量退号", description = "医院停诊时调用，退号并释放号源")
    @PostMapping("/cancel-by-schedule")
    public ResultData<Integer> cancelBySchedule(@RequestParam Long scheduleId,
                                                @RequestParam String reason) {
        return ResultData.ok(appointmentService.cancelBySchedule(scheduleId, reason));
    }

    @Operation(summary = "排班下的活跃预约", description = "停诊替诊前统计待迁移预约")
    @GetMapping("/active-by-schedule")
    public ResultData<List<ScheduleAppointmentDTO>> listActiveBySchedule(
            @RequestParam Long scheduleId) {
        return ResultData.ok(appointmentService.listActiveBySchedule(scheduleId));
    }

    @Operation(summary = "替诊迁移预约", description = "把原排班下的预约整体迁移到替诊排班")
    @PostMapping("/replace-by-schedule")
    public ResultData<Integer> replaceBySchedule(@RequestParam Long oldScheduleId,
                                                 @RequestParam Long newScheduleId,
                                                 @RequestParam Long newDoctorId) {
        return ResultData.ok(appointmentService.replaceBySchedule(
                oldScheduleId, newScheduleId, newDoctorId));
    }
}
