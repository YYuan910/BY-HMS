package com.bycd.doctor.controller;

import com.bycd.doctor.entity.Doctor;
import com.bycd.doctor.mapper.DoctorMapper;
import com.bycd.dto.DoctorDTO;
import com.bycd.result.ResultData;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author Yuan
 * @desc 医生服务内部接口，只给其它服务调用
 * @date 2026/11/18 14:31
 */
@RestController
@RequestMapping("/internal/doctor")
@RequiredArgsConstructor
public class InternalDoctorController {

    private final DoctorMapper doctorMapper;

    /**
     * 按登录账号查医生档案；不存在返回 null
     */
    @GetMapping("/by-account/{accountId}")
    public ResultData<DoctorDTO> getByAccount(@PathVariable Long accountId) {
        Doctor doctor = doctorMapper.selectOne(
                Wrappers.<Doctor>lambdaQuery().eq(Doctor::getAccountId, accountId).last("limit 1"));
        return ResultData.ok(toDTO(doctor));
    }

    private DoctorDTO toDTO(Doctor doctor) {
        if (doctor == null) {
            return null;
        }
        DoctorDTO dto = new DoctorDTO();
        dto.setId(doctor.getId());
        dto.setAccountId(doctor.getAccountId());
        dto.setHospitalId(doctor.getHospitalId());
        dto.setDeptId(doctor.getDeptId());
        dto.setDoctorCode(doctor.getDoctorCode());
        dto.setDoctorName(doctor.getDoctorName());
        dto.setTitleCode(doctor.getTitleCode());
        dto.setGender(doctor.getGender());
        dto.setAvatarUrl(doctor.getAvatarUrl());
        dto.setSpecialty(doctor.getSpecialty());
        dto.setIntro(doctor.getIntro());
        dto.setLicenseNo(doctor.getLicenseNo());
        dto.setLicenseUrl(doctor.getLicenseUrl());
        dto.setCertImages(doctor.getCertImages());
        dto.setRegFeeCent(doctor.getRegFeeCent());
        dto.setMaxDailyLimit(doctor.getMaxDailyLimit());
        dto.setAuditStatus(doctor.getAuditStatus());
        dto.setStatus(doctor.getStatus());
        dto.setSortNo(doctor.getSortNo());
        return dto;
    }
}
