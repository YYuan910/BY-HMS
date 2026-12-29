package com.bycd.hospital.controller;

import com.bycd.hospital.dto.ScheduleQueryParam;
import com.bycd.hospital.service.ScheduleQueryService;
import com.bycd.hospital.vo.DoctorScheduleVO;
import com.bycd.hospital.vo.ScheduleVO;
import com.bycd.hospital.vo.TimeSlotVO;
import com.bycd.result.PageResult;
import com.bycd.result.ResultData;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/9 11:51
 * @Description: 号源查询：排班、剩余号源、挂号费、医生排班日历。
 */
@Tag(name = "号源查询")
@Validated
@RestController
@RequestMapping("/hospital/query")
@RequiredArgsConstructor
public class ScheduleQueryController {

    private final ScheduleQueryService scheduleQueryService;

    @Operation(summary = "号源查询", description = "按医院/科室/医生/日期/上午下午分页查询已放号排班；默认只看有余量的")
    @GetMapping("/schedules")
    public ResultData<PageResult<ScheduleVO>> search(
            @Valid @ModelAttribute ScheduleQueryParam param) {
        return ResultData.ok(scheduleQueryService.searchSchedules(param));
    }

    @Operation(summary = "排班详情", description = "返回排班信息、挂号费和每个时段的剩余号源")
    @GetMapping("/schedules/{scheduleId}")
    public ResultData<ScheduleVO> detail(@PathVariable("scheduleId") Long scheduleId) {
        return ResultData.ok(scheduleQueryService.getScheduleDetail(scheduleId));
    }

    @Operation(summary = "查看剩余号源与挂号费用", description = "返回某个排班下所有时段的 quota/usedCount/remainingCount 和可预约标记")
    @GetMapping("/schedules/{scheduleId}/slots")
    public ResultData<List<TimeSlotVO>> slots(@PathVariable("scheduleId") Long scheduleId) {
        return ResultData.ok(scheduleQueryService.listTimeSlots(scheduleId));
    }

    @Operation(summary = "查看医生排班与时段", description = "按日期分组返回医生未来排班，每天包含上午/下午及具体时段")
    @GetMapping("/doctors/{doctorId}/schedules")
    public ResultData<DoctorScheduleVO> doctorSchedules(
            @PathVariable("doctorId") Long doctorId,
            @Parameter(description = "开始日期，默认今天")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @Parameter(description = "结束日期，默认从开始日期起可预约天数")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResultData.ok(scheduleQueryService.getDoctorSchedule(doctorId, startDate, endDate));
    }
}
