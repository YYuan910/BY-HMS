package com.bycd.hospital.controller;

import com.bycd.hospital.dto.DoctorScheduleBatchParam;
import com.bycd.hospital.dto.DoctorScheduleQueryParam;
import com.bycd.hospital.service.DoctorScheduleService;
import com.bycd.hospital.vo.DoctorScheduleDayVO;
import com.bycd.hospital.vo.DoctorScheduleSubmitResultVO;
import com.bycd.hospital.vo.DoctorSelfScheduleVO;
import com.bycd.result.ResultData;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 医生端出诊排班接口。
 *
 * 医生身份由网关写入的 X-User-Id 换取，不接受前端传 doctorId。
 * 路径放在 /doctor/self 下，避免和居民端公开的 /doctor/* 查询混在一起。
 *
 * @author 贝利亚大王
 * @date 2026/11/19
 */
@Tag(name = "医生端-出诊排班", description = "查看本人排班、提交排班计划、查看排班状态")
@Validated
@RestController
@RequestMapping("/doctor/self/schedules")
@RequiredArgsConstructor
public class DoctorScheduleController {

    private final DoctorScheduleService doctorScheduleService;

    @Operation(summary = "查看本人排班", description = "按日期分组，含待复核、驳回、停诊等全部状态")
    @GetMapping
    public ResultData<List<DoctorScheduleDayVO>> list(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @ModelAttribute DoctorScheduleQueryParam param) {
        return ResultData.ok(doctorScheduleService.list(userId, param));
    }

    @Operation(summary = "提交排班计划",
            description = "支持批量；被驳回的时段再次提交视为修改重提，允许部分成功")
    @PostMapping
    public ResultData<DoctorScheduleSubmitResultVO> submit(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestBody @Valid DoctorScheduleBatchParam param) {
        return ResultData.ok(doctorScheduleService.submit(userId, param.getItems()));
    }

    @Operation(summary = "查看单条排班状态", description = "含驳回原因、审核时间与时段明细")
    @GetMapping("/{scheduleId}")
    public ResultData<DoctorSelfScheduleVO> detail(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @PathVariable Long scheduleId) {
        return ResultData.ok(doctorScheduleService.detail(userId, scheduleId));
    }
}
