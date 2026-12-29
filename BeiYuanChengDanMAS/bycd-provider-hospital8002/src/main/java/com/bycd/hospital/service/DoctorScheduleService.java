package com.bycd.hospital.service;

import com.bycd.hospital.dto.DoctorScheduleQueryParam;
import com.bycd.hospital.dto.DoctorScheduleSubmitParam;
import com.bycd.hospital.vo.DoctorScheduleDayVO;
import com.bycd.hospital.vo.DoctorScheduleSubmitResultVO;
import com.bycd.hospital.vo.DoctorSelfScheduleVO;

import java.util.List;

/**
 * 医生自助排班服务：查看本人排班、提交排班计划、查看排班状态。
 *
 * @author 贝利亚大王
 * @date 2026/11/19
 */
public interface DoctorScheduleService {

    /**
     * 查看本人排班，按日期分组，包含待复核、驳回、停诊等全部状态。
     */
    List<DoctorScheduleDayVO> list(Long accountId, DoctorScheduleQueryParam param);

    /**
     * 批量提交排班计划，允许部分成功。
     */
    DoctorScheduleSubmitResultVO submit(Long accountId, List<DoctorScheduleSubmitParam> items);

    /**
     * 查看单条排班详情，附带驳回原因和时段。
     */
    DoctorSelfScheduleVO detail(Long accountId, Long scheduleId);
}
