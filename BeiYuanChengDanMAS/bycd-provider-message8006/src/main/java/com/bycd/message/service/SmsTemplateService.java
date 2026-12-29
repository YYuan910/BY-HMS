package com.bycd.message.service;

import com.bycd.dto.SmsTemplateDTO;

import java.util.List;

public interface SmsTemplateService {

    List<SmsTemplateDTO> list();

    Long save(SmsTemplateDTO dto);
}
