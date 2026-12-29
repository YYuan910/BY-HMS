package com.bycd.platform.service;

import com.bycd.apis.MessagePlatformFeignApi;
import com.bycd.dto.SmsTemplateDTO;
import com.bycd.util.ResultDataUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SmsTemplateAdminService {

    private final MessagePlatformFeignApi messagePlatformFeignApi;

    public List<SmsTemplateDTO> list() {
        return ResultDataUtils.getData(messagePlatformFeignApi.listSmsTemplates());
    }

    public Long save(SmsTemplateDTO dto) {
        return ResultDataUtils.getData(messagePlatformFeignApi.saveSmsTemplate(dto));
    }
}
