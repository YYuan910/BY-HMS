package com.bycd.platform.service;

import com.bycd.dto.AuditRecordDTO;
import com.bycd.platform.dto.AuditRecordQueryParam;
import com.bycd.result.PageResult;

import java.util.List;

/**
 * 审核记录服务。
 *
 * @author 贝利亚大王
 * @date 2026/11/18
 */
public interface AuditRecordService {

    /**
     * 写一条审核记录（业务服务审核成功后调用）
     */
    void record(AuditRecordDTO dto);

    /**
     * 按业务查历史，时间倒序
     */
    List<AuditRecordDTO> history(Integer bizType, Long bizId);

    /**
     * 平台审核流水分页
     */
    PageResult<AuditRecordDTO> page(AuditRecordQueryParam param);
}
