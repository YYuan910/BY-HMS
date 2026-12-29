package com.bycd.hospital.service;

import com.bycd.hospital.dto.AuditParam;
import com.bycd.hospital.dto.DepartmentManageQueryParam;
import com.bycd.hospital.dto.DepartmentSaveParam;
import com.bycd.hospital.vo.ApplyTimelineVO;
import com.bycd.hospital.vo.DepartmentManageVO;
import com.bycd.result.PageResult;

import java.util.List;

/**
 * 科室管理服务（医院端维护 + 平台端审核）。
 *
 * @author 贝利亚大王
 * @date 2026/11/18
 */
public interface DepartmentManageService {

    PageResult<DepartmentManageVO> page(Long hospitalId, DepartmentManageQueryParam query);

    /**
     * 新增科室：submit=true 直接提审，否则存草稿
     */
    DepartmentManageVO create(Long hospitalId, DepartmentSaveParam param, Long accountId);

    /**
     * 修改科室资料；已通过的科室修改后自动重新进入审核
     */
    DepartmentManageVO update(Long hospitalId, Long deptId, DepartmentSaveParam param, Long accountId);

    DepartmentManageVO detail(Long hospitalId, Long deptId);

    /**
     * 草稿/驳回 → 待审核
     */
    void submit(Long hospitalId, Long deptId, Long accountId);

    /**
     * 启用/停用
     */
    void updateStatus(Long hospitalId, Long deptId, Integer status);

    /**
     * 平台端：审核通过 / 驳回
     */
    void audit(Long deptId, AuditParam param, Long auditorId);

    /**
     * 科室审核时间线
     */
    List<ApplyTimelineVO> timeline(Long hospitalId, Long deptId);
}
