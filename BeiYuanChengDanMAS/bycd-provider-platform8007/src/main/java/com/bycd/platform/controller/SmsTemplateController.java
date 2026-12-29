package com.bycd.platform.controller;

import com.bycd.dto.SmsTemplateDTO;
import com.bycd.platform.service.SmsTemplateAdminService;
import com.bycd.result.ResultData;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/platform/sms-template")
@RequiredArgsConstructor
public class SmsTemplateController {

    private final SmsTemplateAdminService smsTemplateAdminService;

    @GetMapping("/list")
    public ResultData<List<SmsTemplateDTO>> list() {
        return ResultData.ok(smsTemplateAdminService.list());
    }

    @PostMapping("/save")
    public ResultData<Long> save(@RequestBody SmsTemplateDTO dto) {
        return ResultData.ok(smsTemplateAdminService.save(dto));
    }
}
