package com.bycd.hospital.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bycd.apis.DoctorFeignApi;
import com.bycd.dto.DoctorDTO;
import com.bycd.dto.DoctorQueryParam;
import com.bycd.exception.BusinessException;
import com.bycd.hospital.entity.Department;
import com.bycd.hospital.entity.Hospital;
import com.bycd.hospital.mapper.DepartmentMapper;
import com.bycd.hospital.mapper.HospitalMapper;
import com.bycd.hospital.service.HospitalQueryService;
import com.bycd.hospital.support.QueryDict;
import com.bycd.hospital.vo.DepartmentVO;
import com.bycd.hospital.vo.HospitalVO;
import com.bycd.result.PageResult;
import com.bycd.result.ReturnCodeEnum;
import com.bycd.util.ResultDataUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/9 11:46
 * @Description: 分类查询实现：医院 -> 科室 -> 医生。
 */
@Service
@RequiredArgsConstructor
public class HospitalQueryServiceImpl implements HospitalQueryService {

    private static final int DEFAULT_HOSPITAL_PAGE_SIZE = 20;
    private static final int DEFAULT_DOCTOR_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 100;

    private final HospitalMapper hospitalMapper;
    private final DepartmentMapper departmentMapper;
    private final DoctorFeignApi doctorFeignApi;

    @Override
    public PageResult<HospitalVO> listHospitals(String keyword, long pageNum, long pageSize) {
        long current = pageNum < 1 ? 1L : pageNum;
        long size = pageSize < 1 ? DEFAULT_HOSPITAL_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);
        String keywordValue = trimToNull(keyword);

        LambdaQueryWrapper<Hospital> wrapper = Wrappers.lambdaQuery();
        wrapper.eq(Hospital::getStatus, 1)
                .eq(Hospital::getAuditStatus, 1);
        if (keywordValue != null) {
            wrapper.and(w -> w.like(Hospital::getName, keywordValue)
                    .or()
                    .like(Hospital::getShortName, keywordValue));
        }
        wrapper.orderByDesc(Hospital::getSortNo).orderByAsc(Hospital::getId);

        Page<Hospital> page = hospitalMapper.selectPage(new Page<>(current, size), wrapper);
        List<HospitalVO> records = page.getRecords().stream()
                .map(this::toHospitalVO)
                .collect(Collectors.toList());
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public List<DepartmentVO> listDepartments(Long hospitalId) {
        requireHospital(hospitalId);

        List<Department> departments = departmentMapper.selectList(Wrappers.<Department>lambdaQuery()
                .eq(Department::getHospitalId, hospitalId)
                .eq(Department::getStatus, 1)
                .eq(Department::getAuditStatus, 1)
                .orderByAsc(Department::getSortNo)
                .orderByAsc(Department::getId));

        Map<Long, DepartmentVO> voMap = new LinkedHashMap<>();
        for (Department department : departments) {
            voMap.put(department.getId(), toDepartmentVO(department));
        }

        List<DepartmentVO> roots = new ArrayList<>();
        for (DepartmentVO vo : voMap.values()) {
            DepartmentVO parent = vo.getParentId() == null ? null : voMap.get(vo.getParentId());
            // 父科室不存在或数据异常（自己指向自己）时，当作根节点，避免整棵树丢失
            if (parent == null || Objects.equals(parent.getId(), vo.getId())) {
                roots.add(vo);
            } else {
                parent.getChildren().add(vo);
            }
        }
        return roots;
    }

    @Override
    public PageResult<DoctorDTO> listDoctors(Long hospitalId, Long deptId, String keyword,
                                             long pageNum, long pageSize) {
        requireHospital(hospitalId);
        if (deptId != null) {
            Department department = departmentMapper.selectById(deptId);
            if (department == null
                    || !Objects.equals(department.getHospitalId(), hospitalId)
                    || !Objects.equals(department.getStatus(), 1)
                    || !Objects.equals(department.getAuditStatus(), 1)) {
                throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "科室不存在或不属于该医院");
            }
        }

        long current = pageNum < 1 ? 1L : pageNum;
        long size = pageSize < 1 ? DEFAULT_DOCTOR_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);

        DoctorQueryParam param = new DoctorQueryParam();
        param.setHospitalId(hospitalId);
        param.setDeptId(deptId);
        param.setKeyword(trimToNull(keyword));
        param.setPageNum(current);
        param.setPageSize(size);

        PageResult<DoctorDTO> result = ResultDataUtils.getData(doctorFeignApi.search(param));
        if (result == null) {
            return PageResult.empty(current, size);
        }
        return result;
    }

    /**
     * 校验医院存在、审核通过且启用
     */
    private Hospital requireHospital(Long hospitalId) {
        if (hospitalId == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "医院ID不能为空");
        }
        Hospital hospital = hospitalMapper.selectById(hospitalId);
        if (hospital == null
                || !Objects.equals(hospital.getStatus(), 1)
                || !Objects.equals(hospital.getAuditStatus(), 1)) {
            throw new BusinessException(ReturnCodeEnum.HOSPITAL_NOT_FOUND);
        }
        return hospital;
    }

    private HospitalVO toHospitalVO(Hospital hospital) {
        HospitalVO vo = new HospitalVO();
        vo.setId(hospital.getId());
        vo.setHospitalCode(hospital.getHospitalCode());
        vo.setName(hospital.getName());
        vo.setShortName(hospital.getShortName());
        vo.setLevelCode(hospital.getLevelCode());
        vo.setLevelName(QueryDict.hospitalLevelName(hospital.getLevelCode()));
        vo.setCategoryCode(hospital.getCategoryCode());
        vo.setCategoryName(QueryDict.hospitalCategoryName(hospital.getCategoryCode()));
        vo.setAddress(hospital.getAddress());
        vo.setContactPhone(hospital.getContactPhone());
        vo.setIntro(hospital.getIntro());
        vo.setStatus(hospital.getStatus());
        return vo;
    }

    private DepartmentVO toDepartmentVO(Department department) {
        DepartmentVO vo = new DepartmentVO();
        vo.setId(department.getId());
        vo.setHospitalId(department.getHospitalId());
        vo.setParentId(department.getParentId());
        vo.setDeptCode(department.getDeptCode());
        vo.setDeptName(department.getDeptName());
        vo.setLocation(department.getLocation());
        vo.setPhone(department.getPhone());
        vo.setSortNo(department.getSortNo());
        return vo;
    }

    private String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }
}
