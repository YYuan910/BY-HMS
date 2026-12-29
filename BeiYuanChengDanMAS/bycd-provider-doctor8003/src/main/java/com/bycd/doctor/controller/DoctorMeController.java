package com.bycd.doctor.controller;

import com.bycd.doctor.dto.DoctorMeUpdateDto;
import com.bycd.doctor.service.DoctorMeService;
import com.bycd.dto.DoctorDTO;
import com.bycd.result.ResultData;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author Yuan
 * @desc 医生端个人资料接口
 * @date 2026/11/18 14:39
 */
@Tag(name = "医生端-个人信息", description = "查看资料、维护资料、提交复核")
@RestController
@RequestMapping("/doctor/me")
@RequiredArgsConstructor
public class DoctorMeController {

    private final DoctorMeService doctorMeService;

    @Operation(summary = "查看个人资料")
    @GetMapping("/profile")
    public ResultData<DoctorDTO> profile(
            @RequestHeader(value = "X-User-Id", required = false) Long userId) {
        return ResultData.ok(doctorMeService.me(userId));
    }

    @Operation(summary = "维护简介/职称/擅长疾病/资质")
    @PutMapping("/profile")
    public ResultData<DoctorDTO> update(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestBody @Valid DoctorMeUpdateDto dto) {
        return ResultData.ok(doctorMeService.update(userId, dto));
    }

    @Operation(summary = "提交医院管理员复核")
    @PostMapping("/submit")
    public ResultData<Void> submit(
            @RequestHeader(value = "X-User-Id", required = false) Long userId) {
        doctorMeService.submitAudit(userId);
        return ResultData.ok();
    }
}
