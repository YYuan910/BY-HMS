package com.bycd.message.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.bycd.dto.SmsTemplateDTO;
import com.bycd.exception.BusinessException;
import com.bycd.message.entity.SmsTemplate;
import com.bycd.message.mapper.SmsTemplateMapper;
import com.bycd.message.service.SmsTemplateService;
import com.bycd.result.ReturnCodeEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SmsTemplateServiceImpl implements SmsTemplateService {

    private final SmsTemplateMapper smsTemplateMapper;

    @Override
    public List<SmsTemplateDTO> list() {
        return smsTemplateMapper.selectList(Wrappers.<SmsTemplate>lambdaQuery()
                        .orderByAsc(SmsTemplate::getId))
                .stream().map(this::toDTO).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long save(SmsTemplateDTO dto) {
        if (dto == null || !StringUtils.hasText(dto.getTemplateCode())) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "模板编码不能为空");
        }
        if (!StringUtils.hasText(dto.getTemplateName())) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "模板名称不能为空");
        }
        if (!StringUtils.hasText(dto.getContent())) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "模板内容不能为空");
        }
        String code = dto.getTemplateCode().trim().toUpperCase();
        if (code.length() > 32) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "模板编码不能超过32个字符");
        }
        Integer status = dto.getStatus() == null ? 1 : dto.getStatus();
        if (status != 0 && status != 1) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "模板状态只能是 0 或 1");
        }
        SmsTemplate duplicate = smsTemplateMapper.selectOne(Wrappers.<SmsTemplate>lambdaQuery()
                .eq(SmsTemplate::getTemplateCode, code)
                .ne(dto.getId() != null, SmsTemplate::getId, dto.getId())
                .last("LIMIT 1"));
        if (duplicate != null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "模板编码已存在");
        }
        if (dto.getId() == null) {
            SmsTemplate entity = new SmsTemplate();
            entity.setTemplateCode(code);
            entity.setTemplateName(dto.getTemplateName().trim());
            entity.setContent(dto.getContent().trim());
            entity.setParams(StringUtils.hasText(dto.getParams()) ? dto.getParams().trim() : null);
            entity.setStatus(status);
            smsTemplateMapper.insert(entity);
            return entity.getId();
        }
        SmsTemplate existing = smsTemplateMapper.selectById(dto.getId());
        if (existing == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "短信模板不存在");
        }
        existing.setTemplateCode(code);
        existing.setTemplateName(dto.getTemplateName().trim());
        existing.setContent(dto.getContent().trim());
        existing.setParams(StringUtils.hasText(dto.getParams()) ? dto.getParams().trim() : null);
        existing.setStatus(status);
        smsTemplateMapper.updateById(existing);
        return existing.getId();
    }

    private SmsTemplateDTO toDTO(SmsTemplate entity) {
        SmsTemplateDTO dto = new SmsTemplateDTO();
        dto.setId(entity.getId());
        dto.setTemplateCode(entity.getTemplateCode());
        dto.setTemplateName(entity.getTemplateName());
        dto.setContent(entity.getContent());
        dto.setParams(entity.getParams());
        dto.setStatus(entity.getStatus());
        dto.setCreatedAt(entity.getCreatedAt());
        dto.setUpdatedAt(entity.getUpdatedAt());
        return dto;
    }
}
