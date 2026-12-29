package com.bycd.hospital.service;

import com.bycd.hospital.dto.HospitalScheduleCreateParam;
import com.bycd.hospital.dto.ScheduleBatchParam;
import com.bycd.hospital.dto.ScheduleAuditDto;
import com.bycd.hospital.dto.ScheduleManageQueryParam;
import com.bycd.hospital.vo.ScheduleImportResultVO;
import com.bycd.hospital.vo.ScheduleManageVO;
import com.bycd.result.PageResult;

import java.io.InputStream;

/**
 * @author Yuan
 * @desc 医院端排班管理
 * @date 2026/11/17 15:44
 */
public interface ScheduleManageService {

    /**
     * 本院排班分页查询（可按状态筛选，默认查待复核）
     */
    PageResult<ScheduleManageVO> page(Long hospitalId, ScheduleManageQueryParam param);

    /**
     * 复核通过：排班放号，并按模板生成时段
     *
     * @param operatorId 操作人账号ID，来自网关写入的 X-User-Id
     */
    void approve(Long hospitalId, Long scheduleId, ScheduleAuditDto dto, Long operatorId);

    /**
     * 复核驳回：排班置为已过期，记录审核意见
     */
    void reject(Long hospitalId, Long scheduleId, ScheduleAuditDto dto, Long operatorId);

    /**
     * 批量导入排班：解析 Excel，逐行校验后入库（待复核）
     */
    ScheduleImportResultVO importExcel(Long hospitalId, InputStream inputStream);

    /**
     * 医院端手工新增排班（待复核），医生必须属于本院
     */
    void create(Long hospitalId, HospitalScheduleCreateParam param, Long operatorId);

    /**
     * 批量复核：approve=true 批量通过并放号，false 批量驳回
     */
    ScheduleImportResultVO batchAudit(Long hospitalId, ScheduleBatchParam param, boolean approve, Long operatorId);
}
