package com.bycd.platform.controller;

import com.bycd.dto.PlatformMonitorDTO;
import com.bycd.platform.service.PlatformMonitorService;
import com.bycd.result.ResultData;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/platform/monitor")
@RequiredArgsConstructor
public class PlatformMonitorController {

    private final PlatformMonitorService platformMonitorService;

    @GetMapping("/overview")
    public ResultData<PlatformMonitorDTO> overview(
            @RequestParam(defaultValue = "30") Integer days,
            @RequestParam(required = false) Long hospitalId) {
        return ResultData.ok(platformMonitorService.overview(days, hospitalId));
    }
}
