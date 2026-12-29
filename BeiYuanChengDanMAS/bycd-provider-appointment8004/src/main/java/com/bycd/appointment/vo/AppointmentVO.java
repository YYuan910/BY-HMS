package com.bycd.appointment.vo;

import com.bycd.appointment.entity.Appointment;
import com.bycd.appointment.enums.AppointmentStatus;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;


/**
 * @author Yuan
 * @desc 预约单展示对象
 * @date 2026/11/12 16:25
 */

@Data
public class AppointmentVO {

    private Long id;
    private String appointmentNo;
    private Long patientId;
    private Long hospitalId;
    private Long deptId;
    private Long doctorId;
    private Long scheduleId;
    private Long slotId;
    private Long visitPersonId;
    private LocalDate visitDate;
    private Integer period;
    private LocalDateTime slotStartAt;
    private LocalDateTime slotEndAt;
    private Integer queueNo;
    private String pickupCode;
    private Integer feeCent;
    private Integer status;
    private String statusDesc;
    private Integer source;
    private LocalDateTime createdAt;

    public static AppointmentVO from(Appointment a) {
        AppointmentVO vo = new AppointmentVO();
        vo.setId(a.getId());
        vo.setAppointmentNo(a.getAppointmentNo());
        vo.setPatientId(a.getPatientId());
        vo.setHospitalId(a.getHospitalId());
        vo.setDeptId(a.getDeptId());
        vo.setDoctorId(a.getDoctorId());
        vo.setScheduleId(a.getScheduleId());
        vo.setSlotId(a.getSlotId());
        vo.setVisitPersonId(a.getVisitPersonId());
        vo.setVisitDate(a.getVisitDate());
        vo.setPeriod(a.getPeriod());
        vo.setSlotStartAt(a.getSlotStartAt());
        vo.setSlotEndAt(a.getSlotEndAt());
        vo.setQueueNo(a.getQueueNo());
        vo.setPickupCode(a.getPickupCode());
        vo.setFeeCent(a.getFeeCent());
        vo.setStatus(a.getStatus());
        vo.setStatusDesc(statusDesc(a.getStatus()));
        vo.setSource(a.getSource());
        vo.setCreatedAt(a.getCreatedAt());
        return vo;
    }

    private static String statusDesc(Integer status) {
        if (status == null) {
            return null;
        }
        for (AppointmentStatus value : AppointmentStatus.values()) {
            if (value.getCode() == status) {
                return value.getDesc();
            }
        }
        return "未知";
    }
}