package com.bycd.doctor.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bycd.doctor.dto.DoctorAuditParam;
import com.bycd.doctor.dto.DoctorCreateParam;
import com.bycd.doctor.dto.DoctorManageQueryParam;
import com.bycd.doctor.dto.DoctorUpdateParam;
import com.bycd.doctor.entity.Doctor;
import com.bycd.doctor.mapper.DoctorMapper;
import com.bycd.doctor.service.DoctorService;
import com.bycd.doctor.support.DoctorDict;
import com.bycd.doctor.support.DoctorOrgNameResolver;
import com.bycd.dto.DoctorDTO;
import com.bycd.dto.DoctorQueryParam;
import com.bycd.exception.BusinessException;
import com.bycd.result.PageResult;
import com.bycd.result.ReturnCodeEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/9 11:32
 * @Description: 医生档案服务实现。
 *
 * <p>职责：</p>
 * <ol>
 *     <li>患者端查询：只返回审核通过（audit_status=1）且状态正常（status=1）的医生；</li>
 *     <li>管理端查询：可查待审核、驳回、停用数据；</li>
 *     <li>档案生命周期：新增、修改、启停用、资质审核、逻辑删除。</li>
 * </ol>
 */
@Service
@RequiredArgsConstructor
public class DoctorServiceImpl implements DoctorService {

    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 100;

    private final DoctorMapper doctorMapper;
    private final DoctorOrgNameResolver orgNameResolver;

