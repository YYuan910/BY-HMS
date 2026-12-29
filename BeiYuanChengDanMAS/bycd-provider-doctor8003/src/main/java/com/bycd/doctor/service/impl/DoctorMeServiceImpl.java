package com.bycd.doctor.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.bycd.doctor.dto.DoctorMeUpdateDto;
import com.bycd.doctor.entity.Doctor;
import com.bycd.doctor.mapper.DoctorMapper;
import com.bycd.doctor.service.DoctorMeService;
import com.bycd.doctor.support.DoctorDict;
import com.bycd.doctor.support.DoctorOrgNameResolver;
import com.bycd.dto.DoctorDTO;
import com.bycd.exception.BusinessException;
import com.bycd.result.ReturnCodeEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * @author Yuan
 * @desc 医生端个人资料实现
 * @date 2026/11/18 14:37
 */
@Service
@RequiredArgsConstructor
public class DoctorMeServiceImpl implements DoctorMeService {

    private final DoctorMapper doctorMapper;
    private final DoctorOrgNameResolver orgNameResolver;

    @Override
    public DoctorDTO me(Long accountId) {
        DoctorDTO dto = toDTO(requireDoctor(accountId));
        orgNameResolver.fill(java.util.List.of(dto));
        return dto;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DoctorDTO update(Long accountId, DoctorMeUpdateDto dto) {
        Doctor doctor = requireDoctor(accountId);
        if (dto == null) {
            return toDTO(doctor);
        }

        doctorMapper.update(null, Wrappers.<Doctor>lambdaUpdate()
                .eq(Doctor::getId, doctor.getId())
                .set(dto.getDoctorName() != null, Doctor::getDoctorName, trim(dto.getDoctorName()))
                .set(dto.getTitleCode() != null, Doctor::getTitleCode, trim(dto.getTitleCode()))
                .set(dto.getAvatarUrl() != null, Doctor::getAvatarUrl, trim(dto.getAvatarUrl()))
                .set(dto.getSpecialty() != null, Doctor::getSpecialty, trim(dto.getSpecialty()))
                .set(dto.getIntro() != null, Doctor::getIntro, trim(dto.getIntro()))
                .set(dto.getLicenseNo() != null, Doctor::getLicenseNo, trim(dto.getLicenseNo()))
                .set(dto.getLicenseUrl() != null, Doctor::getLicenseUrl, trim(dto.getLicenseUrl()))
                .set(dto.getCertImages() != null, Doctor::getCertImages, trim(dto.getCertImages())));

        DoctorDTO doctorDto = toDTO(doctorMapper.selectById(doctor.getId()));
        orgNameResolver.fill(java.util.List.of(doctorDto));
        return doctorDto;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitAudit(Long accountId) {
        Doctor doctor = requireDoctor(accountId);
        doctorMapper.update(null, Wrappers.<Doctor>lambdaUpdate()
                .eq(Doctor::getId, doctor.getId())
                .set(Doctor::getAuditStatus, 0)
                .set(Doctor::getAuditRemark, null)
                .set(Doctor::getStatus, 1));
    }

    private Doctor requireDoctor(Long accountId) {
        if (accountId == null) {
            throw new BusinessException(ReturnCodeEnum.RC403);
        }
        Doctor doctor = doctorMapper.selectOne(
                Wrappers.<Doctor>lambdaQuery().eq(Doctor::getAccountId, accountId).last("limit 1"));
        if (doctor == null) {
            throw new BusinessException(ReturnCodeEnum.USER_NOT_FOUND, "医生档案不存在，请联系医院管理员");
        }
        return doctor;
    }

    private String trim(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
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
        dto.setTitleName(DoctorDict.titleName(doctor.getTitleCode()));
        dto.setGender(doctor.getGender());
        dto.setGenderName(DoctorDict.genderName(doctor.getGender()));
        dto.setAvatarUrl(doctor.getAvatarUrl());
        dto.setSpecialty(doctor.getSpecialty());
        dto.setIntro(doctor.getIntro());
        dto.setLicenseNo(doctor.getLicenseNo());
        dto.setLicenseUrl(doctor.getLicenseUrl());
        dto.setCertImages(doctor.getCertImages());
        dto.setRegFeeCent(doctor.getRegFeeCent());
        dto.setMaxDailyLimit(doctor.getMaxDailyLimit());
        dto.setAuditStatus(doctor.getAuditStatus());
        dto.setAuditRemark(doctor.getAuditRemark());
        dto.setAuditStatusName(DoctorDict.auditStatusName(doctor.getAuditStatus()));
        dto.setStatus(doctor.getStatus());
        dto.setStatusName(DoctorDict.statusName(doctor.getStatus()));
        dto.setSortNo(doctor.getSortNo());
        dto.setCreatedAt(doctor.getCreatedAt());
        dto.setUpdatedAt(doctor.getUpdatedAt());
        return dto;
    }
}
