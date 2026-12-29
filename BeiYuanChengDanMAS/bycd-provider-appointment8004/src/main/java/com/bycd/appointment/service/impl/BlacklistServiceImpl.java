package com.bycd.appointment.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.bycd.apis.UserInternalFeignApi;
import com.bycd.appointment.config.AppointmentConfigResolver;
import com.bycd.appointment.entity.Appointment;
import com.bycd.appointment.entity.Blacklist;
import com.bycd.appointment.entity.ViolationRecord;
import com.bycd.appointment.mapper.AppointmentMapper;
import com.bycd.appointment.mapper.BlacklistMapper;
import com.bycd.appointment.mapper.ViolationRecordMapper;
import com.bycd.appointment.service.BlacklistService;
import com.bycd.appointment.support.AppointmentEnricher;
import com.bycd.appointment.vo.BlacklistStatusVO;
import com.bycd.util.ResultDataUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * @author 贝利亚大王
 * @desc 黑名单状态查询实现。
 *
 * <p><b>口径必须与下单校验一致</b>：生效条件同样是
 * {@code status=1 AND start_at <= now <= end_at}，
 * 否则会出现"页面说没被拉黑，下单却提示黑名单"的矛盾。</p>
 *
 * @date 2026/11/15 23:34
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BlacklistServiceImpl implements BlacklistService {

    /** 违约记录最多展示条数 */
    private static final int VIOLATION_LIMIT = 50;
    /** 历史黑名单最多展示条数 */
    private static final int HISTORY_LIMIT = 10;
    /** 违约记录状态：1 有效 */
    private static final int VIOLATION_VALID = 1;

    private final BlacklistMapper blacklistMapper;
    private final ViolationRecordMapper violationRecordMapper;
    private final AppointmentMapper appointmentMapper;
    private final UserInternalFeignApi userInternalFeignApi;
    private final AppointmentEnricher enricher;
    private final AppointmentConfigResolver configResolver;

    @Override
    public BlacklistStatusVO myStatus() {
        Long accountId = StpUtil.getLoginIdAsLong();
        Long patientId = ResultDataUtils.getData(userInternalFeignApi.getPatientId(accountId));

        int threshold = configResolver.noShowThreshold();
        int windowDays = configResolver.violationWindowDays();
        int blacklistDays = configResolver.blacklistDays();

        BlacklistStatusVO vo = new BlacklistStatusVO();
        vo.setBanned(false);
        vo.setCanBook(true);
        vo.setViolations(List.of());
        vo.setHistory(List.of());
        vo.setViolationCountInWindow(0);
        vo.setRemainingViolations(threshold);
        vo.setRule(buildRule(threshold, windowDays, blacklistDays));

        if (patientId == null) {
            // 未实名：既不可能有违约记录，也谈不上拉黑
            return vo;
        }

        LocalDateTime now = LocalDateTime.now();

        // 1. 当前生效的黑名单
        Blacklist active = blacklistMapper.selectOne(Wrappers.<Blacklist>lambdaQuery()
                .eq(Blacklist::getPatientId, patientId)
                .eq(Blacklist::getStatus, 1)
                .le(Blacklist::getStartAt, now)
                .ge(Blacklist::getEndAt, now)
                .orderByDesc(Blacklist::getEndAt)
                .last("LIMIT 1"));
        if (active != null) {
            BlacklistStatusVO.Current current = new BlacklistStatusVO.Current();
            current.setId(active.getId());
            current.setViolationCount(active.getViolationCount());
            current.setReason(active.getReason());
            current.setStartAt(active.getStartAt());
            current.setEndAt(active.getEndAt());
            current.setRemainDays(remainDays(active.getEndAt(), now));

            vo.setBanned(true);
            vo.setCanBook(false);
            vo.setBannedReason(active.getReason());
            vo.setCurrent(current);
        }

        // 2. 统计窗口内的有效违约次数，算"还差几次"
        LocalDate windowStart = LocalDate.now().minusDays(windowDays);
        Long violationCount = violationRecordMapper.selectCount(
                Wrappers.<ViolationRecord>lambdaQuery()
                        .eq(ViolationRecord::getPatientId, patientId)
                        .eq(ViolationRecord::getStatus, VIOLATION_VALID)
                        .ge(ViolationRecord::getViolationDate, windowStart));
        int count = violationCount == null ? 0 : violationCount.intValue();
        vo.setViolationCountInWindow(count);
        vo.setRemainingViolations(Boolean.TRUE.equals(vo.getBanned())
                ? 0
                : Math.max(threshold - count, 0));

        // 3. 违约记录（含已撤销，前端可区分）
        List<ViolationRecord> violations = violationRecordMapper.selectList(
                Wrappers.<ViolationRecord>lambdaQuery()
                        .eq(ViolationRecord::getPatientId, patientId)
                        .orderByDesc(ViolationRecord::getViolationDate)
                        .orderByDesc(ViolationRecord::getId)
                        .last("LIMIT " + VIOLATION_LIMIT));
        vo.setViolations(toViolations(violations));

        // 4. 历史黑名单记录
        List<Blacklist> histories = blacklistMapper.selectList(
                Wrappers.<Blacklist>lambdaQuery()
                        .eq(Blacklist::getPatientId, patientId)
                        .orderByDesc(Blacklist::getStartAt)
                        .last("LIMIT " + HISTORY_LIMIT));
        vo.setHistory(toHistories(histories));

        return vo;
    }

    /* ==================== 组装 ==================== */

    private BlacklistStatusVO.Rule buildRule(int threshold, int windowDays, int blacklistDays) {
        BlacklistStatusVO.Rule rule = new BlacklistStatusVO.Rule();
        rule.setNoShowThreshold(threshold);
        rule.setViolationWindowDays(windowDays);
        rule.setBlacklistDays(blacklistDays);
        rule.setTip(windowDays + " 天内累计违约 "
                + threshold + " 次，将进入预约黑名单 "
                + blacklistDays + " 天");
        return rule;
    }

    /**
     * 批量补医院名与就诊人名，避免每条违约记录都远程调用
     */
    private List<BlacklistStatusVO.Violation> toViolations(List<ViolationRecord> records) {
        if (records == null || records.isEmpty()) {
            return List.of();
        }

        // 预约单号
        List<Long> appointmentIds = records.stream()
                .map(ViolationRecord::getAppointmentId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, String> appointmentNos = new HashMap<>();
        if (!appointmentIds.isEmpty()) {
            appointmentMapper.selectList(Wrappers.<Appointment>lambdaQuery()
                            .select(Appointment::getId, Appointment::getAppointmentNo)
                            .in(Appointment::getId, appointmentIds))
                    .forEach(appointment -> appointmentNos.put(
                            appointment.getId(), appointment.getAppointmentNo()));
        }

        // 医院名 / 就诊人名：各一次批量调用，拿不到就留空
        Map<Long, String> hospitalNames = new HashMap<>();
        enricher.hospitalsByIds(records.stream()
                        .map(ViolationRecord::getHospitalId).toList())
                .forEach((hospitalId, hospital) -> hospitalNames.put(hospitalId, hospital.getName()));

        Map<Long, String> personNames = new HashMap<>();
        enricher.visitPersonsByIds(records.stream()
                        .map(ViolationRecord::getVisitPersonId).toList())
                .forEach((personId, person) -> personNames.put(personId, person.getPersonName()));

        return records.stream().map(record -> {
            BlacklistStatusVO.Violation violation = new BlacklistStatusVO.Violation();
            violation.setId(record.getId());
            violation.setAppointmentId(record.getAppointmentId());
            violation.setAppointmentNo(appointmentNos.get(record.getAppointmentId()));
            violation.setHospitalId(record.getHospitalId());
            violation.setHospitalName(hospitalNames.get(record.getHospitalId()));
            violation.setVisitPersonId(record.getVisitPersonId());
            violation.setVisitPersonName(personNames.get(record.getVisitPersonId()));
            violation.setViolationDate(record.getViolationDate());
            violation.setStatus(record.getStatus());
            violation.setStatusDesc(Objects.equals(record.getStatus(), VIOLATION_VALID)
                    ? "有效" : "已撤销");
            violation.setRevoked(!Objects.equals(record.getStatus(), VIOLATION_VALID));
            violation.setRevokeReason(record.getRevokeReason());
            return violation;
        }).toList();
    }

    private List<BlacklistStatusVO.History> toHistories(List<Blacklist> records) {
        if (records == null || records.isEmpty()) {
            return List.of();
        }
        return records.stream().map(record -> {
            BlacklistStatusVO.History history = new BlacklistStatusVO.History();
            history.setId(record.getId());
            history.setViolationCount(record.getViolationCount());
            history.setReason(record.getReason());
            history.setStartAt(record.getStartAt());
            history.setEndAt(record.getEndAt());
            history.setStatus(record.getStatus());
            history.setStatusDesc(Objects.equals(record.getStatus(), 1) ? "生效" : "已解除");
            history.setReleaseAt(record.getReleaseAt());
            history.setReleaseReason(record.getReleaseReason());
            return history;
        }).toList();
    }

    /**
     * 剩余天数：不足一天按 1 天算，已过期返回 0
     */
    private Long remainDays(LocalDateTime endAt, LocalDateTime now) {
        if (endAt == null) {
            return 0L;
        }
        if (!endAt.isAfter(now)) {
            return 0L;
        }
        long minutes = Duration.between(now, endAt).toMinutes();
        long days = minutes / (24 * 60);
        return minutes % (24 * 60) > 0 ? days + 1 : Math.max(days, 1);
    }
}
