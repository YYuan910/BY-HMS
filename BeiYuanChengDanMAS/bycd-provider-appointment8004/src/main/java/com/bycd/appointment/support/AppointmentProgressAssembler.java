package com.bycd.appointment.support;

import com.bycd.appointment.config.AppointmentConfigResolver;
import com.bycd.appointment.entity.Appointment;
import com.bycd.appointment.entity.AppointmentLog;
import com.bycd.appointment.enums.AppointmentStatus;
import com.bycd.appointment.enums.AppointmentStatusGroup;
import com.bycd.appointment.vo.AppointmentProgressVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * @author 贝利亚大王
 * @desc 订单状态跟踪组装器：把预约单 + 状态流水翻译成可渲染的进度时间轴。
 *
 * <p>时间轴不是简单罗列流水，而是按"正常就诊流程"画骨架：
 * 预约成功 → 已取号 → 已就诊 → 可评价。再用真实时间把每个节点标成
 * DONE / CURRENT / PENDING；如果订单中途终止（退号/违约/取消），
 * 骨架在终止点被截断，并把终止节点标成 TERMINATED。</p>
 *
 * <p>时间来源：优先用流水里的真实时间（用户实际几点取的号），
 * 没有流水时退回预约单上的字段（checkinAt / visitAt），保证历史数据也能展示。</p>
 *
 * @date 2026/11/15 21:50
 */
@Component
@RequiredArgsConstructor
public class AppointmentProgressAssembler {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private final AppointmentConfigResolver configResolver;

    /**
     * 组装进度时间轴。
     *
     * @param appointment 预约单
     * @param logs        该预约单的状态流水，按时间正序；可为空
     */
    public AppointmentProgressVO assemble(Appointment appointment, List<AppointmentLog> logs) {
        AppointmentStatus status = AppointmentStatus.of(appointment.getStatus());
        List<AppointmentProgressVO.Node> nodes = new ArrayList<>();

        // 1. 预约成功：一定有，时间取下单时间
        nodes.add(AppointmentProgressVO.Node.of(
                "CREATED", "预约成功",
                "已锁定号源，请按时到院",
                appointment.getCreatedAt(),
                "DONE"));

        if (status == null) {
            // 脏数据兜底：只展示下单节点
            return buildResult(appointment, null, nodes);
        }

        // 2. 按状态分两条路：正常流程 / 中途终止
        switch (status) {
            case WAITING -> {
                nodes.add(AppointmentProgressVO.Node.of(
                        "CHECKED_IN", "到院取号",
                        "最晚 " + formatTime(checkinDeadline(appointment)) + " 前取号，逾期按违约处理",
                        null, "CURRENT"));
                nodes.add(AppointmentProgressVO.Node.of(
                        "VISITED", "医生接诊", "按叫号顺序就诊", null, "PENDING"));
                nodes.add(AppointmentProgressVO.Node.of(
                        "REVIEWABLE", "就诊评价", "就诊完成后可评价", null, "PENDING"));
            }
            case CHECKED_IN -> {
                nodes.add(AppointmentProgressVO.Node.of(
                        "CHECKED_IN", "到院取号",
                        "已完成取号，请到候诊区等待叫号",
                        checkinTime(appointment, logs), "DONE"));
                nodes.add(AppointmentProgressVO.Node.of(
                        "VISITED", "医生接诊", "请留意叫号，过号需重新排队", null, "CURRENT"));
                nodes.add(AppointmentProgressVO.Node.of(
                        "REVIEWABLE", "就诊评价", "就诊完成后可评价", null, "PENDING"));
            }
            case VISITED -> {
                nodes.add(AppointmentProgressVO.Node.of(
                        "CHECKED_IN", "到院取号",
                        "已完成取号",
                        checkinTime(appointment, logs), "DONE"));
                nodes.add(AppointmentProgressVO.Node.of(
                        "VISITED", "医生接诊",
                        "本次就诊已完成",
                        visitTime(appointment, logs), "DONE"));
                nodes.add(AppointmentProgressVO.Node.of(
                        "REVIEWABLE", "就诊评价", "可对本次就诊进行评价", null, "CURRENT"));
            }
            case CANCELLED -> addTerminatedPath(appointment, logs, nodes, "CANCELLED", "已退号",
                    appointment.getCancelReason() == null ? "用户主动退号，号源已释放"
                            : "退号原因：" + appointment.getCancelReason());
            case NO_SHOW -> addTerminatedPath(appointment, logs, nodes, "NO_SHOW", "已违约",
                    "超过最晚取号时间未取号，记一次违约");
            case CLOSED -> addTerminatedPath(appointment, logs, nodes, "CLOSED", "已取消",
                    appointment.getCancelReason() == null ? "本次预约已取消"
                            : "取消原因：" + appointment.getCancelReason());
            default -> {
                // 不应到达
            }
        }

        return buildResult(appointment, status, nodes);
    }

