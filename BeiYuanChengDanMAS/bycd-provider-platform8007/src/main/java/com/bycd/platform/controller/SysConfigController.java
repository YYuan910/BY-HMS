package com.bycd.platform.controller;

import com.bycd.platform.entity.SysConfig;
import com.bycd.platform.service.SysConfigAdminService;
import com.bycd.platform.vo.ConfigUpdateParam;
import com.bycd.result.ResultData;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/platform/config")
@RequiredArgsConstructor
public class SysConfigController {

    private final SysConfigAdminService sysConfigAdminService;

    @GetMapping("/list")
    public ResultData<List<SysConfig>> list(@RequestParam(required = false) String group,
                                            @RequestParam(required = false) String keyword) {
        return ResultData.ok(sysConfigAdminService.list(group, keyword));
    }

    @PutMapping("/{configKey}")
    public ResultData<Void> update(@PathVariable String configKey,
                                   @RequestBody ConfigUpdateParam param,
                                   @RequestHeader(value = "X-User-Id", required = false) Long operatorId) {
        sysConfigAdminService.update(configKey, param, operatorId);
        return ResultData.ok();
    }
}
