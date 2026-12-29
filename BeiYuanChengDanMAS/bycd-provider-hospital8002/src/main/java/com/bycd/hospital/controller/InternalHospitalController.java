package com.bycd.hospital.controller;

import com.bycd.dto.DepartmentDTO;
import com.bycd.dto.HospitalDTO;
import com.bycd.hospital.entity.Department;
import com.bycd.hospital.entity.Hospital;
import com.bycd.hospital.mapper.DepartmentMapper;
import com.bycd.hospital.mapper.HospitalMapper;
import com.bycd.result.ResultData;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * @author 贝利亚大王
 * @desc 医院/科室内部查询，只给其它服务（预约、报告）调用。
 *
 * <p>路径 {@code /internal/**} 不在网关路由里，公网访问不到。</p>
 *
 * <p>列表与详情场景都要把 ID 翻译成名称，逐条调用会退化成 N+1，
 * 所以同时提供单个查询与批量查询。</p>
 *
 * @date 2026/11/15 21:28
 */
@RestController
@RequestMapping("/internal")
@RequiredArgsConstructor
public class InternalHospitalController {

    /** 一次批量查询允许的最大 ID 数，防止 URL 过长 */
    private static final int MAX_BATCH_SIZE = 200;

    private final HospitalMapper hospitalMapper;
    private final DepartmentMapper departmentMapper;

    @GetMapping("/hospital/{hospitalId}")
    public ResultData<HospitalDTO> getHospital(@PathVariable Long hospitalId) {
        return ResultData.ok(toHospitalDTO(hospitalMapper.selectById(hospitalId)));
    }

    /**
     * 批量查医院；不存在的 ID 直接跳过，由调用方降级展示
     */
    @GetMapping("/hospital/batch")
    public ResultData<List<HospitalDTO>> listHospitals(@RequestParam("ids") List<Long> ids) {
        List<Long> validIds = normalizeIds(ids);
        if (validIds.isEmpty()) {
            return ResultData.ok(Collections.emptyList());
        }
        List<Hospital> hospitals = hospitalMapper.selectBatchIds(validIds);
        return ResultData.ok(hospitals.stream().map(this::toHospitalDTO).toList());
    }

    @GetMapping("/dept/{deptId}")
    public ResultData<DepartmentDTO> getDepartment(@PathVariable Long deptId) {
        return ResultData.ok(toDepartmentDTO(departmentMapper.selectById(deptId)));
    }

    /**
     * 批量查科室；不存在的 ID 直接跳过
     */
    @GetMapping("/dept/batch")
    public ResultData<List<DepartmentDTO>> listDepartments(@RequestParam("ids") List<Long> ids) {
        List<Long> validIds = normalizeIds(ids);
        if (validIds.isEmpty()) {
            return ResultData.ok(Collections.emptyList());
        }
        List<Department> departments = departmentMapper.selectBatchIds(validIds);
        return ResultData.ok(departments.stream().map(this::toDepartmentDTO).toList());
    }

    /**
     * 去掉 null、去重、限制批量上限；空集合直接返回，避免拼出非法 SQL
     */
    private List<Long> normalizeIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyList();
        }
        return ids.stream()
                .filter(Objects::nonNull)
                .distinct()
                .limit(MAX_BATCH_SIZE)
                .toList();
    }

    private HospitalDTO toHospitalDTO(Hospital hospital) {
        if (hospital == null) {
            return null;
        }
        HospitalDTO dto = new HospitalDTO();
        dto.setId(hospital.getId());
        dto.setName(hospital.getName());
        dto.setLevel(hospital.getLevelCode());
        dto.setAddress(hospital.getAddress());
        dto.setPhone(hospital.getContactPhone());
        dto.setStatus(hospital.getStatus());
        return dto;
    }

    private DepartmentDTO toDepartmentDTO(Department department) {
        if (department == null) {
            return null;
        }
        DepartmentDTO dto = new DepartmentDTO();
        dto.setId(department.getId());
        dto.setHospitalId(department.getHospitalId());
        dto.setParentId(department.getParentId());
        dto.setDeptCode(department.getDeptCode());
        dto.setDeptName(department.getDeptName());
        dto.setLocation(department.getLocation());
        dto.setPhone(department.getPhone());
        dto.setStatus(department.getStatus());
        return dto;
    }
}
