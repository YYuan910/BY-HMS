package com.bycd.appointment.controller;

import com.bycd.appointment.service.PlatformAdminService;
import com.bycd.dto.BlacklistCreateDTO;
import com.bycd.dto.BlacklistDTO;
import com.bycd.dto.PlatformMonitorDTO;
import com.bycd.dto.ViolationRecordDTO;
import com.bycd.result.ResultData;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/internal/platform")
@RequiredArgsConstructor
public class InternalPlatformController {

    private final PlatformAdminService platformAdminService;

    @GetMapping("/blacklists")
    public ResultData<List<BlacklistDTO>> listBlacklists(
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long patientId) {
        return ResultData.ok(platformAdminService.listBlacklists(status, patientId));
    }

    @PostMapping("/blacklists")
    public ResultData<Long> addBlacklist(@RequestBody BlacklistCreateDTO dto) {
        return ResultData.ok(platformAdminService.addBlacklist(dto));
    }

    @PostMapping("/blacklists/{id}/release")
    public ResultData<Void> releaseBlacklist(@PathVariable Long id,
                                             @RequestParam String reason,
                                             @RequestParam Long operatorId) {
        platformAdminService.releaseBlacklist(id, reason, operatorId);
        return ResultData.ok();
    }

    @GetMapping("/violations")
    public ResultData<List<ViolationRecordDTO>> listViolations(
            @RequestParam(required = false) Long patientId,
            @RequestParam(required = false) Integer status) {
        return ResultData.ok(platformAdminService.listViolations(patientId, status));
    }

    @GetMapping("/monitor/overview")
    public ResultData<PlatformMonitorDTO> monitorOverview(
            @RequestParam(defaultValue = "30") Integer days,
            @RequestParam(required = false) Long hospitalId) {
        return ResultData.ok(platformAdminService.monitorOverview(days, hospitalId));
    }
}
