package com.bycd.appointment.support;

import com.bycd.appointment.vo.AppointmentDetailVO;
import com.bycd.dto.AppointmentDTO;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * @author 贝利亚大王
 * @desc 预约详情 → {@link AppointmentDTO}（服务间共享契约）。
 *
 * <p>只做字段搬运，不查库、不鉴权，鉴权由调用它的接口决定。</p>
 *
 * <p><b>字段语义必须与评价服务对齐</b>（{@code ReviewAppointmentDTO} 按 JSON 字段名读）：</p>
 * <ul>
 *     <li>{@code userId} / {@code patientId} 填下单单据的居民ID，评价服务靠它判断归属</li>
 *     <li>{@code appointmentDate} 与 {@code visitDate} 同值</li>
 *     <li>{@code status} 原样输出 1-6，评价侧靠 {@code ==3} 判断能否评价</li>
 * </ul>
 *
 * @date 2026/11/15 22:20
 */
@Component
public class AppointmentToDtoConverter {

    /**
     * @param detail 已组装好的详情，不能为 null
     */
    public AppointmentDTO toDto(AppointmentDetailVO detail) {
        AppointmentDTO dto = new AppointmentDTO();
        dto.setId(detail.getId());
        dto.setAppointmentNo(detail.getAppointmentNo());
        // 评价侧兼容读 userId，新代码读 patientId，两个都填
        dto.setUserId(detail.getPatientId());
        dto.setPatientId(detail.getPatientId());
        dto.setVisitPersonId(detail.getVisitPersonId());
        dto.setUserName(detail.getVisitPersonName());
        dto.setDoctorId(detail.getDoctorId());
        dto.setDoctorName(detail.getDoctorName());
        dto.setHospitalId(detail.getHospitalId());
        dto.setHospitalName(detail.getHospitalName());
        dto.setDeptId(detail.getDeptId());
        dto.setDeptName(detail.getDeptName());
        dto.setScheduleId(detail.getScheduleId());
        // 两个日期字段同值
        dto.setAppointmentDate(detail.getVisitDate());
        dto.setVisitDate(detail.getVisitDate());
        dto.setTimeSlot(detail.getTimeSlot());
        dto.setFee(toYuan(detail.getFeeCent()));
        dto.setStatus(detail.getStatus());
        dto.setRemark(detail.getCancelReason());
        dto.setCreateTime(detail.getCreatedAt());
        return dto;
    }

    /**
     * 分 → 元。库里存分是为了避免浮点误差，对外展示用元。
     */
    private BigDecimal toYuan(Integer feeCent) {
        return feeCent == null ? null : BigDecimal.valueOf(feeCent).movePointLeft(2);
    }
}
