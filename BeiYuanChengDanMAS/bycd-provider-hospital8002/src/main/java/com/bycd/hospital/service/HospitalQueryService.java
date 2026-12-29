package com.bycd.hospital.service;

import com.bycd.dto.DoctorDTO;
import com.bycd.hospital.vo.DepartmentVO;
import com.bycd.hospital.vo.HospitalVO;
import com.bycd.result.PageResult;

import java.util.List;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/9 11:45
 * @Description: 号源查询-分类查询（医院/科室/医生）
 */
public interface HospitalQueryService {

    /**
     * 医院列表：只返回审核通过且启用的医院
     */
    PageResult<HospitalVO> listHospitals(String keyword, long pageNum, long pageSize);

    /**
     * 医院下的科室树：只返回审核通过且启用的科室
     */
    List<DepartmentVO> listDepartments(Long hospitalId);

    /**
     * 医院/科室下的医生：调用医生服务，只返回审核通过且状态正常的医生
     */
    PageResult<DoctorDTO> listDoctors(Long hospitalId, Long deptId, String keyword, long pageNum, long pageSize);
}
