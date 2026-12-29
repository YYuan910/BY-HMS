package com.bycd.hospital.service.impl;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bycd.apis.DoctorFeignApi;
import com.bycd.dto.DoctorDTO;
import com.bycd.dto.DoctorQueryParam;
import com.bycd.exception.BusinessException;
import com.bycd.hospital.dto.HospitalScheduleCreateParam;
import com.bycd.hospital.dto.ScheduleAuditDto;
import com.bycd.hospital.dto.ScheduleBatchParam;
import com.bycd.hospital.dto.ScheduleImportRow;
import com.bycd.hospital.dto.ScheduleManageQueryParam;
import com.bycd.hospital.entity.Department;
import com.bycd.hospital.entity.Schedule;
import com.bycd.hospital.entity.TimeSlot;
import com.bycd.hospital.mapper.DepartmentMapper;
import com.bycd.hospital.mapper.ScheduleMapper;
import com.bycd.hospital.mapper.TimeSlotMapper;
import com.bycd.hospital.service.ScheduleManageService;
import com.bycd.hospital.support.ScheduleSlotFactory;
import com.bycd.hospital.vo.ScheduleImportResultVO;
import com.bycd.hospital.vo.ScheduleManageVO;
import com.bycd.result.PageResult;
import com.bycd.result.ReturnCodeEnum;
import com.bycd.util.ResultDataUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * @author Yuan
 * @desc 医院端排班管理实现
 * @date 2026/11/17 15:45
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ScheduleManageServiceImpl implements ScheduleManageService {

    /** 上午起始时间 */
    private static final LocalTime MORNING_START = LocalTime.of(9, 0);
    /** 下午起始时间 */
    private static final LocalTime AFTERNOON_START = LocalTime.of(14, 0);
    /** 每个时段 30 分钟 */
    private static final int SLOT_MINUTES = 30;
    /** 一个排班最多生成 6 个时段 */
    private static final int SLOTS_PER_PERIOD = 6;

    private final ScheduleMapper scheduleMapper;
    private final TimeSlotMapper timeSlotMapper;
    private final DepartmentMapper departmentMapper;
    private final DoctorFeignApi doctorFeignApi;
    private final ScheduleSlotFactory scheduleSlotFactory;

    @Override
    public PageResult<ScheduleManageVO> page(Long hospitalId, ScheduleManageQueryParam param) {
        if (hospitalId == null) {
            throw new BusinessException(ReturnCodeEnum.RC403);
        }
        long current = param.getPageNum() < 1 ? 1 : param.getPageNum();
        long size = param.getPageSize() < 1 ? 10 : Math.min(param.getPageSize(), 100);
        Integer status = param.getStatus() == null ? 0 : param.getStatus();

        Page<Schedule> page = scheduleMapper.selectPage(
                new Page<>(current, size),
                Wrappers.<Schedule>lambdaQuery()
                        .eq(Schedule::getHospitalId, hospitalId)
                        .eq(Schedule::getStatus, status)
                        .eq(param.getDoctorId() != null, Schedule::getDoctorId, param.getDoctorId())
                        .eq(param.getDeptId() != null, Schedule::getDeptId, param.getDeptId())
                        .eq(param.getWorkDate() != null, Schedule::getWorkDate, param.getWorkDate())
                        .orderByAsc(Schedule::getWorkDate)
                        .orderByAsc(Schedule::getId));

        List<Schedule> records = page.getRecords();
        Map<Long, DoctorDTO> doctorMap = loadDoctorMap(records);
        Map<Long, String> doctorNames = new HashMap<>();
        doctorMap.forEach((id, d) -> doctorNames.put(id, d.getDoctorName()));
        // 防御：只展示医生属于本院的排班，避免历史脏数据串院
        List<Schedule> visible = records.stream()
                .filter(s -> {
                    DoctorDTO d = doctorMap.get(s.getDoctorId());
                    return d == null || Objects.equals(d.getHospitalId(), hospitalId);
                })
                .toList();
        Map<Long, String> deptNames = loadDeptNames(visible);

        List<ScheduleManageVO> list = visible.stream()
                .map(s -> toVO(s, doctorNames, deptNames))
                .toList();
        return PageResult.of(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approve(Long hospitalId, Long scheduleId, ScheduleAuditDto dto, Long operatorId) {
        Schedule schedule = requirePending(hospitalId, scheduleId);
        scheduleSlotFactory.generate(schedule);

        scheduleMapper.update(null, Wrappers.<Schedule>lambdaUpdate()
                .eq(Schedule::getId, scheduleId)
                .eq(Schedule::getStatus, 0)
                .set(Schedule::getStatus, 1)
                .set(Schedule::getAuditBy, operatorId == null ? 0L : operatorId)
                .set(Schedule::getAuditAt, LocalDateTime.now())
                .set(Schedule::getAuditRemark,
                        dto == null || !StringUtils.hasText(dto.getRemark()) ? "复核通过" : dto.getRemark()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reject(Long hospitalId, Long scheduleId, ScheduleAuditDto dto, Long operatorId) {
        if (dto == null || !StringUtils.hasText(dto.getRemark())) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "请填写驳回原因");
        }
        requirePending(hospitalId, scheduleId);

        scheduleMapper.update(null, Wrappers.<Schedule>lambdaUpdate()
                .eq(Schedule::getId, scheduleId)
                .eq(Schedule::getStatus, 0)
                .set(Schedule::getStatus, 4)
                .set(Schedule::getAuditBy, operatorId == null ? 0L : operatorId)
                .set(Schedule::getAuditAt, LocalDateTime.now())
                .set(Schedule::getAuditRemark, dto.getRemark()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ScheduleImportResultVO importExcel(Long hospitalId, InputStream inputStream) {
        if (hospitalId == null) {
            throw new BusinessException(ReturnCodeEnum.RC403);
        }
        List<ScheduleImportRow> rows = EasyExcel.read(inputStream)
                .head(ScheduleImportRow.class)
                .sheet()
                .doReadSync();
        if (rows == null || rows.isEmpty()) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "Excel 没有数据");
        }
        if (rows.size() > 500) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "单次最多导入 500 行");
        }

        ScheduleImportResultVO result = new ScheduleImportResultVO();
        int rowNo = 1;
        for (ScheduleImportRow row : rows) {
            rowNo++;
            try {
                insertRow(hospitalId, row);
                result.setSuccessCount(result.getSuccessCount() + 1);
            } catch (Exception e) {
                result.setFailCount(result.getFailCount() + 1);
                result.getErrors().add("第 " + rowNo + " 行：" + e.getMessage());
            }
        }
        return result;
    }

    private void insertRow(Long hospitalId, ScheduleImportRow row) {
        if (row == null || !StringUtils.hasText(row.getDoctorCode())) {
            throw new IllegalArgumentException("医生工号不能为空");
        }
        if (!StringUtils.hasText(row.getDeptCode())) {
            throw new IllegalArgumentException("科室编码不能为空");
        }
        LocalDate workDate = parseDate(row.getWorkDate());
        if (workDate.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("出诊日期不能早于今天");
        }
        int period = parsePeriod(row.getPeriod());
        if (row.getTotalQuota() == null || row.getTotalQuota() <= 0) {
            throw new IllegalArgumentException("总号源必须大于 0");
        }
        int feeCent = row.getRegFeeYuan() == null ? 0 : (int) Math.round(row.getRegFeeYuan() * 100);

        Department dept = departmentMapper.selectOne(
                Wrappers.<Department>lambdaQuery()
                        .eq(Department::getHospitalId, hospitalId)
                        .eq(Department::getDeptCode, row.getDeptCode().trim())
                        .eq(Department::getStatus, 1)
                        .last("limit 1"));
        if (dept == null) {
            throw new IllegalArgumentException("科室编码不存在：" + row.getDeptCode());
        }

        DoctorDTO doctor = findDoctor(hospitalId, row.getDoctorCode().trim());
        if (doctor == null) {
            throw new IllegalArgumentException("医生工号不存在：" + row.getDoctorCode());
        }

        Long dup = scheduleMapper.selectCount(
                Wrappers.<Schedule>lambdaQuery()
                        .eq(Schedule::getDoctorId, doctor.getId())
                        .eq(Schedule::getWorkDate, workDate)
                        .eq(Schedule::getPeriod, period));
        if (dup != null && dup > 0) {
            throw new IllegalArgumentException("该医生当天该时段已有排班");
        }

        Schedule schedule = new Schedule();
        schedule.setHospitalId(hospitalId);
        schedule.setDeptId(dept.getId());
        schedule.setDoctorId(doctor.getId());
        schedule.setWorkDate(workDate);
        schedule.setPeriod(period);
        schedule.setRegFeeCent(feeCent);
        schedule.setTotalQuota(row.getTotalQuota());
        schedule.setBookedCount(0);
        schedule.setStatus(0);
        schedule.setSource(2);
        schedule.setRemark(row.getRemark());
        scheduleMapper.insert(schedule);
    }

    private LocalDate parseDate(String text) {
        if (!StringUtils.hasText(text)) {
            throw new IllegalArgumentException("出诊日期不能为空");
        }
        String value = text.trim();
        try {
            return LocalDate.parse(value, DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        } catch (Exception ignored) {
            // 继续尝试其它格式
        }
        try {
            return LocalDate.parse(value, DateTimeFormatter.ofPattern("yyyy/M/d"));
        } catch (Exception e) {
            throw new IllegalArgumentException("日期格式应为 yyyy-MM-dd：" + text);
        }
    }

    private int parsePeriod(String text) {
        if (!StringUtils.hasText(text)) {
            throw new IllegalArgumentException("时段不能为空");
        }
        String value = text.trim();
        if ("1".equals(value) || "上午".equals(value) || "AM".equalsIgnoreCase(value)) {
            return 1;
        }
        if ("2".equals(value) || "下午".equals(value) || "PM".equalsIgnoreCase(value)) {
            return 2;
        }
        throw new IllegalArgumentException("时段只能是上午/下午");
    }

    private DoctorDTO findDoctor(Long hospitalId, String doctorCode) {
        DoctorQueryParam param = new DoctorQueryParam();
        param.setHospitalId(hospitalId);
        param.setKeyword(doctorCode);
        param.setPageNum(1L);
        param.setPageSize(50L);
        List<DoctorDTO> doctors = ResultDataUtils.getData(doctorFeignApi.search(param)).getRecords();
        if (doctors == null) {
            return null;
        }
        return doctors.stream()
                .filter(d -> doctorCode.equalsIgnoreCase(d.getDoctorCode()))
                .findFirst()
                .orElse(null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void create(Long hospitalId, HospitalScheduleCreateParam param, Long operatorId) {
        if (hospitalId == null) {
            throw new BusinessException(ReturnCodeEnum.RC403);
        }
        if (param == null || param.getDoctorId() == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "请选择医生");
        }
        if (param.getWorkDate() == null || param.getWorkDate().isBefore(LocalDate.now())) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "出诊日期不能早于今天");
        }
        if (!Objects.equals(param.getPeriod(), 1) && !Objects.equals(param.getPeriod(), 2)) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "时段只能是上午或下午");
        }
        if (param.getTotalQuota() == null || param.getTotalQuota() <= 0) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "总号源必须大于 0");
        }

        DoctorDTO doctor = ResultDataUtils.getData(doctorFeignApi.getById(param.getDoctorId()));
        if (doctor == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "医生不存在");
        }
        if (!Objects.equals(doctor.getHospitalId(), hospitalId)) {
            throw new BusinessException(ReturnCodeEnum.RC403, "该医生不属于本院");
        }

        Long dup = scheduleMapper.selectCount(Wrappers.<Schedule>lambdaQuery()
                .eq(Schedule::getDoctorId, param.getDoctorId())
                .eq(Schedule::getWorkDate, param.getWorkDate())
                .eq(Schedule::getPeriod, param.getPeriod()));
        if (dup != null && dup > 0) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "该医生当天该时段已有排班");
        }

        Schedule schedule = new Schedule();
        schedule.setHospitalId(hospitalId);
        schedule.setDeptId(doctor.getDeptId());
        schedule.setDoctorId(doctor.getId());
        schedule.setWorkDate(param.getWorkDate());
        schedule.setPeriod(param.getPeriod());
        schedule.setRegFeeCent(param.getRegFeeCent() != null
                ? param.getRegFeeCent()
                : (doctor.getRegFeeCent() == null ? 0 : doctor.getRegFeeCent()));
        schedule.setTotalQuota(param.getTotalQuota());
        schedule.setBookedCount(0);
        schedule.setStatus(0);
        schedule.setSource(3);
        schedule.setRemark(param.getRemark());
        scheduleMapper.insert(schedule);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ScheduleImportResultVO batchAudit(Long hospitalId, ScheduleBatchParam param, boolean approve, Long operatorId) {
        if (hospitalId == null) {
            throw new BusinessException(ReturnCodeEnum.RC403);
        }
        if (param == null || param.getIds() == null || param.getIds().isEmpty()) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "请选择要操作的排班");
        }
        if (param.getIds().size() > 100) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "单次最多操作 100 条");
        }
        List<Long> ids = param.getIds().stream().filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "请选择要操作的排班");
        }
        if (!approve && !StringUtils.hasText(param.getRemark())) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "请填写驳回原因");
        }

        ScheduleAuditDto audit = new ScheduleAuditDto();
        audit.setRemark(param.getRemark());
        ScheduleImportResultVO result = new ScheduleImportResultVO();
        for (Long id : ids) {
            try {
                if (approve) {
                    approve(hospitalId, id, audit, operatorId);
                } else {
                    reject(hospitalId, id, audit, operatorId);
                }
                result.setSuccessCount(result.getSuccessCount() + 1);
            } catch (Exception e) {
                result.setFailCount(result.getFailCount() + 1);
                result.getErrors().add("排班#" + id + "：" + e.getMessage());
            }
        }
        return result;
    }

    /* ==================== 私有方法 ==================== */

    private Schedule requirePending(Long hospitalId, Long scheduleId) {
        if (hospitalId == null) {
            throw new BusinessException(ReturnCodeEnum.RC403);
        }
        Schedule schedule = scheduleMapper.selectById(scheduleId);
        if (schedule == null || !Objects.equals(schedule.getHospitalId(), hospitalId)) {
            throw new BusinessException(ReturnCodeEnum.SCHEDULE_NOT_FOUND);
        }
        if (!Objects.equals(schedule.getStatus(), 0)) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "该排班不是待复核状态");
        }
        return schedule;
    }

    /**
     * 按模板生成时段；已有段时不重复生成。
     */
    private void generateSlots(Schedule schedule) {
        Long exists = timeSlotMapper.selectCount(
                Wrappers.<TimeSlot>lambdaQuery().eq(TimeSlot::getScheduleId, schedule.getId()));
        if (exists != null && exists > 0) {
            return;
        }

        int total = schedule.getTotalQuota() == null ? 0 : schedule.getTotalQuota();
        if (total <= 0) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "排班总号源必须大于 0");
        }

        int count = Math.min(SLOTS_PER_PERIOD, total);
        int base = total / count;
        int remainder = total % count;
        LocalTime start = Objects.equals(schedule.getPeriod(), 1) ? MORNING_START : AFTERNOON_START;

        for (int i = 0; i < count; i++) {
            TimeSlot slot = new TimeSlot();
            slot.setScheduleId(schedule.getId());
            slot.setHospitalId(schedule.getHospitalId());
            slot.setDoctorId(schedule.getDoctorId());
            slot.setStartTime(start.plusMinutes((long) SLOT_MINUTES * i));
            slot.setEndTime(start.plusMinutes((long) SLOT_MINUTES * (i + 1)));
            slot.setQuota(base + (i == 0 ? remainder : 0));
            slot.setUsedCount(0);
            slot.setStatus(1);
            timeSlotMapper.insert(slot);
        }
    }

    private Map<Long, DoctorDTO> loadDoctorMap(List<Schedule> records) {
        Map<Long, DoctorDTO> map = new HashMap<>();
        List<Long> ids = records.stream().map(Schedule::getDoctorId).filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return map;
        }
        try {
            List<DoctorDTO> doctors = ResultDataUtils.getData(doctorFeignApi.listByIds(ids));
            if (doctors != null) {
                doctors.forEach(d -> map.put(d.getId(), d));
            }
        } catch (Exception e) {
            log.warn("查询医生信息失败", e);
        }
        return map;
    }

    private Map<Long, String> loadDeptNames(List<Schedule> records) {
        Map<Long, String> map = new HashMap<>();
        List<Long> ids = records.stream().map(Schedule::getDeptId).filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return map;
        }
        List<Department> departments = departmentMapper.selectBatchIds(ids);
        if (departments != null) {
            departments.forEach(d -> map.put(d.getId(), d.getDeptName()));
        }
        return map;
    }

    private ScheduleManageVO toVO(Schedule schedule, Map<Long, String> doctorNames,
                                  Map<Long, String> deptNames) {
        ScheduleManageVO vo = new ScheduleManageVO();
        vo.setId(schedule.getId());
        vo.setHospitalId(schedule.getHospitalId());
        vo.setDeptId(schedule.getDeptId());
        vo.setDeptName(deptNames.get(schedule.getDeptId()));
        vo.setDoctorId(schedule.getDoctorId());
        vo.setDoctorName(doctorNames.get(schedule.getDoctorId()));
        vo.setWorkDate(schedule.getWorkDate());
        vo.setPeriod(schedule.getPeriod());
        vo.setPeriodDesc(Objects.equals(schedule.getPeriod(), 1) ? "上午" : "下午");
        vo.setRegFeeCent(schedule.getRegFeeCent());
        vo.setTotalQuota(schedule.getTotalQuota());
        vo.setBookedCount(schedule.getBookedCount());
        vo.setStatus(schedule.getStatus());
        vo.setStatusDesc(statusDesc(schedule.getStatus()));
        vo.setSource(schedule.getSource());
        vo.setAuditRemark(schedule.getAuditRemark());
        vo.setAuditAt(schedule.getAuditAt());
        vo.setCreatedAt(schedule.getCreatedAt());
        vo.setSlotCount(timeSlotMapper.selectCount(
                Wrappers.<TimeSlot>lambdaQuery().eq(TimeSlot::getScheduleId, schedule.getId())));
        return vo;
    }

    private String statusDesc(Integer status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case 0 -> "待复核";
            case 1 -> "已放号";
            case 2 -> "已停诊";
            case 3 -> "已过期";
            default -> "";
        };
    }
}
