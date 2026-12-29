package com.bycd.platform.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.bycd.platform.entity.SysConfig;
import com.bycd.platform.mapper.SysConfigMapper;
import com.bycd.result.ResultData;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/config")
@RequiredArgsConstructor
public class InternalConfigController {

    private final SysConfigMapper sysConfigMapper;

    @GetMapping("/value")
    public ResultData<String> getValue(@RequestParam String key) {
        SysConfig config = sysConfigMapper.selectOne(Wrappers.<SysConfig>lambdaQuery()
                .eq(SysConfig::getConfigKey, key)
                .last("LIMIT 1"));
        return ResultData.ok(config == null ? null : config.getConfigValue());
    }
}
