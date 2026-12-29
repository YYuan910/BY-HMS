package com.bycd.apis;

import com.bycd.dto.SmsTemplateDTO;
import com.bycd.result.ResultData;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

@FeignClient(
        name = "bycd-provider-message",
        contextId = "messagePlatformFeignApi",
        path = "/internal/platform"
)
public interface MessagePlatformFeignApi {

    @GetMapping("/sms-templates")
    ResultData<List<SmsTemplateDTO>> listSmsTemplates();

    @PostMapping("/sms-templates")
    ResultData<Long> saveSmsTemplate(@RequestBody SmsTemplateDTO dto);
}
