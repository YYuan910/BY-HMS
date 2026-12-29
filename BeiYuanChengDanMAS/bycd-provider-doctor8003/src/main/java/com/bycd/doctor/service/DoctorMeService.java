package com.bycd.doctor.service;

import com.bycd.doctor.dto.DoctorMeUpdateDto;
import com.bycd.dto.DoctorDTO;

/**
 * @author Yuan
 * @desc 医生端个人资料
 * @date 2026/11/18 14:36
 */
public interface DoctorMeService {

    DoctorDTO me(Long accountId);

    DoctorDTO update(Long accountId, DoctorMeUpdateDto dto);

    /**
     * 提交医院管理员复核：审核状态置为待审核
     */
    void submitAudit(Long accountId);
}
