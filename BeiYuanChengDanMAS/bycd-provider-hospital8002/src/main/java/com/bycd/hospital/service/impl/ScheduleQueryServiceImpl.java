package com.bycd.hospital.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bycd.apis.DoctorFeignApi;
import com.bycd.dto.DoctorDTO;
import com.bycd.dto.DoctorQueryParam;
import com.bycd.exception.BusinessException;
import com.bycd.hospital.dto.ScheduleQueryParam;
import com.bycd.hospital.entity.Department;
import com.bycd.hospital.entity.Hospital;
import com.bycd.hospital.entity.Schedule;
import com.bycd.hospital.entity.TimeSlot;
import com.bycd.hospital.mapper.DepartmentMapper;
import com.bycd.hospital.mapper.HospitalMapper;
import com.bycd.hospital.mapper.ScheduleMapper;
import com.bycd.hospital.mapper.TimeSlotMapper;
import com.bycd.hospital.service.ScheduleQueryService;
import com.bycd.hospital.support.HospitalConfigResolver;
import com.bycd.hospital.support.QueryDict;
import com.bycd.hospital.vo.DoctorScheduleVO;
import com.bycd.hospital.vo.ExpertVO;
import com.bycd.hospital.vo.ScheduleDayVO;
import com.bycd.hospital.vo.ScheduleVO;
import com.bycd.hospital.vo.TimeSlotVO;
import com.bycd.result.PageResult;
import com.bycd.result.ResultData;
import com.bycd.result.ReturnCodeEnum;
import com.bycd.util.ResultDataUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/9 11:48
 * @Description: 号源查询实现。
 *
 * <p>核心规则：</p>
 * <ol>
 *     <li>患者只看 status=1（已放号）的排班，且日期从今天开始；</li>
 *     <li>剩余号源优先按时段汇总（quota-used_count），没有时段时用 total_quota-booked_count；</li>
 *     <li>挂号费以“分”存储，返回时同时给 regFeeCent 和 regFeeYuan；</li>
 *     <li>医生姓名、职称、头像通过 DoctorFeignApi 批量补全，失败时降级为空，不影响号源查询。</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ScheduleQueryServiceImpl implements ScheduleQueryService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final int MAX_QUERY_DAYS = 30;
    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int SCHEDULE_RELEASED = 1;

    private final ScheduleMapper scheduleMapper;
    private final TimeSlotMapper timeSlotMapper;
    private final HospitalMapper hospitalMapper;
    private final DepartmentMapper departmentMapper;
    private final DoctorFeignApi doctorFeignApi;
    private final HospitalConfigResolver configResolver;

    /**
     * 可预约天数，对应 Nacos 配置 bycd.schedule.appoint-days
     */
    @Value("${bycd.schedule.appoint-days:7}")
    private int appointDays;

    @Override
    public PageResult<ScheduleVO> searchSchedules(ScheduleQueryParam param) {
        ScheduleQueryParam query = param == null ? new ScheduleQueryParam() : param;
        DateRange range = resolveRange(query.getWorkDate(), query.getStartDate(), query.getEndDate());
        long current = normalizePageNum(query.getPageNum());
        long size = normalizePageSize(query.getPageSize(), DEFAULT_PAGE_SIZE);
        boolean onlyAvailable = !Boolean.FALSE.equals(query.getOnlyAvailable());

        LambdaQueryWrapper<Schedule> wrapper = Wrappers.lambdaQuery();
        wrapper.eq(Schedule::getStatus, SCHEDULE_RELEASED)
                .ge(Schedule::getWorkDate, range.start())
                .le(Schedule::getWorkDate, range.end())
                .eq(query.getHospitalId() != null, Schedule::getHospitalId, query.getHospitalId())
                .eq(query.getDeptId() != null, Schedule::getDeptId, query.getDeptId())
                .eq(query.getDoctorId() != null, Schedule::getDoctorId, query.getDoctorId())
                .eq(query.getPeriod() != null, Schedule::getPeriod, query.getPeriod());

        // 只过滤有余量的排班；该条件只含字段名，不拼接用户输入
        if (onlyAvailable) {
            wrapper.apply("total_quota > booked_count");
        }
        wrapper.orderByAsc(Schedule::getWorkDate)
                .orderByAsc(Schedule::getPeriod)
                .orderByAsc(Schedule::getDoctorId);

        Page<Schedule> page = scheduleMapper.selectPage(new Page<>(current, size), wrapper);
        List<Schedule> records = page.getRecords();
        if (records == null || records.isEmpty()) {
            return PageResult.empty(current, size);
        }

        List<Long> scheduleIds = records.stream().map(Schedule::getId).collect(Collectors.toList());
        Map<Long, List<TimeSlot>> slotMap = loadSlotMap(scheduleIds);
        Map<Long, DoctorDTO> doctorMap = loadDoctorMap(
                records.stream().map(Schedule::getDoctorId).collect(Collectors.toSet()));
        Map<Long, String> hospitalNames = loadHospitalNames(
                records.stream().map(Schedule::getHospitalId).collect(Collectors.toSet()));
        Map<Long, String> deptNames = loadDepartmentNames(
                records.stream().map(Schedule::getDeptId).collect(Collectors.toSet()));

        List<ScheduleVO> vos = records.stream()
                .map(schedule -> toScheduleVO(schedule,
                        slotMap.get(schedule.getId()),
                        doctorMap.get(schedule.getDoctorId()),
                        hospitalNames.get(schedule.getHospitalId()),
                        deptNames.get(schedule.getDeptId()),
                        false))
                .collect(Collectors.toList());
        return PageResult.of(vos, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public ScheduleVO getScheduleDetail(Long scheduleId) {
        Schedule schedule = requireBookableSchedule(scheduleId);
        List<TimeSlot> slots = loadSlotMap(List.of(scheduleId)).get(scheduleId);
        DoctorDTO doctor = loadDoctor(schedule.getDoctorId());
        Map<Long, String> hospitalNames = loadHospitalNames(List.of(schedule.getHospitalId()));
        Map<Long, String> deptNames = loadDepartmentNames(List.of(schedule.getDeptId()));
        return toScheduleVO(schedule, slots, doctor,
                hospitalNames.get(schedule.getHospitalId()),
                deptNames.get(schedule.getDeptId()),
                true);
    }

    @Override
    public List<TimeSlotVO> listTimeSlots(Long scheduleId) {
        requireBookableSchedule(scheduleId);
        List<TimeSlot> slots = loadSlotMap(List.of(scheduleId))
                .getOrDefault(scheduleId, Collections.emptyList());
        return slots.stream().map(this::toTimeSlotVO).collect(Collectors.toList());
    }

    @Override
    public DoctorScheduleVO getDoctorSchedule(Long doctorId, LocalDate startDate, LocalDate endDate) {
        if (doctorId == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "医生ID不能为空");
        }
        DateRange range = resolveRange(null, startDate, endDate);
        DoctorDTO doctor = loadDoctor(doctorId);

        List<Schedule> schedules = scheduleMapper.selectList(Wrappers.<Schedule>lambdaQuery()
                .eq(Schedule::getDoctorId, doctorId)
                .eq(Schedule::getStatus, SCHEDULE_RELEASED)
                .ge(Schedule::getWorkDate, range.start())
                .le(Schedule::getWorkDate, range.end())
                .orderByAsc(Schedule::getWorkDate)
                .orderByAsc(Schedule::getPeriod));

        Set<Long> hospitalIds = new HashSet<>(schedules.stream()
                .map(Schedule::getHospitalId)
                .toList());
        Set<Long> deptIds = new HashSet<>(schedules.stream()
                .map(Schedule::getDeptId)
                .toList());
        if (doctor != null) {
            hospitalIds.add(doctor.getHospitalId());
            deptIds.add(doctor.getDeptId());
        }
        Map<Long, String> hospitalNames = loadHospitalNames(hospitalIds);
        Map<Long, String> deptNames = loadDepartmentNames(deptIds);
        Map<Long, List<TimeSlot>> slotMap = loadSlotMap(
                schedules.stream().map(Schedule::getId).collect(Collectors.toList()));

        Map<LocalDate, List<ScheduleVO>> schedulesByDate = new TreeMap<>();
        for (Schedule schedule : schedules) {
            ScheduleVO scheduleVO = toScheduleVO(schedule,
                    slotMap.get(schedule.getId()),
                    doctor,
                    hospitalNames.get(schedule.getHospitalId()),
                    deptNames.get(schedule.getDeptId()),
                    true);
            schedulesByDate.computeIfAbsent(schedule.getWorkDate(), key -> new ArrayList<>())
                    .add(scheduleVO);
        }

        DoctorScheduleVO result = new DoctorScheduleVO();
        result.setDoctorId(doctorId);
        if (doctor != null) {
            result.setDoctorName(doctor.getDoctorName());
            result.setDoctorTitleCode(doctor.getTitleCode());
            result.setDoctorTitleName(QueryDict.titleName(doctor.getTitleCode()));
            result.setAvatarUrl(doctor.getAvatarUrl());
            result.setSpecialty(doctor.getSpecialty());
            result.setHospitalId(doctor.getHospitalId());
            result.setDeptId(doctor.getDeptId());
            result.setRegFeeCent(doctor.getRegFeeCent());
            result.setRegFeeYuan(toYuan(doctor.getRegFeeCent()));
        }
        if (!schedules.isEmpty()) {
            Schedule first = schedules.get(0);
            result.setHospitalId(first.getHospitalId());
            result.setDeptId(first.getDeptId());
            result.setRegFeeCent(first.getRegFeeCent());
            result.setRegFeeYuan(toYuan(first.getRegFeeCent()));
        }
        result.setHospitalName(hospitalNames.get(result.getHospitalId()));
        result.setDeptName(deptNames.get(result.getDeptId()));
        result.setStartDate(range.start());
        result.setEndDate(range.end());
        result.setDays(schedulesByDate.entrySet().stream()
                .map(entry -> {
                    ScheduleDayVO day = new ScheduleDayVO();
                    day.setWorkDate(entry.getKey());
                    day.setWeekday(QueryDict.weekday(entry.getKey()));
                    day.setSchedules(entry.getValue());
                    return day;
                })
                .collect(Collectors.toList()));
        return result;
    }

    @Override
    public PageResult<ExpertVO> searchExperts(String disease, Long hospitalId, Long deptId,
                                              long pageNum, long pageSize) {
        String diseaseValue = trimToNull(disease);
        if (diseaseValue == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "请输入疾病名称");
        }
        long current = normalizePageNum(pageNum);
        long size = normalizePageSize(pageSize, DEFAULT_PAGE_SIZE);

        DoctorQueryParam doctorParam = new DoctorQueryParam();
        doctorParam.setSpecialty(diseaseValue);
        doctorParam.setHospitalId(hospitalId);
        doctorParam.setDeptId(deptId);
        doctorParam.setPageNum(current);
        doctorParam.setPageSize(size);

        PageResult<DoctorDTO> doctorPage = ResultDataUtils.getData(doctorFeignApi.search(doctorParam));
        if (doctorPage == null || doctorPage.getRecords() == null || doctorPage.getRecords().isEmpty()) {
            return PageResult.empty(current, size);
        }

        List<DoctorDTO> doctors = doctorPage.getRecords();
        Map<Long, Availability> availabilityMap = loadAvailability(
                doctors.stream().map(DoctorDTO::getId).collect(Collectors.toSet()));
        Map<Long, String> hospitalNames = loadHospitalNames(
                doctors.stream().map(DoctorDTO::getHospitalId).collect(Collectors.toSet()));
        Map<Long, String> deptNames = loadDepartmentNames(
                doctors.stream().map(DoctorDTO::getDeptId).collect(Collectors.toSet()));

        List<ExpertVO> vos = doctors.stream()
                .map(doctor -> toExpertVO(doctor,
                        availabilityMap.get(doctor.getId()),
                        hospitalNames.get(doctor.getHospitalId()),
                        deptNames.get(doctor.getDeptId())))
                .collect(Collectors.toList());
        return PageResult.of(vos, doctorPage.getTotal(), doctorPage.getCurrent(), doctorPage.getSize());
    }

    /**
     * 未来可预约天数内，每个医生的最近可约日期和剩余号源
     */
    private Map<Long, Availability> loadAvailability(Collection<Long> doctorIds) {
        List<Long> ids = doctorIds.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        LocalDate today = LocalDate.now();
        LocalDate end = today.plusDays(Math.max(1, configResolver.appointDays(appointDays)) - 1L);

        List<Schedule> schedules = scheduleMapper.selectList(Wrappers.<Schedule>lambdaQuery()
                .in(Schedule::getDoctorId, ids)
                .eq(Schedule::getStatus, SCHEDULE_RELEASED)
                .between(Schedule::getWorkDate, today, end)
                .orderByAsc(Schedule::getWorkDate)
                .orderByAsc(Schedule::getPeriod));

        Map<Long, Availability> result = new HashMap<>();
        for (Schedule schedule : schedules) {
            int remaining = Math.max(0, nvl(schedule.getTotalQuota()) - nvl(schedule.getBookedCount()));
            Availability availability = result.computeIfAbsent(schedule.getDoctorId(), key -> new Availability());
            availability.remaining += remaining;
            if (remaining > 0 && (availability.nextDate == null
                    || schedule.getWorkDate().isBefore(availability.nextDate))) {
                availability.nextDate = schedule.getWorkDate();
            }
        }
        return result;
    }

    private ExpertVO toExpertVO(DoctorDTO doctor, Availability availability,
                                String hospitalName, String deptName) {
        ExpertVO vo = new ExpertVO();
        vo.setDoctorId(doctor.getId());
        vo.setDoctorName(doctor.getDoctorName());
        vo.setDoctorTitleCode(doctor.getTitleCode());
        vo.setDoctorTitleName(QueryDict.titleName(doctor.getTitleCode()));
        vo.setAvatarUrl(doctor.getAvatarUrl());
        vo.setSpecialty(doctor.getSpecialty());
        vo.setHospitalId(doctor.getHospitalId());
        vo.setHospitalName(hospitalName);
        vo.setDeptId(doctor.getDeptId());
        vo.setDeptName(deptName);
        vo.setRegFeeCent(doctor.getRegFeeCent());
        vo.setRegFeeYuan(toYuan(doctor.getRegFeeCent()));
        if (availability == null || availability.remaining <= 0 || availability.nextDate == null) {
            vo.setNextAvailableDate(null);
            vo.setRemainingCount(0);
            vo.setAvailable(false);
        } else {
            vo.setNextAvailableDate(availability.nextDate);
            vo.setRemainingCount(availability.remaining);
            vo.setAvailable(true);
        }
        return vo;
    }

    private ScheduleVO toScheduleVO(Schedule schedule, List<TimeSlot> slots, DoctorDTO doctor,
                                    String hospitalName, String deptName, boolean withSlots) {
        ScheduleVO vo = new ScheduleVO();
        vo.setId(schedule.getId());
        vo.setHospitalId(schedule.getHospitalId());
        vo.setHospitalName(hospitalName);
        vo.setDeptId(schedule.getDeptId());
        vo.setDeptName(deptName);
        vo.setDoctorId(schedule.getDoctorId());
        vo.setWorkDate(schedule.getWorkDate());
        vo.setWeekday(QueryDict.weekday(schedule.getWorkDate()));
        vo.setPeriod(schedule.getPeriod());
        vo.setPeriodName(QueryDict.periodName(schedule.getPeriod()));
        vo.setRegFeeCent(schedule.getRegFeeCent());
        vo.setRegFeeYuan(toYuan(schedule.getRegFeeCent()));
        vo.setTotalQuota(schedule.getTotalQuota());
        vo.setBookedCount(schedule.getBookedCount());
        int remaining = calcRemaining(schedule, slots);
        vo.setRemainingCount(remaining);
        vo.setStatus(schedule.getStatus());
        vo.setStatusName(QueryDict.scheduleStatusName(schedule.getStatus()));
        vo.setSoldOut(remaining <= 0);

        if (doctor != null) {
            vo.setDoctorName(doctor.getDoctorName());
            vo.setDoctorTitleCode(doctor.getTitleCode());
            vo.setDoctorTitleName(QueryDict.titleName(doctor.getTitleCode()));
            vo.setAvatarUrl(doctor.getAvatarUrl());
            vo.setSpecialty(doctor.getSpecialty());
        }
        vo.setSlots(withSlots
                ? (slots == null ? Collections.emptyList()
                        : slots.stream().map(this::toTimeSlotVO).collect(Collectors.toList()))
                : null);
        return vo;
    }

    private TimeSlotVO toTimeSlotVO(TimeSlot slot) {
        int quota = nvl(slot.getQuota());
        int used = nvl(slot.getUsedCount());
        int remaining = Math.max(0, quota - used);
        TimeSlotVO vo = new TimeSlotVO();
        vo.setId(slot.getId());
        vo.setStartTime(slot.getStartTime());
        vo.setEndTime(slot.getEndTime());
        vo.setTimeRange(QueryDict.timeRange(slot.getStartTime(), slot.getEndTime()));
        vo.setQuota(quota);
        vo.setUsedCount(used);
        vo.setRemainingCount(remaining);
        vo.setStatus(slot.getStatus());
        vo.setAvailable(Objects.equals(slot.getStatus(), 1) && remaining > 0);
        return vo;
    }

    /**
     * 剩余号源：优先按时段汇总，没有配置时段时回退到排班汇总值
     */
    private int calcRemaining(Schedule schedule, List<TimeSlot> slots) {
        if (slots != null && !slots.isEmpty()) {
            int remaining = 0;
            for (TimeSlot slot : slots) {
                if (Objects.equals(slot.getStatus(), 1)) {
                    remaining += Math.max(0, nvl(slot.getQuota()) - nvl(slot.getUsedCount()));
                }
            }
            return remaining;
        }
        return Math.max(0, nvl(schedule.getTotalQuota()) - nvl(schedule.getBookedCount()));
    }

    private Schedule requireBookableSchedule(Long scheduleId) {
        if (scheduleId == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "排班ID不能为空");
        }
        Schedule schedule = scheduleMapper.selectById(scheduleId);
        if (schedule == null) {
            throw new BusinessException(ReturnCodeEnum.SCHEDULE_NOT_FOUND);
        }
        if (!Objects.equals(schedule.getStatus(), SCHEDULE_RELEASED)) {
            throw new BusinessException(ReturnCodeEnum.SCHEDULE_NOT_FOUND, "该号源当前不可查询");
        }
        return schedule;
    }

    private Map<Long, List<TimeSlot>> loadSlotMap(Collection<Long> scheduleIds) {
        List<Long> ids = scheduleIds == null ? Collections.emptyList()
                : scheduleIds.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        List<TimeSlot> slots = timeSlotMapper.selectList(Wrappers.<TimeSlot>lambdaQuery()
                .in(TimeSlot::getScheduleId, ids)
                .orderByAsc(TimeSlot::getStartTime));
        return slots.stream().collect(Collectors.groupingBy(
                TimeSlot::getScheduleId, LinkedHashMap::new, Collectors.toList()));
    }

    /**
     * 批量补全医生资料；医生服务不可用时降级，不影响号源主数据
     */
    private Map<Long, DoctorDTO> loadDoctorMap(Collection<Long> doctorIds) {
        List<Long> ids = doctorIds == null ? Collections.emptyList()
                : doctorIds.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        try {
            ResultData<List<DoctorDTO>> resultData = doctorFeignApi.listByIds(ids);
            List<DoctorDTO> doctors = ResultDataUtils.getData(resultData);
            if (doctors == null || doctors.isEmpty()) {
                return Collections.emptyMap();
            }
            return doctors.stream().collect(Collectors.toMap(
                    DoctorDTO::getId, Function.identity(), (left, right) -> left));
        } catch (Exception e) {
            log.warn("批量查询医生信息失败，doctorIds={}", ids, e);
            return Collections.emptyMap();
        }
    }

    private DoctorDTO loadDoctor(Long doctorId) {
        if (doctorId == null) {
            return null;
        }
        try {
            return ResultDataUtils.getData(doctorFeignApi.getById(doctorId));
        } catch (Exception e) {
            log.warn("查询医生信息失败，doctorId={}", doctorId, e);
            return null;
        }
    }

    private Map<Long, String> loadHospitalNames(Collection<Long> hospitalIds) {
        List<Long> ids = hospitalIds == null ? Collections.emptyList()
                : hospitalIds.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        return hospitalMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(
                        Hospital::getId,
                        hospital -> hospital.getName() == null ? "" : hospital.getName(),
                        (left, right) -> left));
    }

    private Map<Long, String> loadDepartmentNames(Collection<Long> deptIds) {
        List<Long> ids = deptIds == null ? Collections.emptyList()
                : deptIds.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        return departmentMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(
                        Department::getId,
                        department -> department.getDeptName() == null ? "" : department.getDeptName(),
                        (left, right) -> left));
    }

    /**
     * 统一处理日期范围：不传默认今天起 appointDays 天，最多查 30 天
     */
    private DateRange resolveRange(LocalDate workDate, LocalDate startDate, LocalDate endDate) {
        LocalDate today = LocalDate.now();
        if (workDate != null) {
            if (workDate.isBefore(today)) {
                throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "只能查询今天及以后的号源");
            }
            return new DateRange(workDate, workDate);
        }

        LocalDate start = startDate == null ? today : startDate;
        if (start.isBefore(today)) {
            start = today;
        }
        LocalDate end = endDate == null
                ? start.plusDays(Math.max(1, configResolver.appointDays(appointDays)) - 1L)
                : endDate;
        if (end.isBefore(start)) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "结束日期不能早于开始日期");
        }
        if (end.isAfter(start.plusDays(MAX_QUERY_DAYS - 1L))) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR,
                    "查询日期范围不能超过" + MAX_QUERY_DAYS + "天");
        }
        return new DateRange(start, end);
    }

    private long normalizePageNum(Long pageNum) {
        return pageNum == null || pageNum < 1 ? 1L : pageNum;
    }

    private long normalizePageSize(Long pageSize, int defaultSize) {
        if (pageSize == null || pageSize < 1) {
            return defaultSize;
        }
        return Math.min(pageSize, MAX_PAGE_SIZE);
    }

    private BigDecimal toYuan(Integer cents) {
        int value = cents == null ? 0 : cents;
        return BigDecimal.valueOf(value).movePointLeft(2).setScale(2, RoundingMode.HALF_UP);
    }

    private int nvl(Integer value) {
        return value == null ? 0 : value;
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    /**
     * 日期区间（闭区间）
     */
    private record DateRange(LocalDate start, LocalDate end) {
    }

    /**
     * 医生可约情况
     */
    private static final class Availability {
        private LocalDate nextDate;
        private int remaining;
    }
}
