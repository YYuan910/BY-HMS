package com.bycd.appointment.support;

import com.bycd.appointment.entity.Appointment;
import com.bycd.appointment.entity.AppointmentLog;
import com.bycd.appointment.enums.AppointmentStatus;
import com.bycd.appointment.enums.AppointmentStatusGroup;
import com.bycd.appointment.vo.AppointmentDetailVO;
import com.bycd.appointment.vo.AppointmentListItemVO;
import com.bycd.appointment.vo.AppointmentLogVO;
import com.bycd.dto.DepartmentDTO;
import com.bycd.dto.DoctorDTO;
import com.bycd.dto.HospitalDTO;
import com.bycd.dto.VisitPersonDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * @author 贝利亚大王
 * @desc 预约单 → 展示对象的组装器。
 *
 * <p>把"实体 + 下游快照 + 状态机判断"揉成一个前端可直接渲染的对象，
 * Service 只负责取数与鉴权，不再关心字段怎么拼。</p>
 *
 * @date 2026/11/15 21:55
 */
@Component
@RequiredArgsConstructor
public class AppointmentVoAssembler {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
    private static final String[] WEEKDAYS = {"周一", "周二", "周三", "周四", "周五", "周六", "周日"};

    private final AppointmentProgressAssembler progressAssembler;

    /* ==================== 列表 ==================== */

    public AppointmentListItemVO toListItem(Appointment appointment,
                                            AppointmentEnricher.Enrichment enrichment) {
        AppointmentListItemVO vo = new AppointmentListItemVO();
        vo.setId(appointment.getId());
        vo.setAppointmentNo(appointment.getAppointmentNo());
        vo.setHospitalId(appointment.getHospitalId());
        vo.setDeptId(appointment.getDeptId());
        vo.setDoctorId(appointment.getDoctorId());
        vo.setVisitPersonId(appointment.getVisitPersonId());
        vo.setVisitDate(appointment.getVisitDate());
        vo.setPeriod(appointment.getPeriod());
        vo.setPeriodDesc(periodDesc(appointment.getPeriod()));
        vo.setWeekday(weekday(appointment.getVisitDate()));
        vo.setSlotStartAt(appointment.getSlotStartAt());
        vo.setSlotEndAt(appointment.getSlotEndAt());
        vo.setTimeSlot(timeRange(appointment));
        vo.setQueueNo(appointment.getQueueNo());

        // 取号密码只在"待就诊/已取号"时随列表返回，退号/违约/取消后不再暴露
        AppointmentStatus itemStatus = AppointmentStatus.of(appointment.getStatus());
        boolean revealPickupCode = itemStatus == AppointmentStatus.WAITING
                || itemStatus == AppointmentStatus.CHECKED_IN;
        vo.setPickupCode(revealPickupCode ? appointment.getPickupCode() : null);

        vo.setFeeCent(appointment.getFeeCent());
        vo.setStatus(appointment.getStatus());
        vo.setStatusDesc(AppointmentStatus.descOf(appointment.getStatus()));
        vo.setStatusGroup(AppointmentStatusGroup.nameOfStatus(appointment.getStatus()));
        vo.setCanCancel(progressAssembler.canCancel(appointment));
        vo.setCanReview(progressAssembler.canReview(appointment));
        vo.setSource(appointment.getSource());
        vo.setCreatedAt(appointment.getCreatedAt());

        applyNames(vo, appointment, enrichment);
        return vo;
    }

    /**
     * 列表的名称字段：下游拿不到就留空，不阻塞列表
     */
    private void applyNames(AppointmentListItemVO vo, Appointment appointment,
                            AppointmentEnricher.Enrichment enrichment) {
        HospitalDTO hospital = enrichment.hospital(appointment.getHospitalId());
        vo.setHospitalName(hospital == null ? null : hospital.getName());

        DepartmentDTO department = enrichment.department(appointment.getDeptId());
        vo.setDeptName(department == null ? null : department.getDeptName());

        DoctorDTO doctor = enrichment.doctor(appointment.getDoctorId());
        if (doctor != null) {
            vo.setDoctorName(doctor.getDoctorName());
            vo.setDoctorTitle(doctor.getTitleName());
        }

        VisitPersonDTO person = enrichment.visitPerson(appointment.getVisitPersonId());
        vo.setVisitPersonName(person == null ? null : person.getPersonName());
    }

    /* ==================== 详情 ==================== */

