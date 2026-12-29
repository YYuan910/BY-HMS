package com.bycd.doctor.service;

import com.bycd.doctor.dto.DoctorAuditParam;
import com.bycd.doctor.dto.DoctorCreateParam;
import com.bycd.doctor.dto.DoctorManageQueryParam;
import com.bycd.doctor.dto.DoctorUpdateParam;
import com.bycd.dto.DoctorDTO;
import com.bycd.dto.DoctorQueryParam;
import com.bycd.result.PageResult;

import java.util.List;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/9 11:27
 * @Description: 医生档案服务。
 *
 * <p>对外查询只返回“审核通过 + 正常”的医生；管理端查询可查全部状态。</p>
 */
public interface DoctorService {

    /**
     * 患者端/医院端分页查询医生：只返回审核通过且状态正常的医生
     */
    PageResult<DoctorDTO> searchDoctors(DoctorQueryParam param);

    /**
     * 管理端分页查询医生：可查待审核、驳回、停用的数据
     */
    PageResult<DoctorDTO> manageDoctors(DoctorManageQueryParam param);

    /**
     * 查询医生详情（不过滤审核/启用状态，供内部服务补全姓名等资料）
     */
    DoctorDTO getDoctorById(Long doctorId);

    /**
     * 按ID批量查询医生，返回顺序与入参一致
     */
    List<DoctorDTO> listDoctorsByIds(List<Long> ids);

    /**
     * 新增医生档案：默认待审核、正常状态
     */
    DoctorDTO createDoctor(DoctorCreateParam param);

    /**
     * 修改医生档案：只更新非空字段，审核/启用状态不在这里改
     */
    DoctorDTO updateDoctor(Long doctorId, DoctorUpdateParam param);

    /**
     * 启用/停用医生
     */
    DoctorDTO updateDoctorStatus(Long doctorId, Integer status);

    /**
     * 资质审核：通过或驳回
     */
    DoctorDTO auditDoctor(Long doctorId, DoctorAuditParam param);

    /**
     * 逻辑删除医生：把 status 置为 0，保留历史排班/预约关联
     */
    void removeDoctor(Long doctorId);
}
