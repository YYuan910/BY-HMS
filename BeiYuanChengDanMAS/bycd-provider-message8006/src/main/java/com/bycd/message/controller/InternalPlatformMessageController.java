package com.bycd.message.controller;

import com.bycd.dto.SmsTemplateDTO;
import com.bycd.message.service.SmsTemplateService;
import com.bycd.result.ResultData;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/internal/platform")
@RequiredArgsConstructor
public class InternalPlatformMessageController {

    private final SmsTemplateService smsTemplateService;

    @GetMapping("/sms-templates")
    public ResultData<List<SmsTemplateDTO>> listSmsTemplates() {
        return ResultData.ok(smsTemplateService.list());
    }

    @PostMapping("/sms-templates")
    public ResultData<Long> saveSmsTemplate(@RequestBody SmsTemplateDTO dto) {
        return ResultData.ok(smsTemplateService.save(dto));
    }
}
