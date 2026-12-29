package com.bycd.platform.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bycd.dto.AuditRecordDTO;
import com.bycd.exception.BusinessException;
import com.bycd.platform.dto.AuditRecordQueryParam;
import com.bycd.platform.entity.AuditRecord;
import com.bycd.platform.mapper.AuditRecordMapper;
import com.bycd.platform.service.AuditRecordService;
import com.bycd.result.PageResult;
import com.bycd.result.ReturnCodeEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 审核记录实现。
 *
 * <p>只做"记录"，不参与业务状态判断：业务服务先把自己的状态 CAS 更新成功，
 * 再调用本服务写流水，因此这里不做重复校验。</p>
 *
 * @author 贝利亚大王
 * @date 2026/11/18
 */
@Service
@RequiredArgsConstructor
public class AuditRecordServiceImpl implements AuditRecordService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final int DEFAULT_PAGE_SIZE = 20;

    private final AuditRecordMapper auditRecordMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void record(AuditRecordDTO dto) {
        if (dto == null || dto.getBizType() == null || dto.getBizId() == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "审核业务类型和业务ID不能为空");
        }
        if (dto.getAuditStatus() == null
                || (dto.getAuditStatus() != 1 && dto.getAuditStatus() != 2)) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "审核结果只能是 1（通过）或 2（驳回）");
        }

        AuditRecord record = new AuditRecord();
        record.setBizType(dto.getBizType());
        record.setBizId(dto.getBizId());
        record.setAuditStatus(dto.getAuditStatus());
        record.setAuditRemark(trimToNull(dto.getAuditRemark()));
        record.setAuditorId(dto.getAuditorId());
        record.setAuditorName(trimToNull(dto.getAuditorName()));
        record.setCreatedAt(LocalDateTime.now());
        auditRecordMapper.insert(record);
    }

    @Override
    public List<AuditRecordDTO> history(Integer bizType, Long bizId) {
        if (bizType == null || bizId == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "业务类型和业务ID不能为空");
        }
        List<AuditRecord> records = auditRecordMapper.selectList(
                Wrappers.<AuditRecord>lambdaQuery()
                        .eq(AuditRecord::getBizType, bizType)
                        .eq(AuditRecord::getBizId, bizId)
                        .orderByDesc(AuditRecord::getCreatedAt)
                        .orderByDesc(AuditRecord::getId));
        return records.stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    public PageResult<AuditRecordDTO> page(AuditRecordQueryParam param) {
        AuditRecordQueryParam query = param == null ? new AuditRecordQueryParam() : param;
        long current = query.getPageNum() == null || query.getPageNum() < 1 ? 1L : query.getPageNum();
        long size = query.getPageSize() == null || query.getPageSize() < 1
                ? DEFAULT_PAGE_SIZE : Math.min(query.getPageSize(), MAX_PAGE_SIZE);

        LambdaQueryWrapper<AuditRecord> wrapper = Wrappers.lambdaQuery();
        wrapper.eq(query.getBizType() != null, AuditRecord::getBizType, query.getBizType())
                .eq(query.getBizId() != null, AuditRecord::getBizId, query.getBizId())
                .eq(query.getAuditStatus() != null, AuditRecord::getAuditStatus, query.getAuditStatus())
                .orderByDesc(AuditRecord::getCreatedAt)
                .orderByDesc(AuditRecord::getId);

        Page<AuditRecord> page = auditRecordMapper.selectPage(new Page<>(current, size), wrapper);
        List<AuditRecordDTO> rows = page.getRecords().stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
        return PageResult.of(rows, page.getTotal(), page.getCurrent(), page.getSize());
    }

    private AuditRecordDTO toDTO(AuditRecord record) {
        AuditRecordDTO dto = new AuditRecordDTO();
        dto.setId(record.getId());
        dto.setBizType(record.getBizType());
        dto.setBizId(record.getBizId());
        dto.setAuditStatus(record.getAuditStatus());
        dto.setAuditRemark(record.getAuditRemark());
        dto.setAuditorId(record.getAuditorId());
        dto.setAuditorName(record.getAuditorName());
        dto.setCreatedAt(record.getCreatedAt());
        return dto;
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
