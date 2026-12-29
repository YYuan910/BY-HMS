package com.bycd.hospital.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bycd.apis.DoctorFeignApi;
import com.bycd.apis.MessageInternalFeignApi;
import com.bycd.dto.DoctorDTO;
import com.bycd.dto.DoctorQueryParam;
import com.bycd.exception.BusinessException;
import com.bycd.hospital.dto.DoctorStopApplyQueryParam;
import com.bycd.hospital.dto.DoctorStopApplySubmitParam;
import com.bycd.hospital.entity.Department;
import com.bycd.hospital.entity.Schedule;
import com.bycd.hospital.entity.ScheduleStopApply;
import com.bycd.hospital.mapper.DepartmentMapper;
import com.bycd.hospital.mapper.ScheduleMapper;
import com.bycd.hospital.mapper.ScheduleStopApplyMapper;
import com.bycd.hospital.service.DoctorStopApplyService;
import com.bycd.hospital.support.DoctorIdentityResolver;
import com.bycd.hospital.support.QueryDict;
import com.bycd.hospital.vo.DoctorStopApplyVO;
import com.bycd.hospital.vo.ReplaceDoctorVO;
import com.bycd.result.PageResult;
import com.bycd.result.ReturnCodeEnum;
import com.bycd.util.ResultDataUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 医生停诊与替诊申请实现。
 *
 * 规则：只有已放号的排班可以停诊；距开诊不足 24 小时不允许申请；
 * 同一排班只允许存在一条待审批申请；替诊医生必须同院同科且该时段没有排班。
 *
 * @author 贝利亚大王
 * @date 2026/11/19
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DoctorStopApplyServiceImpl implements DoctorStopApplyService {

    /** 距开诊最短申请时间，单位小时 */
    private static final int MIN_HOURS_BEFORE_START = 24;
    /** 上午开诊时间 */
    private static final LocalTime MORNING_START = LocalTime.of(9, 0);
    /** 下午开诊时间 */
    private static final LocalTime AFTERNOON_START = LocalTime.of(14, 0);

    private final ScheduleStopApplyMapper stopApplyMapper;
    private final ScheduleMapper scheduleMapper;
    private final DepartmentMapper departmentMapper;
    private final DoctorFeignApi doctorFeignApi;
    private final DoctorIdentityResolver identityResolver;
    private final MessageInternalFeignApi messageInternalFeignApi;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DoctorStopApplyVO submit(Long accountId, DoctorStopApplySubmitParam param) {
        DoctorDTO doctor = identityResolver.requireActiveDoctor(accountId);
        Schedule schedule = requireOwnSchedule(doctor.getId(), param.getScheduleId());
        if (!Objects.equals(schedule.getStatus(), 1)) {
            throw new BusinessException(ReturnCodeEnum.SCHEDULE_STATUS_ERROR,
                    "只有已放号的排班才能申请停诊");
        }
        LocalDateTime start = startTimeOf(schedule);
        if (!start.isAfter(LocalDateTime.now().plusHours(MIN_HOURS_BEFORE_START))) {
            throw new BusinessException(ReturnCodeEnum.STOP_APPLY_TOO_LATE);
        }

        String reason = trimToNull(param.getStopReason());
        if (reason == null || reason.length() < 2) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "请填写停诊原因");
        }
        Integer stopType = param.getStopType();
        if (stopType == null || (stopType != 1 && stopType != 2)) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "停诊类型只能是 1 或 2");
        }

        String replaceDoctorName = null;
        if (stopType == 2) {
            DoctorDTO replacement = requireReplaceDoctor(doctor, schedule, param.getReplaceDoctorId());
            replaceDoctorName = replacement.getDoctorName();
        }

        Long pending = stopApplyMapper.selectCount(Wrappers.<ScheduleStopApply>lambdaQuery()
                .eq(ScheduleStopApply::getScheduleId, schedule.getId())
                .eq(ScheduleStopApply::getApplyStatus, 0));
        if (pending != null && pending > 0) {
            throw new BusinessException(ReturnCodeEnum.STOP_APPLY_DUPLICATED);
        }

        ScheduleStopApply apply = new ScheduleStopApply();
        apply.setScheduleId(schedule.getId());
        apply.setDoctorId(doctor.getId());
        apply.setHospitalId(schedule.getHospitalId());
        apply.setStopReason(reason);
        apply.setStopType(stopType);
        apply.setReplaceDoctorId(param.getReplaceDoctorId());
        apply.setAffectedCount(0);
        apply.setReplacedCount(0);
        apply.setApplyStatus(0);
        apply.setAuditBy(0L);
        stopApplyMapper.insert(apply);

        // 替诊：给替诊医生发一条站内通知
        if (stopType == 2 && param.getReplaceDoctorId() != null) {
            try {
                String period = Objects.equals(schedule.getPeriod(), 1) ? "上午" : "下午";
                String content = doctor.getDoctorName() + " 医生申请将其 " + schedule.getWorkDate()
                        + " " + period + " 的排班由您替诊，请留意医院管理员审批结果。";
                messageInternalFeignApi.send(2, param.getReplaceDoctorId(), "替诊通知", content,
                        "stop_apply", apply.getId());
            } catch (Exception e) {
                log.warn("发送替诊通知失败：{}", e.getMessage());
            }
        }

        return toVO(apply, schedule, replaceDoctorName);
    }

    @Override
    public PageResult<DoctorStopApplyVO> page(Long accountId, DoctorStopApplyQueryParam param) {
        DoctorDTO doctor = identityResolver.requireDoctor(accountId);
        DoctorStopApplyQueryParam query = param == null ? new DoctorStopApplyQueryParam() : param;
        long current = query.getPageNum() == null || query.getPageNum() < 1 ? 1L : query.getPageNum();
        long size = query.getPageSize() == null || query.getPageSize() < 1
                ? 20L : Math.min(query.getPageSize(), 100);

        Page<ScheduleStopApply> page = stopApplyMapper.selectPage(new Page<>(current, size),
                Wrappers.<ScheduleStopApply>lambdaQuery()
                        .eq(ScheduleStopApply::getDoctorId, doctor.getId())
                        .eq(query.getApplyStatus() != null,
                                ScheduleStopApply::getApplyStatus, query.getApplyStatus())
                        .orderByDesc(ScheduleStopApply::getCreatedAt)
                        .orderByDesc(ScheduleStopApply::getId));

        Map<Long, Schedule> schedules = loadSchedules(page.getRecords());
        Map<Long, String> doctorNames = loadDoctorNames(page.getRecords());
        List<DoctorStopApplyVO> rows = page.getRecords().stream()
                .map(apply -> toVO(apply, schedules.get(apply.getScheduleId()),
                        apply.getReplaceDoctorId() == null ? null : doctorNames.get(apply.getReplaceDoctorId())))
                .collect(Collectors.toList());
        return PageResult.of(rows, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public DoctorStopApplyVO detail(Long accountId, Long applyId) {
        DoctorDTO doctor = identityResolver.requireDoctor(accountId);
        ScheduleStopApply apply = requireOwnApply(doctor.getId(), applyId);
        Schedule schedule = scheduleMapper.selectById(apply.getScheduleId());
        String replaceName = null;
        if (apply.getReplaceDoctorId() != null) {
            replaceName = loadDoctorNames(List.of(apply)).get(apply.getReplaceDoctorId());
        }
        return toVO(apply, schedule, replaceName);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long accountId, Long applyId) {
        DoctorDTO doctor = identityResolver.requireDoctor(accountId);
        ScheduleStopApply apply = requireOwnApply(doctor.getId(), applyId);
        if (!Objects.equals(apply.getApplyStatus(), 0)) {
            throw new BusinessException(ReturnCodeEnum.STOP_APPLY_STATUS_ERROR,
                    "只有待审批的申请可以撤销");
        }
        int rows = stopApplyMapper.update(null, Wrappers.<ScheduleStopApply>lambdaUpdate()
                .eq(ScheduleStopApply::getId, applyId)
                .eq(ScheduleStopApply::getApplyStatus, 0)
                .set(ScheduleStopApply::getApplyStatus, 3)
                .set(ScheduleStopApply::getCancelAt, LocalDateTime.now()));
        if (rows == 0) {
            throw new BusinessException(ReturnCodeEnum.STOP_APPLY_STATUS_ERROR,
                    "申请状态已变化，请刷新后重试");
        }
    }

    @Override
    public List<ReplaceDoctorVO> replaceDoctors(Long accountId, Long scheduleId) {
        DoctorDTO doctor = identityResolver.requireDoctor(accountId);
        Schedule schedule = requireOwnSchedule(doctor.getId(), scheduleId);

        DoctorQueryParam query = new DoctorQueryParam();
        query.setHospitalId(doctor.getHospitalId());
        query.setDeptId(doctor.getDeptId());
        query.setPageNum(1L);
        query.setPageSize(100L);
        List<DoctorDTO> doctors = ResultDataUtils.getData(doctorFeignApi.search(query)).getRecords();
        if (doctors == null || doctors.isEmpty()) {
            return List.of();
        }

        Department department = doctor.getDeptId() == null ? null
                : departmentMapper.selectById(doctor.getDeptId());
        String deptName = department == null ? null : department.getDeptName();

        return doctors.stream()
                .filter(item -> !Objects.equals(item.getId(), doctor.getId()))
                .map(item -> {
                    ReplaceDoctorVO vo = new ReplaceDoctorVO();
                    vo.setDoctorId(item.getId());
                    vo.setDoctorName(item.getDoctorName());
                    vo.setTitleName(item.getTitleName());
                    vo.setDeptId(item.getDeptId());
                    vo.setDeptName(deptName);
                    String reason = replacementUnavailableReason(schedule, item);
                    vo.setAvailable(reason == null);
                    vo.setUnavailableReason(reason);
                    return vo;
                })
                .toList();
    }

    /**
     * 校验替诊医生：同院同科、状态正常、该时段没有排班。
     */
    private DoctorDTO requireReplaceDoctor(DoctorDTO doctor, Schedule schedule, Long replaceDoctorId) {
        if (replaceDoctorId == null) {
            throw new BusinessException(ReturnCodeEnum.REPLACE_DOCTOR_INVALID, "请选择替诊医生");
        }
        if (Objects.equals(replaceDoctorId, doctor.getId())) {
            throw new BusinessException(ReturnCodeEnum.REPLACE_DOCTOR_INVALID, "替诊医生不能是本人");
        }
        DoctorDTO replacement = ResultDataUtils.getData(doctorFeignApi.getById(replaceDoctorId));
        if (replacement == null) {
            throw new BusinessException(ReturnCodeEnum.REPLACE_DOCTOR_INVALID, "替诊医生不存在");
        }
        String reason = replacementUnavailableReason(schedule, replacement);
        if (reason != null) {
            throw new BusinessException(ReturnCodeEnum.REPLACE_DOCTOR_INVALID, reason);
        }
        return replacement;
    }

    /**
     * 返回不可替诊的原因；返回 null 表示可以替诊。
     */
    private String replacementUnavailableReason(Schedule schedule, DoctorDTO replacement) {
        if (!Objects.equals(replacement.getHospitalId(), schedule.getHospitalId())) {
            return "替诊医生不属于当前医院";
        }
        if (!Objects.equals(replacement.getDeptId(), schedule.getDeptId())) {
            return "替诊医生不属于该科室";
        }
        if (!Objects.equals(replacement.getAuditStatus(), 1)
                || !Objects.equals(replacement.getStatus(), 1)) {
            return "替诊医生状态异常";
        }
        Long conflict = scheduleMapper.selectCount(Wrappers.<Schedule>lambdaQuery()
                .eq(Schedule::getDoctorId, replacement.getId())
                .eq(Schedule::getWorkDate, schedule.getWorkDate())
                .eq(Schedule::getPeriod, schedule.getPeriod())
                .in(Schedule::getStatus, 0, 1));
        if (conflict != null && conflict > 0) {
            return "替诊医生该时段已有排班";
        }
        return null;
    }

    private Schedule requireOwnSchedule(Long doctorId, Long scheduleId) {
        if (scheduleId == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "排班ID不能为空");
        }
        Schedule schedule = scheduleMapper.selectById(scheduleId);
        if (schedule == null || !Objects.equals(schedule.getDoctorId(), doctorId)) {
            throw new BusinessException(ReturnCodeEnum.SCHEDULE_STATUS_ERROR,
                    "排班不存在或不属于当前医生");
        }
        return schedule;
    }

    private ScheduleStopApply requireOwnApply(Long doctorId, Long applyId) {
        if (applyId == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "申请ID不能为空");
        }
        ScheduleStopApply apply = stopApplyMapper.selectById(applyId);
        if (apply == null || !Objects.equals(apply.getDoctorId(), doctorId)) {
            throw new BusinessException(ReturnCodeEnum.STOP_APPLY_NOT_FOUND);
        }
        return apply;
    }

    private LocalDateTime startTimeOf(Schedule schedule) {
        LocalTime start = Objects.equals(schedule.getPeriod(), 1) ? MORNING_START : AFTERNOON_START;
        return LocalDateTime.of(schedule.getWorkDate(), start);
    }

    private Map<Long, Schedule> loadSchedules(List<ScheduleStopApply> applies) {
        List<Long> ids = applies.stream().map(ScheduleStopApply::getScheduleId)
                .filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        return scheduleMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(Schedule::getId, Function.identity()));
    }

    private Map<Long, String> loadDoctorNames(List<ScheduleStopApply> applies) {
        List<Long> ids = applies.stream().map(ScheduleStopApply::getReplaceDoctorId)
                .filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        try {
            List<DoctorDTO> doctors = ResultDataUtils.getData(doctorFeignApi.listByIds(ids));
            if (doctors == null) {
                return Map.of();
            }
            return doctors.stream()
                    .filter(item -> item.getId() != null)
                    .collect(Collectors.toMap(DoctorDTO::getId,
                            item -> item.getDoctorName() == null ? "" : item.getDoctorName(),
                            (left, right) -> left));
        } catch (RuntimeException e) {
            log.warn("查询替诊医生名称失败：{}", e.getMessage());
            return Map.of();
        }
    }

    private DoctorStopApplyVO toVO(ScheduleStopApply apply, Schedule schedule, String replaceDoctorName) {
        DoctorStopApplyVO vo = new DoctorStopApplyVO();
        vo.setId(apply.getId());
        vo.setScheduleId(apply.getScheduleId());
        if (schedule != null) {
            vo.setWorkDate(schedule.getWorkDate());
            vo.setPeriod(schedule.getPeriod());
            vo.setPeriodName(QueryDict.periodName(schedule.getPeriod()));
        }
        vo.setDoctorId(apply.getDoctorId());
        vo.setStopReason(apply.getStopReason());
        vo.setStopType(apply.getStopType());
        vo.setStopTypeName(Objects.equals(apply.getStopType(), 2) ? "停诊并替诊" : "停诊不替诊");
        vo.setReplaceDoctorId(apply.getReplaceDoctorId());
        vo.setReplaceDoctorName(replaceDoctorName);
        vo.setAffectedCount(apply.getAffectedCount());
        vo.setReplacedCount(apply.getReplacedCount());
        vo.setApplyStatus(apply.getApplyStatus());
        vo.setApplyStatusName(statusName(apply.getApplyStatus()));
        vo.setAuditRemark(apply.getAuditRemark());
        vo.setAuditAt(apply.getAuditAt());
        vo.setCreatedAt(apply.getCreatedAt());
        vo.setCancelAt(apply.getCancelAt());
        vo.setCanCancel(Objects.equals(apply.getApplyStatus(), 0));
        return vo;
    }

    private String statusName(Integer status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case 0 -> "待审批";
            case 1 -> "审批通过";
            case 2 -> "审批驳回";
            case 3 -> "已撤销";
            default -> "";
        };
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
