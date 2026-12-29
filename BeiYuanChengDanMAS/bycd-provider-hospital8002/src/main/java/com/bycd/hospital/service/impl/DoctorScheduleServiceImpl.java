package com.bycd.hospital.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.bycd.dto.DoctorDTO;
import com.bycd.exception.BusinessException;
import com.bycd.hospital.dto.DoctorScheduleQueryParam;
import com.bycd.hospital.dto.DoctorScheduleSubmitParam;
import com.bycd.hospital.entity.Schedule;
import com.bycd.hospital.entity.TimeSlot;
import com.bycd.hospital.mapper.DepartmentMapper;
import com.bycd.hospital.mapper.ScheduleMapper;
import com.bycd.hospital.mapper.TimeSlotMapper;
import com.bycd.hospital.service.DoctorScheduleService;
import com.bycd.hospital.support.DoctorIdentityResolver;
import com.bycd.hospital.support.QueryDict;
import com.bycd.hospital.vo.DoctorScheduleDayVO;
import com.bycd.hospital.vo.DoctorScheduleSubmitResultVO;
import com.bycd.hospital.vo.DoctorSelfScheduleVO;
import com.bycd.hospital.vo.TimeSlotVO;
import com.bycd.result.ReturnCodeEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 医生自助排班实现。
 *
 * 排班状态：0待复核 1已放号 2已停诊 3已过期 4已驳回。
 * 被驳回的排班会保留在原行上，医生重新提交时把它改回待复核，
 * 这样唯一键 doctor_id + work_date + period 不会被重复行破坏。
 *
 * @author 贝利亚大王
 * @date 2026/11/19
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DoctorScheduleServiceImpl implements DoctorScheduleService {

    /** 最多提前多少天排班 */
    private static final int MAX_ADVANCE_DAYS = 30;
    /** 单条排班最大号源 */
    private static final int MAX_QUOTA = 100;
    /** 单条排班最大挂号费，单位分 */
    private static final int MAX_FEE_CENT = 1_000_000;
    /** 一次批量提交上限 */
    private static final int MAX_BATCH = 31;
    /** 查询区间最大跨度 */
    private static final int MAX_RANGE_DAYS = 92;

    private final ScheduleMapper scheduleMapper;
    private final DepartmentMapper departmentMapper;
    private final TimeSlotMapper timeSlotMapper;
    private final DoctorIdentityResolver identityResolver;

    @Override
    public List<DoctorScheduleDayVO> list(Long accountId, DoctorScheduleQueryParam param) {
        DoctorDTO doctor = identityResolver.requireDoctor(accountId);
        DoctorScheduleQueryParam query = param == null ? new DoctorScheduleQueryParam() : param;

        LocalDate today = LocalDate.now();
        LocalDate start = query.getStartDate() == null ? today : query.getStartDate();
        LocalDate end = query.getEndDate() == null ? today.plusDays(MAX_ADVANCE_DAYS) : query.getEndDate();
        if (start.isAfter(end)) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "开始日期不能晚于结束日期");
        }
        if (ChronoUnit.DAYS.between(start, end) > MAX_RANGE_DAYS) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "查询区间不能超过 92 天");
        }

        List<Schedule> schedules = scheduleMapper.selectList(Wrappers.<Schedule>lambdaQuery()
                .eq(Schedule::getDoctorId, doctor.getId())
                .ge(Schedule::getWorkDate, start)
                .le(Schedule::getWorkDate, end)
                .eq(query.getStatus() != null, Schedule::getStatus, query.getStatus())
                .orderByAsc(Schedule::getWorkDate)
                .orderByAsc(Schedule::getPeriod));

        Map<Long, List<TimeSlot>> slotsBySchedule = loadSlots(schedules);

        Map<LocalDate, DoctorScheduleDayVO> days = new LinkedHashMap<>();
        for (Schedule schedule : schedules) {
            DoctorScheduleDayVO day = days.computeIfAbsent(schedule.getWorkDate(), date -> {
                DoctorScheduleDayVO vo = new DoctorScheduleDayVO();
                vo.setDate(date);
                vo.setWeekday(QueryDict.weekday(date));
                return vo;
            });
            day.getSchedules().add(toVO(schedule, slotsBySchedule.get(schedule.getId())));
        }
        return new ArrayList<>(days.values());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DoctorScheduleSubmitResultVO submit(Long accountId, List<DoctorScheduleSubmitParam> items) {
        DoctorDTO doctor = identityResolver.requireActiveDoctor(accountId);
        if (items == null || items.isEmpty()) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "请至少提交一条排班");
        }
        if (items.size() > MAX_BATCH) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "单次最多提交 31 条排班");
        }

        DoctorScheduleSubmitResultVO result = new DoctorScheduleSubmitResultVO();
        result.setTotal(items.size());
        for (int i = 0; i < items.size(); i++) {
            DoctorScheduleSubmitParam item = items.get(i);
            try {
                submitOne(doctor, item);
                result.setSuccessCount(result.getSuccessCount() + 1);
            } catch (BusinessException e) {
                result.setFailCount(result.getFailCount() + 1);
                DoctorScheduleSubmitResultVO.ItemError error =
                        new DoctorScheduleSubmitResultVO.ItemError();
                error.setIndex(i + 1);
                error.setWorkDate(item == null ? null : item.getWorkDate());
                error.setPeriod(item == null ? null : item.getPeriod());
                error.setMessage(e.getMessage());
                result.getErrors().add(error);
            }
        }
        return result;
    }

    @Override
    public DoctorSelfScheduleVO detail(Long accountId, Long scheduleId) {
        DoctorDTO doctor = identityResolver.requireDoctor(accountId);
        Schedule schedule = scheduleId == null ? null : scheduleMapper.selectById(scheduleId);
        if (schedule == null || !Objects.equals(schedule.getDoctorId(), doctor.getId())) {
            throw new BusinessException(ReturnCodeEnum.SCHEDULE_STATUS_ERROR,
                    "排班不存在或不属于当前医生");
        }
        List<TimeSlot> slots = timeSlotMapper.selectList(Wrappers.<TimeSlot>lambdaQuery()
                .eq(TimeSlot::getScheduleId, schedule.getId())
                .orderByAsc(TimeSlot::getStartTime));
        return toVO(schedule, slots);
    }

    /**
     * 校验并落库一条排班。
     */
    private void submitOne(DoctorDTO doctor, DoctorScheduleSubmitParam param) {
        if (param == null || param.getWorkDate() == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "出诊日期不能为空");
        }
        LocalDate today = LocalDate.now();
        if (param.getWorkDate().isBefore(today)) {
            throw new BusinessException(ReturnCodeEnum.SCHEDULE_DATE_INVALID, "出诊日期不能早于今天");
        }
        if (param.getWorkDate().isAfter(today.plusDays(MAX_ADVANCE_DAYS))) {
            throw new BusinessException(ReturnCodeEnum.SCHEDULE_DATE_INVALID,
                    "最多只能提前 30 天排班");
        }
        Integer period = param.getPeriod();
        if (period == null || (period != 1 && period != 2)) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "时段只能是上午或下午");
        }
        Integer quota = param.getTotalQuota();
        if (quota == null || quota < 1 || quota > MAX_QUOTA) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "号源数需在 1 到 100 之间");
        }
        int fee = param.getRegFeeCent() == null ? 0 : param.getRegFeeCent();
        if (fee < 0 || fee > MAX_FEE_CENT) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "挂号费不合法");
        }
        Long deptId = param.getDeptId() == null ? doctor.getDeptId() : param.getDeptId();
        if (!Objects.equals(deptId, doctor.getDeptId())) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "只能选择本人所属科室");
        }

        Schedule exist = scheduleMapper.selectOne(Wrappers.<Schedule>lambdaQuery()
                .eq(Schedule::getDoctorId, doctor.getId())
                .eq(Schedule::getWorkDate, param.getWorkDate())
                .eq(Schedule::getPeriod, period)
                .last("limit 1"));

        checkDailyLimit(doctor, param.getWorkDate(), quota, exist == null ? null : exist.getId());

        if (exist == null) {
            Schedule schedule = new Schedule();
            schedule.setHospitalId(doctor.getHospitalId());
            schedule.setDeptId(deptId);
            schedule.setDoctorId(doctor.getId());
            schedule.setWorkDate(param.getWorkDate());
            schedule.setPeriod(period);
            schedule.setRegFeeCent(fee);
            schedule.setTotalQuota(quota);
            schedule.setBookedCount(0);
            schedule.setStatus(0);
            schedule.setSource(1);
            schedule.setRemark(trimToNull(param.getRemark()));
            try {
                scheduleMapper.insert(schedule);
            } catch (DuplicateKeyException e) {
                throw new BusinessException(ReturnCodeEnum.SCHEDULE_DUPLICATED);
            }
            return;
        }

        if (!Objects.equals(exist.getStatus(), 4)) {
            int status = exist.getStatus() == null ? 0 : exist.getStatus();
            if (status == 0) {
                throw new BusinessException(ReturnCodeEnum.SCHEDULE_DUPLICATED,
                        "该时段已提交，正在等待医院复核");
            }
            if (status == 1) {
                throw new BusinessException(ReturnCodeEnum.SCHEDULE_DUPLICATED,
                        "该时段已经放号，如需停诊请提交停诊申请");
            }
            if (status == 2) {
                throw new BusinessException(ReturnCodeEnum.SCHEDULE_STATUS_ERROR,
                        "该时段已停诊，不能重复提交");
            }
            throw new BusinessException(ReturnCodeEnum.SCHEDULE_STATUS_ERROR,
                    "该时段排班已过期，不能重复提交");
        }

        int rows = scheduleMapper.update(null, Wrappers.<Schedule>lambdaUpdate()
                .eq(Schedule::getId, exist.getId())
                .eq(Schedule::getStatus, 4)
                .set(Schedule::getDeptId, deptId)
                .set(Schedule::getRegFeeCent, fee)
                .set(Schedule::getTotalQuota, quota)
                .set(Schedule::getRemark, trimToNull(param.getRemark()))
                .set(Schedule::getStatus, 0)
                .set(Schedule::getSource, 1)
                .set(Schedule::getAuditBy, 0L)
                .set(Schedule::getAuditAt, null)
                .set(Schedule::getAuditRemark, null));
        if (rows == 0) {
            throw new BusinessException(ReturnCodeEnum.SCHEDULE_STATUS_ERROR,
                    "排班状态已变化，请刷新后重试");
        }
    }

    /**
     * 校验医生当日总号源是否超过档案里配置的上限；0 表示不限制。
     */
    private void checkDailyLimit(DoctorDTO doctor, LocalDate workDate, int quota, Long excludeId) {
        Integer limit = doctor.getMaxDailyLimit();
        if (limit == null || limit <= 0) {
            return;
        }
        List<Schedule> sameDay = scheduleMapper.selectList(Wrappers.<Schedule>lambdaQuery()
                .eq(Schedule::getDoctorId, doctor.getId())
                .eq(Schedule::getWorkDate, workDate));
        int used = sameDay.stream()
                .filter(item -> !Objects.equals(item.getId(), excludeId))
                .mapToInt(item -> item.getTotalQuota() == null ? 0 : item.getTotalQuota())
                .sum();
        if (used + quota > limit) {
            throw new BusinessException(ReturnCodeEnum.DOCTOR_SCHEDULE_LIMIT,
                    "当日号源合计不能超过 " + limit + "，已排 " + used);
        }
    }

    private Map<Long, List<TimeSlot>> loadSlots(List<Schedule> schedules) {
        if (schedules == null || schedules.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = schedules.stream().map(Schedule::getId).collect(Collectors.toList());
        List<TimeSlot> slots = timeSlotMapper.selectList(Wrappers.<TimeSlot>lambdaQuery()
                .in(TimeSlot::getScheduleId, ids)
                .orderByAsc(TimeSlot::getStartTime));
        return slots.stream().collect(Collectors.groupingBy(TimeSlot::getScheduleId));
    }

    private DoctorSelfScheduleVO toVO(Schedule schedule, List<TimeSlot> slots) {
        DoctorSelfScheduleVO vo = new DoctorSelfScheduleVO();
        vo.setId(schedule.getId());
        vo.setHospitalId(schedule.getHospitalId());
        vo.setDeptId(schedule.getDeptId());
        vo.setDeptName(resolveDeptName(schedule.getDeptId()));
        vo.setWorkDate(schedule.getWorkDate());
        vo.setPeriod(schedule.getPeriod());
        vo.setPeriodName(QueryDict.periodName(schedule.getPeriod()));
        vo.setStatus(schedule.getStatus());
        vo.setStatusName(statusName(schedule.getStatus()));
        vo.setRegFeeCent(schedule.getRegFeeCent());
        vo.setTotalQuota(schedule.getTotalQuota());
        vo.setBookedCount(schedule.getBookedCount());
        int total = schedule.getTotalQuota() == null ? 0 : schedule.getTotalQuota();
        int booked = schedule.getBookedCount() == null ? 0 : schedule.getBookedCount();
        vo.setRemainCount(Math.max(total - booked, 0));
        vo.setSource(schedule.getSource());
        vo.setAuditRemark(schedule.getAuditRemark());
        vo.setAuditAt(schedule.getAuditAt());
        vo.setCreatedAt(schedule.getCreatedAt());
        vo.setSlots(slots == null ? List.of() : slots.stream().map(this::toSlotVO).toList());
        vo.setCanResubmit(Objects.equals(schedule.getStatus(), 4));
        vo.setCanStop(Objects.equals(schedule.getStatus(), 1));
        return vo;
    }

    private TimeSlotVO toSlotVO(TimeSlot slot) {
        TimeSlotVO vo = new TimeSlotVO();
        vo.setId(slot.getId());
        vo.setStartTime(slot.getStartTime());
        vo.setEndTime(slot.getEndTime());
        vo.setTimeRange(QueryDict.timeRange(slot.getStartTime(), slot.getEndTime()));
        vo.setQuota(slot.getQuota());
        vo.setUsedCount(slot.getUsedCount());
        int quota = slot.getQuota() == null ? 0 : slot.getQuota();
        int used = slot.getUsedCount() == null ? 0 : slot.getUsedCount();
        vo.setRemainingCount(Math.max(quota - used, 0));
        vo.setStatus(slot.getStatus());
        vo.setAvailable(Objects.equals(slot.getStatus(), 1) && quota > used);
        return vo;
    }

    private String statusName(Integer status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case 0 -> "待复核";
            case 1 -> "已放号";
            case 2 -> "已停诊";
            case 3 -> "已过期";
            case 4 -> "已驳回";
            default -> "";
        };
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private String resolveDeptName(Long deptId) {
        if (deptId == null) {
            return null;
        }
        try {
            com.bycd.hospital.entity.Department dept = departmentMapper.selectById(deptId);
            return dept == null ? null : dept.getDeptName();
        } catch (Exception e) {
            return null;
        }
    }
}