    /**
     * @param revealPickupCode 是否返回取号密码。只有"待就诊/已取号"且本人查看时才为 true，
     *                         避免退号后仍能拿到密码在院内自助机上反复操作
     */
    public AppointmentDetailVO toDetail(Appointment appointment,
                                        AppointmentEnricher.Enrichment enrichment,
                                        List<AppointmentLog> logs,
                                        boolean revealPickupCode) {
        AppointmentDetailVO vo = new AppointmentDetailVO();

        // 预约单本体
        vo.setId(appointment.getId());
        vo.setAppointmentNo(appointment.getAppointmentNo());
        vo.setHospitalId(appointment.getHospitalId());
        vo.setDeptId(appointment.getDeptId());
        vo.setDoctorId(appointment.getDoctorId());
        vo.setPatientId(appointment.getPatientId());
        vo.setVisitPersonId(appointment.getVisitPersonId());
        vo.setScheduleId(appointment.getScheduleId());
        vo.setSlotId(appointment.getSlotId());
        vo.setVisitDate(appointment.getVisitDate());
        vo.setWeekday(weekday(appointment.getVisitDate()));
        vo.setPeriod(appointment.getPeriod());
        vo.setPeriodDesc(periodDesc(appointment.getPeriod()));
        vo.setTimeSlot(timeRange(appointment));
        vo.setSlotStartAt(appointment.getSlotStartAt());
        vo.setSlotEndAt(appointment.getSlotEndAt());
        vo.setQueueNo(appointment.getQueueNo());
        vo.setFeeCent(appointment.getFeeCent());
        vo.setStatus(appointment.getStatus());
        vo.setStatusDesc(AppointmentStatus.descOf(appointment.getStatus()));
        vo.setStatusGroup(AppointmentStatusGroup.nameOfStatus(appointment.getStatus()));
        vo.setSource(appointment.getSource());
        vo.setPickupCode(revealPickupCode ? appointment.getPickupCode() : null);

        // 关键时间
        vo.setCheckinAt(appointment.getCheckinAt());
        vo.setVisitAt(appointment.getVisitAt());
        vo.setCancelAt(appointment.getCancelAt());
        vo.setCancelReason(appointment.getCancelReason());
        vo.setCreatedAt(appointment.getCreatedAt());
        // 兼容评价服务的 createTime 字段名
        vo.setCreateTime(appointment.getCreatedAt());

        // 操作权限
        vo.setCanCancel(progressAssembler.canCancel(appointment));
        vo.setCanCheckin(progressAssembler.canCheckin(appointment));
        vo.setCanReview(progressAssembler.canReview(appointment));
        vo.setCancelDeadline(progressAssembler.cancelDeadline(appointment));
        vo.setCheckinDeadline(progressAssembler.checkinDeadline(appointment));

        // 医院 / 科室 / 医生 / 就诊人
        HospitalDTO hospital = enrichment.hospital(appointment.getHospitalId());
        if (hospital != null) {
            vo.setHospitalName(hospital.getName());
            vo.setHospitalAddress(hospital.getAddress());
            vo.setHospitalPhone(hospital.getPhone());
        }
        DepartmentDTO department = enrichment.department(appointment.getDeptId());
        if (department != null) {
            vo.setDeptName(department.getDeptName());
            vo.setDeptLocation(department.getLocation());
        }
        DoctorDTO doctor = enrichment.doctor(appointment.getDoctorId());
        if (doctor != null) {
            vo.setDoctorName(doctor.getDoctorName());
            vo.setDoctorTitle(doctor.getTitleName());
            vo.setDoctorSpecialty(doctor.getSpecialty());
        }
        VisitPersonDTO person = enrichment.visitPerson(appointment.getVisitPersonId());
        if (person != null) {
            vo.setVisitPersonName(person.getPersonName());
            vo.setVisitPersonIdCardMask(person.getIdCardMask());
            vo.setVisitPersonGender(person.getGender());
            vo.setVisitPersonGenderDesc(genderDesc(person.getGender()));
            vo.setVisitPersonPhone(person.getPhone());
            vo.setVisitPersonRelation(person.getRelation());
        }

        // 状态跟踪
        vo.setProgress(progressAssembler.assemble(appointment, logs));
        vo.setLogs(toLogVos(logs));

        return vo;
    }

    /* ==================== 流水 ==================== */

    public List<AppointmentLogVO> toLogVos(List<AppointmentLog> logs) {
        if (logs == null || logs.isEmpty()) {
            return List.of();
        }
        return logs.stream().map(this::toLogVo).toList();
    }

    private AppointmentLogVO toLogVo(AppointmentLog log) {
        AppointmentLogVO vo = new AppointmentLogVO();
        vo.setId(log.getId());
        vo.setAppointmentId(log.getAppointmentId());
        vo.setFromStatus(log.getFromStatus());
        vo.setFromStatusDesc(AppointmentStatus.descOf(log.getFromStatus()));
        vo.setToStatus(log.getToStatus());
        vo.setToStatusDesc(AppointmentStatus.descOf(log.getToStatus()));
        vo.setOperatorType(log.getOperatorType());
        vo.setOperatorTypeDesc(AppointmentLogVO.operatorTypeDesc(log.getOperatorType()));
        vo.setOperatorId(log.getOperatorId());
        vo.setOperatorName(log.getOperatorName());
        vo.setRemark(log.getRemark());
        vo.setCreatedAt(log.getCreatedAt());
        return vo;
    }

    /* ==================== 格式化 ==================== */

    public static String weekday(LocalDate date) {
        if (date == null) {
            return null;
        }
        return WEEKDAYS[date.getDayOfWeek().getValue() - 1];
    }

    public static String periodDesc(Integer period) {
        if (period == null) {
            return null;
        }
        return switch (period) {
            case 1 -> "上午";
            case 2 -> "下午";
            default -> null;
        };
    }

    public static String genderDesc(Integer gender) {
        if (gender == null) {
            return null;
        }
        return switch (gender) {
            case 1 -> "男";
            case 2 -> "女";
            default -> "未知";
        };
    }

    /**
     * 就诊时段文本，例如 09:00-09:30；缺失时为 null
     */
    public static String timeRange(Appointment appointment) {
        if (appointment.getSlotStartAt() == null || appointment.getSlotEndAt() == null) {
            return null;
        }
        return TIME_FORMAT.format(appointment.getSlotStartAt())
                + "-" + TIME_FORMAT.format(appointment.getSlotEndAt());
    }
}
