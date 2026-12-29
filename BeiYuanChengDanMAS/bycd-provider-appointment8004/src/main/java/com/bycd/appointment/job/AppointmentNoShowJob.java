package com.bycd.appointment.job;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.bycd.appointment.config.AppointmentConfigResolver;
import com.bycd.appointment.entity.Appointment;
import com.bycd.appointment.entity.Blacklist;
import com.bycd.appointment.entity.ViolationRecord;
import com.bycd.appointment.enums.AppointmentStatus;
import com.bycd.appointment.mapper.AppointmentMapper;
import com.bycd.appointment.mapper.BlacklistMapper;
import com.bycd.appointment.mapper.ViolationRecordMapper;
import com.bycd.appointment.support.AppointmentStatusTransitioner;
import com.bycd.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * @author Yuan
 * @desc 超时未取号处理：标记违约、写违约记录、累计进黑名单
 * @date 2026/11/12 17:25
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AppointmentNoShowJob {

    private final AppointmentMapper appointmentMapper;
    private final ViolationRecordMapper violationRecordMapper;
    private final BlacklistMapper blacklistMapper;
    private final AppointmentConfigResolver configResolver;
    private final AppointmentStatusTransitioner statusTransitioner;

    /** 每 10 分钟扫一次 */
    @Scheduled(cron = "0 0/10 * * * ?")
    @Transactional(rollbackFor = Exception.class)
    public void markNoShow() {
        LocalDateTime now = LocalDateTime.now();
        List<Appointment> list = appointmentMapper.selectList(
                Wrappers.<Appointment>lambdaQuery()
                        .eq(Appointment::getStatus, AppointmentStatus.WAITING.getCode())
                        .lt(Appointment::getSlotEndAt, now)
                        .last("limit 200"));

        for (Appointment appointment : list) {
            // 状态机校验 + 条件更新 + 流水，统一走 transitioner；
            // 并发下被别人先改掉会抛状态错误，这里视为"已处理"直接跳过
            try {
                statusTransitioner.transition(
                        appointment.getId(),
                        AppointmentStatus.WAITING,
                        AppointmentStatus.NO_SHOW,
                        5, 0L, null,
                        "超时未取号，系统标记违约",
                        null);
            } catch (BusinessException e) {
                continue;
            }

            Long exist = violationRecordMapper.selectCount(
                    Wrappers.<ViolationRecord>lambdaQuery()
                            .eq(ViolationRecord::getAppointmentId, appointment.getId()));
            if (exist == null || exist == 0) {
                violationRecordMapper.insert(new ViolationRecord(
                        null,                           // id
                        appointment.getId(),            // appointmentId
                        appointment.getPatientId(),     // patientId
                        appointment.getVisitPersonId(), // visitPersonId
                        appointment.getHospitalId(),    // hospitalId
                        LocalDate.now(),                // violationDate
                        1,                              // status 有效
                        null,                           // revokeBy
                        null,                           // revokeAt
                        null,                           // revokeReason
                        null,                           // remark
                        null                            // createdAt
                ));
            }

            maybeBlacklist(appointment.getPatientId());
        }
    }

    private void maybeBlacklist(Long patientId) {
        LocalDateTime now = LocalDateTime.now();
        Long count = violationRecordMapper.selectCount(
                Wrappers.<ViolationRecord>lambdaQuery()
                        .eq(ViolationRecord::getPatientId, patientId)
                        .eq(ViolationRecord::getStatus, 1)
                        .ge(ViolationRecord::getViolationDate,
                                LocalDate.now().minusDays(configResolver.violationWindowDays())));
        if (count == null || count < configResolver.noShowThreshold()) {
            return;
        }

        Long active = blacklistMapper.selectCount(
                Wrappers.<Blacklist>lambdaQuery()
                        .eq(Blacklist::getPatientId, patientId)
                        .eq(Blacklist::getStatus, 1)
                        .ge(Blacklist::getEndAt, now));
        if (active != null && active > 0) {
            return;
        }

        blacklistMapper.insert(new Blacklist(
                null,                                         // id
                patientId,                                    // patientId
                count.intValue(),                             // violationCount
                "累计违约" + count + "次",                      // reason
                now,                                          // startAt
                now.plusDays(configResolver.blacklistDays()), // endAt
                1,                                            // status 生效
                0L,                                           // operatorId 系统
                null,                                         // releaseAt
                null,                                         // releaseReason
                null,                                         // createdAt
                null                                          // updatedAt
        ));
    }
}
