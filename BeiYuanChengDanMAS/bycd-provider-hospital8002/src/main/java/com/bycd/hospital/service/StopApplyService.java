package com.bycd.hospital.service;

import com.bycd.hospital.dto.StopApplyAuditDto;
import com.bycd.hospital.vo.StopApplyVO;
import com.bycd.result.PageResult;

/**
 * @author Yuan
 * @desc 医院端停诊审批
 * @date 2026/11/17 16:24
 */
public interface StopApplyService {

    PageResult<StopApplyVO> page(Long hospitalId, Integer applyStatus, long pageNum, long pageSize);

    /**
     * 审批通过：排班停诊、批量退号、记录影响单数
     */
    void approve(Long hospitalId, Long applyId, StopApplyAuditDto dto, Long operatorId);

    /**
     * 审批驳回
     */
    void reject(Long hospitalId, Long applyId, StopApplyAuditDto dto, Long operatorId);
}
