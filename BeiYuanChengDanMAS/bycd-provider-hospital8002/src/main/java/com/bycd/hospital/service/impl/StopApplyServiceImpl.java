package com.bycd.hospital.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bycd.apis.DoctorFeignApi;
import com.bycd.apis.InternalAppointmentFeignApi;
import com.bycd.dto.DoctorDTO;
import com.bycd.dto.ScheduleAppointmentDTO;
import com.bycd.exception.BusinessException;
import com.bycd.hospital.dto.StopApplyAuditDto;
import com.bycd.hospital.entity.Schedule;
import com.bycd.hospital.entity.ScheduleStopApply;
import com.bycd.hospital.entity.TimeSlot;
import com.bycd.hospital.mapper.ScheduleMapper;
import com.bycd.hospital.mapper.ScheduleStopApplyMapper;
import com.bycd.hospital.mapper.TimeSlotMapper;
import com.bycd.hospital.service.StopApplyService;
import com.bycd.hospital.support.ScheduleSlotFactory;
import com.bycd.hospital.vo.StopApplyVO;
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
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 医院端停诊审批实现。
 *
 * 审批通过分两种执行方式：
 * 1. 停诊不替诊：排班置为已停诊、时段停用、批量退号；
 * 2. 停诊并替诊：为替诊医生准备排班与时段，把原预约整体迁移过去。
 *
 * @author Yuan
 * @date 2026/11/17
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StopApplyServiceImpl implements StopApplyService {

    /** 停诊不替诊 */
    private static final int STOP_TYPE_DIRECT = 1;
    /** 停诊并替诊 */
    private static final int STOP_TYPE_REPLACE = 2;

    private final ScheduleStopApplyMapper stopApplyMapper;
    private final ScheduleMapper scheduleMapper;
    private final TimeSlotMapper timeSlotMapper;
    private final DoctorFeignApi doctorFeignApi;
    private final InternalAppointmentFeignApi internalAppointmentFeignApi;
    private final ScheduleSlotFactory scheduleSlotFactory;

    @Override
    public PageResult<StopApplyVO> page(Long hospitalId, Integer applyStatus, long pageNum, long pageSize) {
        long current = pageNum < 1 ? 1 : pageNum;
        long size = pageSize < 1 ? 10 : Math.min(pageSize, 100);
        Integer status = applyStatus == null ? 0 : applyStatus;

        Page<ScheduleStopApply> page = stopApplyMapper.selectPage(
                new Page<>(current, size),
                Wrappers.<ScheduleStopApply>lambdaQuery()
                        .eq(hospitalId != null, ScheduleStopApply::getHospitalId, hospitalId)
                        .eq(ScheduleStopApply::getApplyStatus, status)
                        .orderByDesc(ScheduleStopApply::getCreatedAt));

        List<ScheduleStopApply> records = page.getRecords();
        Map<Long, String> doctorNames = loadDoctorNames(records);
        List<StopApplyVO> list = records.stream()
                .map(a -> toVO(a, doctorNames))
                .toList();
        return PageResult.of(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    /**
     * 审批通过：先停排班阻断新预约，再退号或迁移预约。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approve(Long hospitalId, Long applyId, StopApplyAuditDto dto, Long operatorId) {
        ScheduleStopApply apply = requirePending(hospitalId, applyId);

        Schedule schedule = scheduleMapper.selectById(apply.getScheduleId());
        if (schedule == null || !Objects.equals(schedule.getHospitalId(), apply.getHospitalId())) {
            throw new BusinessException(ReturnCodeEnum.SCHEDULE_NOT_FOUND);
        }
        if (!Objects.equals(schedule.getStatus(), 1)) {
            throw new BusinessException(ReturnCodeEnum.STOP_APPLY_STATUS_ERROR,
                    "只有已放号的排班才能审批停诊");
        }

        int stopped = scheduleMapper.update(null, Wrappers.<Schedule>lambdaUpdate()
                .eq(Schedule::getId, schedule.getId())
                .eq(Schedule::getStatus, 1)
                .set(Schedule::getStatus, 2));
        if (stopped == 0) {
            throw new BusinessException(ReturnCodeEnum.STOP_APPLY_STATUS_ERROR,
                    "排班状态已变化，请刷新后重试");
        }
        // 时段同步停用，避免继续被查询或锁定
        closeSlots(schedule.getId());

        int affected = 0;
        int replaced = 0;
        if (Objects.equals(apply.getStopType(), STOP_TYPE_REPLACE)
                && apply.getReplaceDoctorId() != null) {
            DoctorDTO replacement = requireReplacementDoctor(schedule, apply.getReplaceDoctorId());
            List<ScheduleAppointmentDTO> actives = ResultDataUtils.getData(
                    internalAppointmentFeignApi.listActiveBySchedule(schedule.getId()));
            affected = actives == null ? 0 : actives.size();
            if (affected > 0) {
                Schedule target = ensureReplacementSchedule(schedule, replacement, actives);
                Integer migrated = ResultDataUtils.getData(internalAppointmentFeignApi
                        .replaceBySchedule(schedule.getId(), target.getId(), replacement.getId()));
                replaced = migrated == null ? 0 : migrated;
            }
        } else {
            Integer canceled = ResultDataUtils.getData(internalAppointmentFeignApi
                    .cancelBySchedule(schedule.getId(), "医院停诊：" + apply.getStopReason()));
            affected = canceled == null ? 0 : canceled;
        }

        String remark = dto == null || !StringUtils.hasText(dto.getRemark())
                ? defaultRemark(apply) : dto.getRemark();
        int rows = stopApplyMapper.update(null, Wrappers.<ScheduleStopApply>lambdaUpdate()
                .eq(ScheduleStopApply::getId, applyId)
                .eq(ScheduleStopApply::getApplyStatus, 0)
                .set(ScheduleStopApply::getApplyStatus, 1)
                .set(ScheduleStopApply::getAffectedCount, affected)
                .set(ScheduleStopApply::getReplacedCount, replaced)
                .set(ScheduleStopApply::getAuditBy, operatorId == null ? 0L : operatorId)
                .set(ScheduleStopApply::getAuditAt, LocalDateTime.now())
                .set(ScheduleStopApply::getAuditRemark, remark));
        if (rows == 0) {
            throw new BusinessException(ReturnCodeEnum.STOP_APPLY_STATUS_ERROR,
                    "该申请已被处理，请刷新列表");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reject(Long hospitalId, Long applyId, StopApplyAuditDto dto, Long operatorId) {
        if (dto == null || !StringUtils.hasText(dto.getRemark())) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "请填写驳回原因");
        }
        requirePending(hospitalId, applyId);

        int rows = stopApplyMapper.update(null, Wrappers.<ScheduleStopApply>lambdaUpdate()
                .eq(ScheduleStopApply::getId, applyId)
                .eq(ScheduleStopApply::getApplyStatus, 0)
                .set(ScheduleStopApply::getApplyStatus, 2)
                .set(ScheduleStopApply::getAuditBy, operatorId == null ? 0L : operatorId)
                .set(ScheduleStopApply::getAuditAt, LocalDateTime.now())
                .set(ScheduleStopApply::getAuditRemark, dto.getRemark()));
        if (rows == 0) {
            throw new BusinessException(ReturnCodeEnum.STOP_APPLY_STATUS_ERROR,
                    "该申请已被处理，请刷新列表");
        }
    }

    /**
     * 停用排班下的全部时段。
     */
    private void closeSlots(Long scheduleId) {
        timeSlotMapper.update(null, Wrappers.<TimeSlot>lambdaUpdate()
                .eq(TimeSlot::getScheduleId, scheduleId)
                .set(TimeSlot::getStatus, 0));
    }

    private DoctorDTO requireReplacementDoctor(Schedule schedule, Long replaceDoctorId) {
        DoctorDTO replacement = ResultDataUtils.getData(doctorFeignApi.getById(replaceDoctorId));
        if (replacement == null) {
            throw new BusinessException(ReturnCodeEnum.REPLACE_DOCTOR_INVALID, "替诊医生不存在");
        }
        if (!Objects.equals(replacement.getHospitalId(), schedule.getHospitalId())) {
            throw new BusinessException(ReturnCodeEnum.REPLACE_DOCTOR_INVALID, "替诊医生不属于当前医院");
        }
        if (!Objects.equals(replacement.getDeptId(), schedule.getDeptId())) {
            throw new BusinessException(ReturnCodeEnum.REPLACE_DOCTOR_INVALID, "替诊医生不属于该科室");
        }
        if (!Objects.equals(replacement.getAuditStatus(), 1)
                || !Objects.equals(replacement.getStatus(), 1)) {
            throw new BusinessException(ReturnCodeEnum.REPLACE_DOCTOR_INVALID, "替诊医生状态异常");
        }
        return replacement;
    }

    /**
     * 准备替诊排班：优先复用替诊医生已有的已放号排班，否则新建并按原时段复制。
     */
    private Schedule ensureReplacementSchedule(Schedule origin, DoctorDTO replacement,
                                               List<ScheduleAppointmentDTO> actives) {
        Map<LocalTime, Integer> demand = new HashMap<>();
        for (ScheduleAppointmentDTO item : actives) {
            demand.merge(item.getSlotStartTime(), 1, Integer::sum);
        }

        Schedule existing = scheduleMapper.selectOne(Wrappers.<Schedule>lambdaQuery()
                .eq(Schedule::getDoctorId, replacement.getId())
                .eq(Schedule::getWorkDate, origin.getWorkDate())
                .eq(Schedule::getPeriod, origin.getPeriod())
                .last("limit 1"));
        if (existing != null) {
            if (!Objects.equals(existing.getStatus(), 1)) {
                throw new BusinessException(ReturnCodeEnum.REPLACE_DOCTOR_INVALID,
                        "替诊医生该时段已有未放号或已停诊的排班");
            }
            checkReplacementCapacity(existing, demand);
            return existing;
        }

        Schedule target = new Schedule();
        target.setHospitalId(origin.getHospitalId());
        target.setDeptId(origin.getDeptId());
        target.setDoctorId(replacement.getId());
        target.setWorkDate(origin.getWorkDate());
        target.setPeriod(origin.getPeriod());
        target.setRegFeeCent(origin.getRegFeeCent());
        target.setTotalQuota(actives.size());
        target.setBookedCount(0);
        target.setStatus(1);
        target.setSource(3);
        target.setRemark("替诊排班，原医生ID " + origin.getDoctorId());
        try {
            scheduleMapper.insert(target);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ReturnCodeEnum.REPLACE_DOCTOR_INVALID,
                    "替诊医生该时段已有排班，请刷新后重试");
        }

        List<TimeSlot> sourceSlots = timeSlotMapper.selectList(Wrappers.<TimeSlot>lambdaQuery()
                .eq(TimeSlot::getScheduleId, origin.getId())
                .orderByAsc(TimeSlot::getStartTime));
        scheduleSlotFactory.copyForReplacement(target, sourceSlots, demand);
        return target;
    }

    /**
     * 复用已有排班时，校验每个时间段剩余号源是否能容纳待迁移预约。
     */
    private void checkReplacementCapacity(Schedule target, Map<LocalTime, Integer> demand) {
        List<TimeSlot> slots = timeSlotMapper.selectList(Wrappers.<TimeSlot>lambdaQuery()
                .eq(TimeSlot::getScheduleId, target.getId()));
        Map<LocalTime, TimeSlot> byStart = new HashMap<>();
        for (TimeSlot slot : slots) {
            byStart.put(slot.getStartTime(), slot);
        }
        for (Map.Entry<LocalTime, Integer> entry : demand.entrySet()) {
            TimeSlot slot = byStart.get(entry.getKey());
            if (slot == null) {
                throw new BusinessException(ReturnCodeEnum.REPLACE_DOCTOR_CAPACITY,
                        "替诊医生缺少 " + entry.getKey() + " 时段");
            }
            int quota = slot.getQuota() == null ? 0 : slot.getQuota();
            int used = slot.getUsedCount() == null ? 0 : slot.getUsedCount();
            if (quota - used < entry.getValue()) {
                throw new BusinessException(ReturnCodeEnum.REPLACE_DOCTOR_CAPACITY,
                        "替诊医生 " + entry.getKey() + " 时段剩余号源不足");
            }
        }
    }

    private String defaultRemark(ScheduleStopApply apply) {
        return Objects.equals(apply.getStopType(), STOP_TYPE_REPLACE)
                ? "同意停诊并安排替诊" : "同意停诊";
    }

    private ScheduleStopApply requirePending(Long hospitalId, Long applyId) {
        if (hospitalId != null && hospitalId <= 0) {
            throw new BusinessException(ReturnCodeEnum.RC403);
        }
        ScheduleStopApply apply = stopApplyMapper.selectById(applyId);
        if (apply == null || (hospitalId != null && !Objects.equals(apply.getHospitalId(), hospitalId))) {
            throw new BusinessException(ReturnCodeEnum.STOP_APPLY_NOT_FOUND);
        }
        if (!Objects.equals(apply.getApplyStatus(), 0)) {
            throw new BusinessException(ReturnCodeEnum.STOP_APPLY_STATUS_ERROR,
                    "该申请不是待审批状态");
        }
        return apply;
    }

    private Map<Long, String> loadDoctorNames(List<ScheduleStopApply> records) {
        Map<Long, String> map = new HashMap<>();
        List<Long> ids = records.stream().map(ScheduleStopApply::getDoctorId)
                .filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return map;
        }
        try {
            List<DoctorDTO> doctors = ResultDataUtils.getData(doctorFeignApi.listByIds(ids));
            if (doctors != null) {
                doctors.forEach(doctor -> map.put(doctor.getId(), doctor.getDoctorName()));
            }
        } catch (RuntimeException e) {
            log.warn("查询医生姓名失败：{}", e.getMessage());
        }
        return map;
    }

    private StopApplyVO toVO(ScheduleStopApply apply, Map<Long, String> doctorNames) {
        StopApplyVO vo = new StopApplyVO();
        vo.setId(apply.getId());
        vo.setScheduleId(apply.getScheduleId());
        vo.setDoctorId(apply.getDoctorId());
        vo.setDoctorName(doctorNames.get(apply.getDoctorId()));
        vo.setHospitalId(apply.getHospitalId());
        vo.setStopReason(apply.getStopReason());
        vo.setStopType(apply.getStopType());
        vo.setReplaceDoctorId(apply.getReplaceDoctorId());
        vo.setAffectedCount(apply.getAffectedCount());
        vo.setApplyStatus(apply.getApplyStatus());
        vo.setApplyStatusDesc(applyStatusName(apply.getApplyStatus()));
        vo.setAuditRemark(apply.getAuditRemark());
        vo.setAuditAt(apply.getAuditAt());
        vo.setCreatedAt(apply.getCreatedAt());
        return vo;
    }

    private String applyStatusName(Integer status) {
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
}
