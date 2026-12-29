package com.bycd.hospital.service.impl;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bycd.apis.PlatformAuditApi;
import com.bycd.dto.AuditRecordDTO;
import com.bycd.exception.BusinessException;
import com.bycd.hospital.dto.AuditParam;
import com.bycd.hospital.dto.DepartmentManageQueryParam;
import com.bycd.hospital.dto.DepartmentSaveParam;
import com.bycd.hospital.entity.ApplyLog;
import com.bycd.hospital.entity.Department;
import com.bycd.hospital.mapper.ApplyLogMapper;
import com.bycd.hospital.mapper.DepartmentMapper;
import com.bycd.hospital.service.DepartmentManageService;
import com.bycd.hospital.support.ApplyStatus;
import com.bycd.hospital.support.ApplyTimelineAssembler;
import com.bycd.hospital.vo.ApplyTimelineVO;
import com.bycd.hospital.vo.DepartmentManageVO;
import com.bycd.result.PageResult;
import com.bycd.result.ReturnCodeEnum;
import com.bycd.util.ResultDataUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 科室管理实现。
 *
 * <p>状态机：草稿(3) → 待审核(0) → 通过(1) / 驳回(2)；驳回后可修改重提回 0。
 * 已通过的科室修改资料会重新进入待审核，审核期间居民端不可见（查询只认 audit_status=1）。</p>
 *
 * @author 贝利亚大王
 * @date 2026/11/18
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DepartmentManageServiceImpl implements DepartmentManageService {

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 100;

    private final DepartmentMapper departmentMapper;
    private final ApplyLogMapper applyLogMapper;
    private final PlatformAuditApi platformAuditApi;
    private final ApplyTimelineAssembler timelineAssembler;

    @Override
    public PageResult<DepartmentManageVO> page(Long hospitalId, DepartmentManageQueryParam param) {
        DepartmentManageQueryParam query =
                param == null ? new DepartmentManageQueryParam() : param;
        long current = query.getPageNum() == null || query.getPageNum() < 1 ? 1L : query.getPageNum();
        long size = query.getPageSize() == null || query.getPageSize() < 1
                ? DEFAULT_PAGE_SIZE : Math.min(query.getPageSize(), MAX_PAGE_SIZE);

        LambdaQueryWrapper<Department> wrapper = Wrappers.lambdaQuery();
        wrapper.eq(Department::getHospitalId, hospitalId)
                .eq(query.getAuditStatus() != null, Department::getAuditStatus, query.getAuditStatus())
                .eq(query.getStatus() != null, Department::getStatus, query.getStatus());
        String keyword = trimToNull(query.getKeyword());
        if (keyword != null) {
            wrapper.and(w -> w.like(Department::getDeptName, keyword)
                    .or()
                    .like(Department::getDeptCode, keyword));
        }
        wrapper.orderByAsc(Department::getSortNo).orderByAsc(Department::getId);

        Page<Department> page = departmentMapper.selectPage(new Page<>(current, size), wrapper);
        List<DepartmentManageVO> rows = page.getRecords().stream()
                .map(this::toVO)
                .collect(Collectors.toList());
        return PageResult.of(rows, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DepartmentManageVO create(Long hospitalId, DepartmentSaveParam param, Long accountId) {
        checkParent(hospitalId, param.getParentId(), null);
        checkDeptCodeUnique(hospitalId, param.getDeptCode(), null);

        boolean submit = Boolean.TRUE.equals(param.getSubmit());
        Department department = new Department();
        fillDepartment(department, param);
        department.setHospitalId(hospitalId);
        department.setAuditStatus(submit ? ApplyStatus.PENDING : ApplyStatus.DRAFT);
        department.setStatus(1);
        department.setSubmitCount(submit ? 1 : 0);
        department.setRejectCount(0);
        department.setLastSubmitAt(submit ? LocalDateTime.now() : null);
        department.setVersion(0);

        try {
            departmentMapper.insert(department);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ReturnCodeEnum.DEPARTMENT_CODE_DUPLICATED);
        }

        if (submit) {
            saveLog(department.getId(), accountId, ApplyStatus.ACTION_SUBMIT, param);
        }
        return toVO(department);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DepartmentManageVO update(Long hospitalId, Long deptId,
                                     DepartmentSaveParam param, Long accountId) {
        Department exist = requireDepartment(hospitalId, deptId);
        if (Objects.equals(exist.getAuditStatus(), ApplyStatus.PENDING)) {
            throw new BusinessException(ReturnCodeEnum.DEPARTMENT_STATUS_ERROR,
                    "科室正在审核中，不能修改");
        }
        checkParent(hospitalId, param.getParentId(), deptId);
        checkDeptCodeUnique(hospitalId, param.getDeptCode(), deptId);

        // 已通过的科室修改后强制重新审核；草稿/驳回可仅保存，也可带 submit=true 直接提交
        boolean submit = Boolean.TRUE.equals(param.getSubmit())
                || Objects.equals(exist.getAuditStatus(), ApplyStatus.APPROVED);
        int oldStatus = exist.getAuditStatus() == null ? ApplyStatus.DRAFT : exist.getAuditStatus();

        LambdaUpdateWrapper<Department> update = Wrappers.lambdaUpdate();
        update.eq(Department::getId, deptId)
                .eq(Department::getHospitalId, hospitalId)
                .eq(Department::getAuditStatus, oldStatus)
                .set(Department::getDeptCode, trim(param.getDeptCode()))
                .set(Department::getDeptName, trim(param.getDeptName()))
                .set(Department::getParentId, param.getParentId() == null ? 0L : param.getParentId())
                .set(Department::getStdDeptId, param.getStdDeptId())
                .set(Department::getIntro, trimToNull(param.getIntro()))
                .set(Department::getLocation, trimToNull(param.getLocation()))
                .set(Department::getPhone, trimToNull(param.getPhone()))
                .set(Department::getSortNo, param.getSortNo() == null ? 0 : param.getSortNo());
        if (submit) {
            update.set(Department::getAuditStatus, ApplyStatus.PENDING)
                    .set(Department::getLastSubmitAt, LocalDateTime.now())
                    .setSql("submit_count = submit_count + 1");
        }

        int rows;
        try {
            rows = departmentMapper.update(null, update);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ReturnCodeEnum.DEPARTMENT_CODE_DUPLICATED);
        }
        if (rows == 0) {
            throw new BusinessException(ReturnCodeEnum.DEPARTMENT_STATUS_ERROR,
                    "科室状态已变化，请刷新后重试");
        }

        if (submit) {
            int action = oldStatus == ApplyStatus.REJECTED
                    ? ApplyStatus.ACTION_RESUBMIT : ApplyStatus.ACTION_MODIFY;
            saveLog(deptId, accountId, action, param);
        }
        return toVO(departmentMapper.selectById(deptId));
    }

    @Override
    public DepartmentManageVO detail(Long hospitalId, Long deptId) {
        return toVO(requireDepartment(hospitalId, deptId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submit(Long hospitalId, Long deptId, Long accountId) {
        Department department = requireDepartment(hospitalId, deptId);
        int oldStatus = department.getAuditStatus() == null
                ? ApplyStatus.DRAFT : department.getAuditStatus();
        if (oldStatus != ApplyStatus.DRAFT && oldStatus != ApplyStatus.REJECTED) {
            throw new BusinessException(ReturnCodeEnum.DEPARTMENT_STATUS_ERROR,
                    "只有草稿或驳回的科室才能提交审核");
        }

        int rows = departmentMapper.update(null, Wrappers.<Department>lambdaUpdate()
                .eq(Department::getId, deptId)
                .eq(Department::getHospitalId, hospitalId)
                .eq(Department::getAuditStatus, oldStatus)
                .set(Department::getAuditStatus, ApplyStatus.PENDING)
                .set(Department::getLastSubmitAt, LocalDateTime.now())
                .setSql("submit_count = submit_count + 1"));
        if (rows == 0) {
            throw new BusinessException(ReturnCodeEnum.DEPARTMENT_STATUS_ERROR,
                    "科室状态已变化，请刷新后重试");
        }

        int action = oldStatus == ApplyStatus.REJECTED
                ? ApplyStatus.ACTION_RESUBMIT : ApplyStatus.ACTION_SUBMIT;
        saveLog(deptId, accountId, action, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long hospitalId, Long deptId, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "状态只能是 0（停用）或 1（启用）");
        }
        requireDepartment(hospitalId, deptId);
        departmentMapper.update(null, Wrappers.<Department>lambdaUpdate()
                .eq(Department::getId, deptId)
                .eq(Department::getHospitalId, hospitalId)
                .set(Department::getStatus, status));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long deptId, AuditParam param, Long auditorId) {
        Department department = departmentMapper.selectById(deptId);
        if (department == null) {
            throw new BusinessException(ReturnCodeEnum.DEPARTMENT_NOT_FOUND);
        }
        if (!Objects.equals(department.getAuditStatus(), ApplyStatus.PENDING)) {
            throw new BusinessException(ReturnCodeEnum.DEPARTMENT_STATUS_ERROR,
                    "该科室不是待审核状态，可能已被处理");
        }
        if (param == null || param.getAuditStatus() == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "审核结果不能为空");
        }
        String remark = trimToNull(param.getAuditRemark());
        if (param.getAuditStatus() == 2 && remark == null) {
            throw new BusinessException(ReturnCodeEnum.HOSPITAL_APPLY_REMARK_REQUIRED);
        }

        LambdaUpdateWrapper<Department> update = Wrappers.lambdaUpdate();
        update.eq(Department::getId, deptId)
                .eq(Department::getAuditStatus, ApplyStatus.PENDING)
                .set(Department::getAuditStatus, param.getAuditStatus())
                .set(Department::getAuditRemark, remark);
        if (param.getAuditStatus() == 1) {
            update.set(Department::getStatus, 1);
        } else {
            update.setSql("reject_count = reject_count + 1");
        }
        int rows = departmentMapper.update(null, update);
        if (rows == 0) {
            throw new BusinessException(ReturnCodeEnum.DEPARTMENT_STATUS_ERROR,
                    "该科室已被其他审核员处理，请刷新列表");
        }

        AuditRecordDTO record = new AuditRecordDTO();
        record.setBizType(ApplyStatus.BIZ_DEPARTMENT);
        record.setBizId(deptId);
        record.setAuditStatus(param.getAuditStatus());
        record.setAuditRemark(remark);
        record.setAuditorId(auditorId == null ? 0L : auditorId);
        record.setAuditorName("平台审核员");
        ResultDataUtils.getData(platformAuditApi.record(record));
    }

    @Override
    public List<ApplyTimelineVO> timeline(Long hospitalId, Long deptId) {
        requireDepartment(hospitalId, deptId);
        return timelineAssembler.build(ApplyStatus.BIZ_DEPARTMENT, deptId, "医院管理员");
    }

    // ==================== 内部方法 ====================

    private Department requireDepartment(Long hospitalId, Long deptId) {
        if (deptId == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "科室ID不能为空");
        }
        Department department = departmentMapper.selectById(deptId);
        if (department == null || !Objects.equals(department.getHospitalId(), hospitalId)) {
            throw new BusinessException(ReturnCodeEnum.DEPARTMENT_NOT_FOUND);
        }
        return department;
    }

    private void checkParent(Long hospitalId, Long parentId, Long selfId) {
        if (parentId == null || parentId == 0) {
            return;
        }
        if (Objects.equals(parentId, selfId)) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "上级科室不能是自己");
        }
        Department parent = departmentMapper.selectById(parentId);
        if (parent == null || !Objects.equals(parent.getHospitalId(), hospitalId)) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "上级科室不存在或不属于当前医院");
        }
    }

    private void checkDeptCodeUnique(Long hospitalId, String deptCode, Long excludeId) {
        Long count = departmentMapper.selectCount(Wrappers.<Department>lambdaQuery()
                .eq(Department::getHospitalId, hospitalId)
                .eq(Department::getDeptCode, trim(deptCode))
                .ne(excludeId != null, Department::getId, excludeId));
        if (count != null && count > 0) {
            throw new BusinessException(ReturnCodeEnum.DEPARTMENT_CODE_DUPLICATED);
        }
    }

    private void fillDepartment(Department department, DepartmentSaveParam param) {
        department.setDeptCode(trim(param.getDeptCode()));
        department.setDeptName(trim(param.getDeptName()));
        department.setParentId(param.getParentId() == null ? 0L : param.getParentId());
        department.setStdDeptId(param.getStdDeptId());
        department.setIntro(trimToNull(param.getIntro()));
        department.setLocation(trimToNull(param.getLocation()));
        department.setPhone(trimToNull(param.getPhone()));
        department.setSortNo(param.getSortNo() == null ? 0 : param.getSortNo());
    }

    private void saveLog(Long deptId, Long accountId, int action, Object snapshot) {
        ApplyLog log = new ApplyLog();
        log.setBizType(ApplyStatus.BIZ_DEPARTMENT);
        log.setBizId(deptId);
        log.setAccountId(accountId);
        log.setAction(action);
        log.setSnapshot(snapshot == null ? null : JSONUtil.toJsonStr(snapshot));
        log.setCreatedAt(LocalDateTime.now());
        applyLogMapper.insert(log);
    }

    private DepartmentManageVO toVO(Department department) {
        DepartmentManageVO vo = new DepartmentManageVO();
        vo.setId(department.getId());
        vo.setHospitalId(department.getHospitalId());
        vo.setParentId(department.getParentId());
        vo.setDeptCode(department.getDeptCode());
        vo.setDeptName(department.getDeptName());
        vo.setStdDeptId(department.getStdDeptId());
        vo.setIntro(department.getIntro());
        vo.setLocation(department.getLocation());
        vo.setPhone(department.getPhone());
        vo.setSortNo(department.getSortNo());
        vo.setAuditStatus(department.getAuditStatus());
        vo.setAuditStatusName(ApplyStatus.departmentLabel(department.getAuditStatus()));
        vo.setAuditRemark(department.getAuditRemark());
        vo.setStatus(department.getStatus());
        vo.setSubmitCount(department.getSubmitCount());
        vo.setRejectCount(department.getRejectCount());
        vo.setLastSubmitAt(department.getLastSubmitAt());
        vo.setCreatedAt(department.getCreatedAt());
        vo.setUpdatedAt(department.getUpdatedAt());

        Integer status = department.getAuditStatus();
        // 审核中不可改；草稿/驳回/已通过都可进入编辑（已通过修改后会自动重新提审）
        boolean canEdit = status == null || status != ApplyStatus.PENDING;
        vo.setCanEdit(canEdit);
        vo.setCanSubmit(status != null
                && (status == ApplyStatus.DRAFT || status == ApplyStatus.REJECTED));
        return vo;
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