    @Override
    public PageResult<DoctorDTO> searchDoctors(DoctorQueryParam param) {
        DoctorQueryParam query = param == null ? new DoctorQueryParam() : param;
        long pageNum = normalizePageNum(query.getPageNum());
        long pageSize = normalizePageSize(query.getPageSize());

        String keyword = trimToNull(query.getKeyword());
        String specialty = trimToNull(query.getSpecialty());
        String titleCode = trimToNull(query.getTitleCode());

        LambdaQueryWrapper<Doctor> wrapper = Wrappers.lambdaQuery();
        wrapper.eq(Doctor::getStatus, 1)
                .eq(Doctor::getAuditStatus, 1)
                .eq(query.getHospitalId() != null, Doctor::getHospitalId, query.getHospitalId())
                .eq(query.getDeptId() != null, Doctor::getDeptId, query.getDeptId())
                .eq(titleCode != null, Doctor::getTitleCode, titleCode)
                .like(specialty != null, Doctor::getSpecialty, specialty);

        // 关键字同时匹配医生姓名和擅长疾病；用 and(...) 包起来，避免 OR 影响前面的过滤条件
        if (keyword != null) {
            wrapper.and(w -> w.like(Doctor::getDoctorName, keyword)
                    .or()
                    .like(Doctor::getSpecialty, keyword));
        }

        wrapper.orderByDesc(Doctor::getSortNo).orderByAsc(Doctor::getId);

        Page<Doctor> page = doctorMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        List<DoctorDTO> records = page.getRecords().stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
        orgNameResolver.fill(records);
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public PageResult<DoctorDTO> manageDoctors(DoctorManageQueryParam param) {
        DoctorManageQueryParam query = param == null ? new DoctorManageQueryParam() : param;
        long pageNum = normalizePageNum(query.getPageNum());
        long pageSize = normalizePageSize(query.getPageSize());
        String keyword = trimToNull(query.getKeyword());
        String titleCode = trimToNull(query.getTitleCode());

        LambdaQueryWrapper<Doctor> wrapper = Wrappers.lambdaQuery();
        wrapper.eq(query.getHospitalId() != null, Doctor::getHospitalId, query.getHospitalId())
                .eq(query.getDeptId() != null, Doctor::getDeptId, query.getDeptId())
                .eq(titleCode != null, Doctor::getTitleCode, titleCode)
                .eq(query.getAuditStatus() != null, Doctor::getAuditStatus, query.getAuditStatus())
                .eq(query.getStatus() != null, Doctor::getStatus, query.getStatus());

        if (keyword != null) {
            wrapper.and(w -> w.like(Doctor::getDoctorName, keyword)
                    .or()
                    .like(Doctor::getDoctorCode, keyword)
                    .or()
                    .like(Doctor::getSpecialty, keyword));
        }
        wrapper.orderByDesc(Doctor::getSortNo).orderByDesc(Doctor::getId);

        Page<Doctor> page = doctorMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        List<DoctorDTO> records = page.getRecords().stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
        orgNameResolver.fill(records);
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public DoctorDTO getDoctorById(Long doctorId) {
        DoctorDTO dto = toDTO(getExistingDoctor(doctorId));
        orgNameResolver.fill(List.of(dto));
        return dto;
    }

    @Override
    public List<DoctorDTO> listDoctorsByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> distinctIds = ids.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (distinctIds.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, Doctor> doctorMap = doctorMapper.selectBatchIds(distinctIds).stream()
                .collect(Collectors.toMap(Doctor::getId, Function.identity(), (left, right) -> left));
        List<DoctorDTO> result = distinctIds.stream()
                .map(doctorMap::get)
                .filter(Objects::nonNull)
                .map(this::toDTO)
                .collect(Collectors.toList());
        orgNameResolver.fill(result);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DoctorDTO createDoctor(DoctorCreateParam param) {
        if (param == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "医生档案不能为空");
        }
        Long hospitalId = requirePositive(param.getHospitalId(), "医院ID不能为空");
        Long deptId = requirePositive(param.getDeptId(), "科室ID不能为空");
        String doctorCode = requireText(param.getDoctorCode(), "医生工号不能为空");
        String doctorName = requireText(param.getDoctorName(), "医生姓名不能为空");
        String titleCode = requireText(param.getTitleCode(), "职称不能为空");
        Long accountId = normalizeAccountId(param.getAccountId());

        checkDoctorCodeUnique(hospitalId, doctorCode, null);
        checkAccountIdUnique(accountId, null);

        Doctor doctor = new Doctor();
        doctor.setHospitalId(hospitalId);
        doctor.setDeptId(deptId);
        doctor.setDoctorCode(doctorCode);
        doctor.setDoctorName(doctorName);
        doctor.setTitleCode(titleCode);
        doctor.setGender(param.getGender() == null ? 0 : param.getGender());
        doctor.setAvatarUrl(trimToNull(param.getAvatarUrl()));
        doctor.setSpecialty(trimToNull(param.getSpecialty()));
        doctor.setIntro(trimToNull(param.getIntro()));
        doctor.setLicenseNo(trimToNull(param.getLicenseNo()));
        doctor.setLicenseUrl(trimToNull(param.getLicenseUrl()));
        doctor.setCertImages(trimToNull(param.getCertImages()));
        doctor.setRegFeeCent(param.getRegFeeCent() == null ? 0 : param.getRegFeeCent());
        doctor.setMaxDailyLimit(param.getMaxDailyLimit() == null ? 0 : param.getMaxDailyLimit());
        doctor.setAccountId(accountId);
        doctor.setSortNo(param.getSortNo() == null ? 0 : param.getSortNo());
        // 新增后必须经过资质审核，不能由前端直接置为通过
        doctor.setAuditStatus(0);
        doctor.setStatus(1);

        try {
            doctorMapper.insert(doctor);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "医生工号或关联账号已存在");
        }
        return toDTO(doctorMapper.selectById(doctor.getId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DoctorDTO updateDoctor(Long doctorId, DoctorUpdateParam param) {
        Doctor existing = getExistingDoctor(doctorId);
        if (param == null || !hasProfileChange(param)) {
            return toDTO(existing);
        }
        if (param.getHospitalId() != null) {
            requirePositive(param.getHospitalId(), "医院ID不能为空");
        }
        if (param.getDeptId() != null) {
            requirePositive(param.getDeptId(), "科室ID不能为空");
        }

        String doctorCode = param.getDoctorCode() == null
                ? existing.getDoctorCode()
                : requireText(param.getDoctorCode(), "医生工号不能为空");
        Long hospitalId = param.getHospitalId() == null ? existing.getHospitalId() : param.getHospitalId();
        if (param.getDoctorCode() != null || param.getHospitalId() != null) {
            checkDoctorCodeUnique(hospitalId, doctorCode, doctorId);
        }

        Long accountId = existing.getAccountId();
        if (param.getAccountId() != null) {
            accountId = normalizeAccountId(param.getAccountId());
            checkAccountIdUnique(accountId, doctorId);
        }

        LambdaUpdateWrapper<Doctor> update = Wrappers.lambdaUpdate();
        update.eq(Doctor::getId, doctorId);
        update.set(param.getHospitalId() != null, Doctor::getHospitalId, hospitalId);
        update.set(param.getDeptId() != null, Doctor::getDeptId, param.getDeptId());
        update.set(param.getDoctorCode() != null, Doctor::getDoctorCode, doctorCode);
        update.set(param.getDoctorName() != null, Doctor::getDoctorName,
                param.getDoctorName() == null ? null : requireText(param.getDoctorName(), "医生姓名不能为空"));
        update.set(param.getTitleCode() != null, Doctor::getTitleCode, param.getTitleCode());
        update.set(param.getGender() != null, Doctor::getGender, param.getGender());
        update.set(param.getAvatarUrl() != null, Doctor::getAvatarUrl, trimToNull(param.getAvatarUrl()));
        update.set(param.getSpecialty() != null, Doctor::getSpecialty, trimToNull(param.getSpecialty()));
        update.set(param.getIntro() != null, Doctor::getIntro, trimToNull(param.getIntro()));
        update.set(param.getLicenseNo() != null, Doctor::getLicenseNo, trimToNull(param.getLicenseNo()));
        update.set(param.getLicenseUrl() != null, Doctor::getLicenseUrl, trimToNull(param.getLicenseUrl()));
        update.set(param.getCertImages() != null, Doctor::getCertImages, trimToNull(param.getCertImages()));
        update.set(param.getRegFeeCent() != null, Doctor::getRegFeeCent, param.getRegFeeCent());
        update.set(param.getMaxDailyLimit() != null, Doctor::getMaxDailyLimit, param.getMaxDailyLimit());
        update.set(param.getAccountId() != null, Doctor::getAccountId, accountId);
        update.set(param.getSortNo() != null, Doctor::getSortNo, param.getSortNo());

        try {
            doctorMapper.update(null, update);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "医生工号或关联账号已存在");
        }
        return toDTO(doctorMapper.selectById(doctorId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DoctorDTO updateDoctorStatus(Long doctorId, Integer status) {
        Doctor existing = getExistingDoctor(doctorId);
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "状态只能是0（停用）或1（正常）");
        }
        if (Objects.equals(existing.getStatus(), status)) {
            return toDTO(existing);
        }
        LambdaUpdateWrapper<Doctor> update = Wrappers.lambdaUpdate();
        update.eq(Doctor::getId, doctorId).set(Doctor::getStatus, status);
        doctorMapper.update(null, update);
        return toDTO(doctorMapper.selectById(doctorId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DoctorDTO auditDoctor(Long doctorId, DoctorAuditParam param) {
        getExistingDoctor(doctorId);
        if (param == null || param.getAuditStatus() == null
                || (param.getAuditStatus() != 1 && param.getAuditStatus() != 2)) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "审核结果只能是1（通过）或2（驳回）");
        }
        String remark = trimToNull(param.getAuditRemark());
        if (param.getAuditStatus() == 2 && remark == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "审核驳回时必须填写审核意见");
        }

        LambdaUpdateWrapper<Doctor> update = Wrappers.lambdaUpdate();
        update.eq(Doctor::getId, doctorId)
                .set(Doctor::getAuditStatus, param.getAuditStatus())
                // 通过时清空历史驳回意见；驳回时写入本次意见
                .set(Doctor::getAuditRemark, remark);
        doctorMapper.update(null, update);
        return toDTO(doctorMapper.selectById(doctorId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeDoctor(Long doctorId) {
        getExistingDoctor(doctorId);
        LambdaUpdateWrapper<Doctor> update = Wrappers.lambdaUpdate();
        update.eq(Doctor::getId, doctorId).set(Doctor::getStatus, 0);
        doctorMapper.update(null, update);
    }

    /**
     * 查询必须存在的医生，统一抛 5102
     */
    private Doctor getExistingDoctor(Long doctorId) {
        if (doctorId == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "医生ID不能为空");
        }
        Doctor doctor = doctorMapper.selectById(doctorId);
        if (doctor == null) {
            throw new BusinessException(ReturnCodeEnum.DOCTOR_NOT_FOUND);
        }
        return doctor;
    }

    /**
     * 医生工号在同一医院内唯一
     */
    private void checkDoctorCodeUnique(Long hospitalId, String doctorCode, Long excludeId) {
        Long count = doctorMapper.selectCount(Wrappers.<Doctor>lambdaQuery()
                .eq(Doctor::getHospitalId, hospitalId)
                .eq(Doctor::getDoctorCode, doctorCode)
                .ne(excludeId != null, Doctor::getId, excludeId));
        if (count != null && count > 0) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR,
                    "该医院下医生工号已存在：" + doctorCode);
        }
    }

    /**
     * 一个登录账号只能绑定一个医生，account_id 为 NULL 时不校验
     */
    private void checkAccountIdUnique(Long accountId, Long excludeId) {
        if (accountId == null) {
            return;
        }
        Long count = doctorMapper.selectCount(Wrappers.<Doctor>lambdaQuery()
                .eq(Doctor::getAccountId, accountId)
                .ne(excludeId != null, Doctor::getId, excludeId));
        if (count != null && count > 0) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "该登录账号已绑定其他医生");
        }
    }

    private boolean hasProfileChange(DoctorUpdateParam param) {
        return param.getHospitalId() != null
                || param.getDeptId() != null
                || param.getDoctorCode() != null
                || param.getDoctorName() != null
                || param.getTitleCode() != null
                || param.getGender() != null
                || param.getAvatarUrl() != null
                || param.getSpecialty() != null
                || param.getIntro() != null
                || param.getRegFeeCent() != null
                || param.getMaxDailyLimit() != null
                || param.getAccountId() != null
                || param.getSortNo() != null;
    }

    private DoctorDTO toDTO(Doctor doctor) {
        if (doctor == null) {
            return null;
        }
        DoctorDTO dto = BeanUtil.copyProperties(doctor, DoctorDTO.class);
        dto.setTitleName(DoctorDict.titleName(doctor.getTitleCode()));
        dto.setGenderName(DoctorDict.genderName(doctor.getGender()));
        dto.setAuditStatusName(DoctorDict.auditStatusName(doctor.getAuditStatus()));
        dto.setStatusName(DoctorDict.statusName(doctor.getStatus()));
        return dto;
    }

    private long normalizePageNum(Long pageNum) {
        return pageNum == null || pageNum < 1 ? 1L : pageNum;
    }

    private long normalizePageSize(Long pageSize) {
        if (pageSize == null || pageSize < 1) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(pageSize, MAX_PAGE_SIZE);
    }

    private Long requirePositive(Long value, String message) {
        if (value == null || value < 1) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, message);
        }
        return value;
    }

    private String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, message);
        }
        return value.trim();
    }

    private Long normalizeAccountId(Long accountId) {
        return accountId == null || accountId < 1 ? null : accountId;
    }

    private String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }
}
