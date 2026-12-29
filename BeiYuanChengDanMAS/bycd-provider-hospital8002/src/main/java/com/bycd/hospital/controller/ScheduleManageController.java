package com.bycd.hospital.controller;

import com.bycd.exception.BusinessException;
import com.bycd.hospital.dto.HospitalScheduleCreateParam;
import com.bycd.hospital.dto.ScheduleAuditDto;
import com.bycd.hospital.dto.ScheduleBatchParam;
import com.bycd.hospital.dto.ScheduleManageQueryParam;
import com.bycd.hospital.service.ScheduleManageService;
import com.bycd.hospital.vo.ScheduleImportResultVO;
import com.bycd.hospital.vo.ScheduleManageVO;
import com.bycd.result.PageResult;
import com.bycd.result.ResultData;
import com.bycd.result.ReturnCodeEnum;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

/**
 * @author Yuan
 * @desc 医院端排班管理接口
 * @date 2026/11/17 15:47
 */
@Tag(name = "医院端排班管理", description = "待复核排班、复核通过放号、驳回")
@Validated
@RestController
@RequestMapping("/hospital/manage/schedules")
@RequiredArgsConstructor
public class ScheduleManageController {

    private final ScheduleManageService scheduleManageService;

    @Operation(summary = "排班列表", description = "默认查待复核；status 可传 0/1/2/3")
    @GetMapping
    public ResultData<PageResult<ScheduleManageVO>> page(
            @RequestHeader(value = "X-Hospital-Id", required = false) Long hospitalId,
            @ModelAttribute ScheduleManageQueryParam param) {
        return ResultData.ok(scheduleManageService.page(hospitalId, param));
    }

    @Operation(summary = "复核通过并放号")
    @PutMapping("/{scheduleId}/approve")
    public ResultData<Void> approve(
            @RequestHeader(value = "X-Hospital-Id", required = false) Long hospitalId,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @PathVariable Long scheduleId,
            @RequestBody(required = false) ScheduleAuditDto dto) {
        scheduleManageService.approve(hospitalId, scheduleId, dto, userId);
        return ResultData.ok();
    }

    @Operation(summary = "复核驳回")
    @PutMapping("/{scheduleId}/reject")
    public ResultData<Void> reject(
            @RequestHeader(value = "X-Hospital-Id", required = false) Long hospitalId,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @PathVariable Long scheduleId,
            @RequestBody @Valid ScheduleAuditDto dto) {
        scheduleManageService.reject(hospitalId, scheduleId, dto, userId);
        return ResultData.ok();
    }

    @Operation(summary = "手工新增排班", description = "医院端为医生新增一条待复核排班")
    @PostMapping
    public ResultData<Void> create(
            @RequestHeader(value = "X-Hospital-Id", required = false) Long hospitalId,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestBody HospitalScheduleCreateParam param) {
        scheduleManageService.create(hospitalId, param, userId);
        return ResultData.ok();
    }

    @Operation(summary = "批量通过并放号")
    @PostMapping("/batch-approve")
    public ResultData<ScheduleImportResultVO> batchApprove(
            @RequestHeader(value = "X-Hospital-Id", required = false) Long hospitalId,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestBody ScheduleBatchParam param) {
        return ResultData.ok(scheduleManageService.batchAudit(hospitalId, param, true, userId));
    }

    @Operation(summary = "批量驳回")
    @PostMapping("/batch-reject")
    public ResultData<ScheduleImportResultVO> batchReject(
            @RequestHeader(value = "X-Hospital-Id", required = false) Long hospitalId,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestBody ScheduleBatchParam param) {
        return ResultData.ok(scheduleManageService.batchAudit(hospitalId, param, false, userId));
    }

    @Operation(summary = "批量导入排班",
            description = "表头：医生工号、科室编码、出诊日期、时段、总号源、挂号费(元)、备注")
    @PostMapping("/import")
    public ResultData<ScheduleImportResultVO> importSchedules(
            @RequestHeader(value = "X-Hospital-Id", required = false) Long hospitalId,
            @RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "请上传 Excel 文件");
        }
        try (InputStream inputStream = file.getInputStream()) {
            return ResultData.ok(scheduleManageService.importExcel(hospitalId, inputStream));
        } catch (IOException e) {
            throw new BusinessException(ReturnCodeEnum.RC500, "读取 Excel 失败");
        }
    }
}