    /**
     * 终止流程：只保留已经真实发生的节点，再追加终止节点。
     * 已取号后才终止的（理论上只有管理端能操作），把取号节点也保留下来。
     */
    private void addTerminatedPath(Appointment appointment, List<AppointmentLog> logs,
                                   List<AppointmentProgressVO.Node> nodes,
                                   String code, String title, String description) {
        LocalDateTime checkinAt = checkinTime(appointment, logs);
        if (checkinAt != null) {
            nodes.add(AppointmentProgressVO.Node.of(
                    "CHECKED_IN", "到院取号", "已完成取号", checkinAt, "DONE"));
        }
        LocalDateTime endTime = appointment.getCancelAt() != null
                ? appointment.getCancelAt()
                : lastLogTime(logs);
        nodes.add(AppointmentProgressVO.Node.of(code, title, description, endTime, "TERMINATED"));
    }

    private AppointmentProgressVO buildResult(Appointment appointment, AppointmentStatus status,
                                              List<AppointmentProgressVO.Node> nodes) {
        // 整个对象共用同一个"现在"，否则 tip 与倒计时可能差几秒，前端算出来的显示会打架
        LocalDateTime now = LocalDateTime.now();

        AppointmentProgressVO vo = new AppointmentProgressVO();
        vo.setAppointmentNo(appointment.getAppointmentNo());
        vo.setStatus(appointment.getStatus());
        vo.setStatusDesc(status == null ? "未知" : status.getDesc());
        vo.setStatusGroup(status == null ? null : AppointmentStatusGroup.nameOfStatus(appointment.getStatus()));
        vo.setFinished(status == null || status.isFinal());
        vo.setSlotStartAt(appointment.getSlotStartAt());
        vo.setTip(buildTip(appointment, status, now));
        vo.setMinutesToVisit(minutesUntil(appointment.getSlotStartAt(), now));
        vo.setMinutesToCheckinDeadline(status == AppointmentStatus.WAITING
                ? minutesUntil(checkinDeadline(appointment), now)
                : null);

        // 有时间的节点在前，没时间的保持流程顺序，避免前端时间轴乱序
        nodes.sort(Comparator.comparing(AppointmentProgressVO.Node::getTime,
                Comparator.nullsLast(Comparator.naturalOrder())));
        vo.setNodes(nodes);
        return vo;
    }

    /**
     * 一句话状态说明，前端直接展示在详情页顶部
     */
    private String buildTip(Appointment appointment, AppointmentStatus status, LocalDateTime now) {
        if (status == null) {
            return "预约状态异常，请联系客服";
        }
        return switch (status) {
            case WAITING -> {
                LocalDateTime deadline = checkinDeadline(appointment);
                if (deadline == null) {
                    yield "请按时到院取号";
                }
                // 已过最晚取号时间但定时任务还没跑到：不能还提示"请在X前取号"
                yield now.isAfter(deadline)
                        ? "已超过最晚取号时间，系统将判定违约"
                        : "请在 " + formatTime(deadline) + " 前到院取号，取号密码见详情";
            }
            case CHECKED_IN -> "已取号，请到候诊区等待叫号";
            case VISITED -> "本次就诊已完成，欢迎评价";
            case CANCELLED -> "已退号，号源已释放，可重新预约";
            case NO_SHOW -> "已违约，累计违约将进入预约黑名单";
            case CLOSED -> "本次预约已取消";
        };
    }

