package com.bycd.platform.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.bycd.exception.BusinessException;
import com.bycd.platform.entity.SysConfig;
import com.bycd.platform.mapper.SysConfigMapper;
import com.bycd.platform.vo.ConfigUpdateParam;
import com.bycd.result.ReturnCodeEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SysConfigAdminService {

    private final SysConfigMapper sysConfigMapper;

    public List<SysConfig> list(String group, String keyword) {
        return sysConfigMapper.selectList(Wrappers.<SysConfig>lambdaQuery()
                .eq(StringUtils.hasText(group), SysConfig::getConfigGroup, group)
                .and(StringUtils.hasText(keyword), wrapper -> wrapper
                        .like(SysConfig::getConfigKey, keyword)
                        .or()
                        .like(SysConfig::getRemark, keyword))
                .orderByAsc(SysConfig::getConfigGroup)
                .orderByAsc(SysConfig::getId));
    }

    public void update(String configKey, ConfigUpdateParam param, Long operatorId) {
        if (!StringUtils.hasText(configKey)) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "配置键不能为空");
        }
        if (param == null || !StringUtils.hasText(param.getConfigValue())) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "配置值不能为空");
        }
        SysConfig config = sysConfigMapper.selectOne(Wrappers.<SysConfig>lambdaQuery()
                .eq(SysConfig::getConfigKey, configKey)
                .last("LIMIT 1"));
        if (config == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "配置项不存在");
        }
        String value = param.getConfigValue().trim();
        validateValue(config.getValueType(), value);
        config.setConfigValue(value);
        if (param.getRemark() != null) {
            config.setRemark(param.getRemark().trim());
        }
        config.setUpdatedBy(operatorId == null ? 0L : operatorId);
        sysConfigMapper.updateById(config);
    }

    private void validateValue(String valueType, String value) {
        if ("int".equalsIgnoreCase(valueType)) {
            try {
                long number = Long.parseLong(value);
                if (number < 0) {
                    throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "整数值不能小于0");
                }
            } catch (NumberFormatException e) {
                throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "该配置项只能填写整数");
            }
        }
        if ("bool".equalsIgnoreCase(valueType)
                && !"true".equalsIgnoreCase(value) && !"false".equalsIgnoreCase(value)) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "该配置项只能填写 true 或 false");
        }
    }
}
