package com.bycd.doctor.support;

import com.bycd.apis.HospitalQueryFeignApi;
import com.bycd.dto.DepartmentDTO;
import com.bycd.dto.DoctorDTO;
import com.bycd.dto.HospitalDTO;
import com.bycd.util.ResultDataUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 批量补全医生档案的医院名称、科室名称
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DoctorOrgNameResolver {

    private final HospitalQueryFeignApi hospitalQueryFeignApi;

    public void fill(List<DoctorDTO> doctors) {
        if (doctors == null || doctors.isEmpty()) {
            return;
        }
        try {
            List<Long> hospitalIds = doctors.stream().map(DoctorDTO::getHospitalId)
                    .filter(Objects::nonNull).distinct().toList();
            List<Long> deptIds = doctors.stream().map(DoctorDTO::getDeptId)
                    .filter(Objects::nonNull).distinct().toList();

            Map<Long, String> hospitalNames = new HashMap<>();
            if (!hospitalIds.isEmpty()) {
                List<HospitalDTO> hospitals = ResultDataUtils.getData(
                        hospitalQueryFeignApi.listHospitals(hospitalIds));
                if (hospitals != null) {
                    hospitals.forEach(h -> hospitalNames.put(h.getId(), h.getName()));
                }
            }
            Map<Long, String> deptNames = new HashMap<>();
            if (!deptIds.isEmpty()) {
                List<DepartmentDTO> depts = ResultDataUtils.getData(
                        hospitalQueryFeignApi.listDepartments(deptIds));
                if (depts != null) {
                    depts.forEach(d -> deptNames.put(d.getId(), d.getDeptName()));
                }
            }
            for (DoctorDTO dto : doctors) {
                if (dto.getHospitalId() != null) {
                    dto.setHospitalName(hospitalNames.get(dto.getHospitalId()));
                }
                if (dto.getDeptId() != null) {
                    dto.setDeptName(deptNames.get(dto.getDeptId()));
                }
            }
        } catch (Exception e) {
            log.warn("补全医生医院/科室名称失败：{}", e.getMessage());
        }
    }
}