    /* ==================== 时间规则（唯一口径） ==================== */

    /**
     * 最晚取号时间 = 就诊时段结束时间。
     * 超过这个点还没取号就算违约，与 {@code AppointmentNoShowJob} 的判定口径保持一致。
     */
    public LocalDateTime checkinDeadline(Appointment appointment) {
        return appointment.getSlotEndAt();
    }

    /**
     * 退号截止时间 = 就诊开始时间 - 配置的可退小时数
     */
    public LocalDateTime cancelDeadline(Appointment appointment) {
        if (appointment.getSlotStartAt() == null) {
            return null;
        }
        return appointment.getSlotStartAt().minusHours(configResolver.cancelDeadlineHours());
    }

    /**
     * 取号窗口开始时间 = 就诊当天 00:00
     */
    public LocalDateTime checkinOpenAt(Appointment appointment) {
        if (appointment.getVisitDate() != null) {
            return appointment.getVisitDate().atStartOfDay();
        }
        return appointment.getSlotStartAt();
    }

    /**
     * 是否还能取号：待就诊，且当前时间落在 [就诊当天 00:00, 就诊时段结束] 之间
     */
    public boolean canCheckin(Appointment appointment) {
        if (AppointmentStatus.of(appointment.getStatus()) != AppointmentStatus.WAITING) {
            return false;
        }
        LocalDateTime deadline = checkinDeadline(appointment);
        LocalDateTime start = checkinOpenAt(appointment);
        if (deadline == null || start == null) {
            return false;
        }
        LocalDateTime now = LocalDateTime.now();
        return !now.isBefore(start) && !now.isAfter(deadline);
    }

    /**
     * 是否还能退号：状态为待就诊，且未超过退号截止时间
     */
    public boolean canCancel(Appointment appointment) {
        if (AppointmentStatus.of(appointment.getStatus()) != AppointmentStatus.WAITING) {
            return false;
        }
        LocalDateTime deadline = cancelDeadline(appointment);
        return deadline != null && !LocalDateTime.now().isAfter(deadline);
    }

    /**
     * 是否可评价：已就诊即可（评价时限由评价服务自己判断，避免两边口径打架）
     */
    public boolean canReview(Appointment appointment) {
        return AppointmentStatus.of(appointment.getStatus()) == AppointmentStatus.VISITED;
    }

    /* ==================== 时间辅助 ==================== */

    /**
     * 从流水里取"取号"发生的时间
     */
    private LocalDateTime checkinTime(Appointment appointment, List<AppointmentLog> logs) {
        if (appointment.getCheckinAt() != null) {
            return appointment.getCheckinAt();
        }
        return logTimeOf(logs, AppointmentStatus.CHECKED_IN);
    }

    /**
     * 从流水里取"接诊"发生的时间
     */
    private LocalDateTime visitTime(Appointment appointment, List<AppointmentLog> logs) {
        if (appointment.getVisitAt() != null) {
            return appointment.getVisitAt();
        }
        return logTimeOf(logs, AppointmentStatus.VISITED);
    }

    private LocalDateTime logTimeOf(List<AppointmentLog> logs, AppointmentStatus target) {
        if (logs == null || logs.isEmpty()) {
            return null;
        }
        return logs.stream()
                .filter(log -> log.getToStatus() != null && log.getToStatus() == target.getCode())
                .map(AppointmentLog::getCreatedAt)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    private LocalDateTime lastLogTime(List<AppointmentLog> logs) {
        if (logs == null || logs.isEmpty()) {
            return null;
        }
        return logs.stream()
                .map(AppointmentLog::getCreatedAt)
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder())
                .orElse(null);
    }

    /**
     * 距离目标时间还有多少分钟；目标时间为 null 返回 null，已过期为负数
     */
    private Long minutesUntil(LocalDateTime target, LocalDateTime now) {
        if (target == null) {
            return null;
        }
        return Duration.between(now, target).toMinutes();
    }

    private String formatTime(LocalDateTime time) {
        if (time == null) {
            return "--:--";
        }
        return TIME_FORMAT.format(time);
    }
}
