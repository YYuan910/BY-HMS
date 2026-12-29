package com.bycd.appointment.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.bycd.appointment.config.AppointmentProperties;
import com.bycd.appointment.entity.Appointment;
import com.bycd.appointment.entity.Blacklist;
import com.bycd.appointment.entity.ViolationRecord;
import com.bycd.appointment.mapper.AppointmentMapper;
import com.bycd.appointment.mapper.BlacklistMapper;
import com.bycd.appointment.mapper.PlatformMonitorMapper;
import com.bycd.appointment.mapper.ViolationRecordMapper;
import com.bycd.appointment.service.PlatformAdminService;
import com.bycd.dto.BlacklistCreateDTO;
import com.bycd.dto.BlacklistDTO;
import com.bycd.dto.DailyStatDTO;
import com.bycd.dto.HospitalStatDTO;
import com.bycd.dto.PlatformMonitorDTO;
import com.bycd.dto.ViolationRecordDTO;
import com.bycd.exception.BusinessException;
import com.bycd.result.ReturnCodeEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class PlatformAdminServiceImpl implements PlatformAdminService {

    private static final int LIST_LIMIT = 1000;
    private static final int MAX_DAYS = 365;

    private final BlacklistMapper blacklistMapper;
    private final ViolationRecordMapper violationRecordMapper;
    private final AppointmentMapper appointmentMapper;
    private final PlatformMonitorMapper platformMonitorMapper;
    private final AppointmentProperties properties;

    @Override
    public List<BlacklistDTO> listBlacklists(Integer status, Long patientId) {
        List<Blacklist> list = blacklistMapper.selectList(Wrappers.<Blacklist>lambdaQuery()
                .eq(status != null, Blacklist::getStatus, status)
                .eq(patientId != null, Blacklist::getPatientId, patientId)
                .orderByDesc(Blacklist::getCreatedAt)
                .orderByDesc(Blacklist::getId)
                .last("LIMIT " + LIST_LIMIT));
        return list.stream().map(this::toBlacklistDTO).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addBlacklist(BlacklistCreateDTO dto) {
        if (dto == null || dto.getPatientId() == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "用户ID不能为空");
        }
        if (dto.getDays() == null || dto.getDays() < 1 || dto.getDays() > 36500) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "封禁天数必须在 1 到 36500 之间");
        }
        String reason = StringUtils.hasText(dto.getReason()) ? dto.getReason().trim() : "平台管理员手动加入黑名单";
        LocalDateTime now = LocalDateTime.now();
        Long active = blacklistMapper.selectCount(Wrappers.<Blacklist>lambdaQuery()
                .eq(Blacklist::getPatientId, dto.getPatientId())
                .eq(Blacklist::getStatus, 1)
                .ge(Blacklist::getEndAt, now));
        if (active != null && active > 0) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "该用户已在黑名单中，请勿重复加入");
        }
        Long violations = violationRecordMapper.selectCount(Wrappers.<ViolationRecord>lambdaQuery()
                .eq(ViolationRecord::getPatientId, dto.getPatientId())
                .eq(ViolationRecord::getStatus, 1)
                .ge(ViolationRecord::getViolationDate,
                        LocalDate.now().minusDays(properties.getViolationWindowDays())));
        Blacklist blacklist = new Blacklist();
        blacklist.setPatientId(dto.getPatientId());
        blacklist.setViolationCount(violations == null ? 0 : violations.intValue());
        blacklist.setReason(reason);
        blacklist.setStartAt(now);
        blacklist.setEndAt(now.plusDays(dto.getDays()));
        blacklist.setStatus(1);
        blacklist.setOperatorId(dto.getOperatorId() == null ? 0L : dto.getOperatorId());
        blacklistMapper.insert(blacklist);
        return blacklist.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void releaseBlacklist(Long id, String reason, Long operatorId) {
        Blacklist blacklist = blacklistMapper.selectById(id);
        if (blacklist == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "黑名单记录不存在");
        }
        if (!Objects.equals(blacklist.getStatus(), 1)) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "该记录已解除，无需重复操作");
        }
        String releaseReason = StringUtils.hasText(reason) ? reason.trim() : "平台管理员手动解除";
        Blacklist update = new Blacklist();
        update.setId(id);
        update.setStatus(0);
        update.setReleaseAt(LocalDateTime.now());
        update.setReleaseReason(releaseReason);
        update.setOperatorId(operatorId == null ? blacklist.getOperatorId() : operatorId);
        blacklistMapper.updateById(update);
    }

    @Override
    public List<ViolationRecordDTO> listViolations(Long patientId, Integer status) {
        List<ViolationRecord> records = violationRecordMapper.selectList(Wrappers.<ViolationRecord>lambdaQuery()
                .eq(patientId != null, ViolationRecord::getPatientId, patientId)
                .eq(status != null, ViolationRecord::getStatus, status)
                .orderByDesc(ViolationRecord::getViolationDate)
                .orderByDesc(ViolationRecord::getId)
                .last("LIMIT " + LIST_LIMIT));
        Map<Long, String> appointmentNos = loadAppointmentNos(records);
        return records.stream().map(record -> {
            ViolationRecordDTO dto = new ViolationRecordDTO();
            dto.setId(record.getId());
            dto.setAppointmentId(record.getAppointmentId());
            dto.setAppointmentNo(appointmentNos.get(record.getAppointmentId()));
            dto.setPatientId(record.getPatientId());
            dto.setVisitPersonId(record.getVisitPersonId());
            dto.setHospitalId(record.getHospitalId());
            dto.setViolationDate(record.getViolationDate());
            dto.setStatus(record.getStatus());
            dto.setRevokeReason(record.getRevokeReason());
            dto.setRemark(record.getRemark());
            dto.setCreatedAt(record.getCreatedAt());
            return dto;
        }).toList();
    }

    @Override
    public PlatformMonitorDTO monitorOverview(Integer days, Long hospitalId) {
        int rangeDays = days == null ? 30 : Math.min(Math.max(days, 1), MAX_DAYS);
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(rangeDays - 1L);

        PlatformMonitorDTO overview = platformMonitorMapper.selectTotals(start, end, hospitalId);
        if (overview == null) {
            overview = new PlatformMonitorDTO();
        }
        int violationCount = nvl(platformMonitorMapper.countViolations(start, end, hospitalId));
        int total = nvl(overview.getTotalAppointments());
        int cancelled = nvl(overview.getCancelledCount());
        int closed = nvl(overview.getClosedCount());
        int noShow = nvl(overview.getNoShowCount());
        int visited = nvl(overview.getVisitedCount());
        int waiting = nvl(overview.getWaitingCount());
        int checkedIn = nvl(overview.getCheckedInCount());
        overview.setDays(rangeDays);
        overview.setStartDate(start);
        overview.setEndDate(end);
        overview.setTotalAppointments(total);
        overview.setCancelledCount(cancelled);
        overview.setClosedCount(closed);
        overview.setNoShowCount(noShow);
        overview.setVisitedCount(visited);
        overview.setWaitingCount(waiting);
        overview.setCheckedInCount(checkedIn);
        overview.setViolationCount(violationCount);
        overview.setCancelRate(rate(cancelled, total));
        overview.setViolationRate(rate(violationCount, total));
        overview.setActiveBlacklistCount(nvl(platformMonitorMapper.countActiveBlacklist(hospitalId)));

        Map<Long, HospitalStatDTO> hospitalMap = new LinkedHashMap<>();
        for (HospitalStatDTO stat : platformMonitorMapper.selectHospitalStats(start, end, hospitalId)) {
            hospitalMap.put(stat.getHospitalId(), stat);
        }
        for (HospitalStatDTO stat : platformMonitorMapper.selectHospitalViolations(start, end, hospitalId)) {
            HospitalStatDTO target = hospitalMap.computeIfAbsent(stat.getHospitalId(), id -> {
                HospitalStatDTO empty = new HospitalStatDTO();
                empty.setHospitalId(id);
                return empty;
            });
            target.setViolationCount(nvl(stat.getViolationCount()));
        }
        List<HospitalStatDTO> hospitalStats = new ArrayList<>();
        for (HospitalStatDTO stat : hospitalMap.values()) {
            int statTotal = nvl(stat.getTotalAppointments());
            stat.setTotalAppointments(statTotal);
            stat.setCancelledCount(nvl(stat.getCancelledCount()));
            stat.setNoShowCount(nvl(stat.getNoShowCount()));
            stat.setVisitedCount(nvl(stat.getVisitedCount()));
            stat.setClosedCount(nvl(stat.getClosedCount()));
            stat.setViolationCount(nvl(stat.getViolationCount()));
            stat.setCancelRate(rate(stat.getCancelledCount(), statTotal));
            stat.setViolationRate(rate(stat.getViolationCount(), statTotal));
            hospitalStats.add(stat);
        }
        hospitalStats.sort((left, right) -> Integer.compare(
                nvl(right.getTotalAppointments()), nvl(left.getTotalAppointments())));
        overview.setHospitalStats(hospitalStats);

        Map<LocalDate, DailyStatDTO> dailyMap = new LinkedHashMap<>();
        for (DailyStatDTO stat : platformMonitorMapper.selectDailyStats(start, end, hospitalId)) {
            stat.setTotalAppointments(nvl(stat.getTotalAppointments()));
            stat.setCancelledCount(nvl(stat.getCancelledCount()));
            stat.setNoShowCount(nvl(stat.getNoShowCount()));
            stat.setViolationCount(0);
            dailyMap.put(stat.getStatDate(), stat);
        }
        for (DailyStatDTO stat : platformMonitorMapper.selectDailyViolations(start, end, hospitalId)) {
            DailyStatDTO target = dailyMap.get(stat.getStatDate());
            if (target == null) {
                target = new DailyStatDTO();
                target.setStatDate(stat.getStatDate());
                target.setTotalAppointments(0);
                target.setCancelledCount(0);
                target.setNoShowCount(0);
                dailyMap.put(stat.getStatDate(), target);
            }
            target.setViolationCount(nvl(stat.getViolationCount()));
        }
        List<DailyStatDTO> dailyStats = new ArrayList<>(dailyMap.values());
        dailyStats.sort((left, right) -> left.getStatDate().compareTo(right.getStatDate()));
        overview.setDailyStats(dailyStats);
        return overview;
    }

    private Map<Long, String> loadAppointmentNos(List<ViolationRecord> records) {
        List<Long> appointmentIds = records.stream()
                .map(ViolationRecord::getAppointmentId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, String> result = new HashMap<>();
        if (appointmentIds.isEmpty()) {
            return result;
        }
        appointmentMapper.selectList(Wrappers.<Appointment>lambdaQuery()
                        .select(Appointment::getId, Appointment::getAppointmentNo)
                        .in(Appointment::getId, appointmentIds))
                .forEach(item -> result.put(item.getId(), item.getAppointmentNo()));
        return result;
    }

    private BlacklistDTO toBlacklistDTO(Blacklist blacklist) {
        BlacklistDTO dto = new BlacklistDTO();
        dto.setId(blacklist.getId());
        dto.setPatientId(blacklist.getPatientId());
        dto.setViolationCount(blacklist.getViolationCount());
        dto.setReason(blacklist.getReason());
        dto.setStartAt(blacklist.getStartAt());
        dto.setEndAt(blacklist.getEndAt());
        dto.setStatus(blacklist.getStatus());
        dto.setOperatorId(blacklist.getOperatorId());
        dto.setReleaseAt(blacklist.getReleaseAt());
        dto.setReleaseReason(blacklist.getReleaseReason());
        dto.setCreatedAt(blacklist.getCreatedAt());
        return dto;
    }

    private int nvl(Integer value) {
        return value == null ? 0 : value;
    }

    private Double rate(int numerator, int denominator) {
        if (denominator <= 0) {
            return 0.0;
        }
        return BigDecimal.valueOf(numerator * 100.0 / denominator)
                .setScale(2, RoundingMode.HALF_UP)
                .doubleValue();
    }
}
