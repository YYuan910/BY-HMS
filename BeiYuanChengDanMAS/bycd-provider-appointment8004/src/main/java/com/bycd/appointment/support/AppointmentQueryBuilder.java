package com.bycd.appointment.support;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.bycd.appointment.dto.AppointmentListQueryDto;
import com.bycd.appointment.entity.Appointment;
import com.bycd.appointment.enums.AppointmentStatus;
import com.bycd.appointment.enums.AppointmentStatusGroup;
import com.bycd.exception.BusinessException;
import com.bycd.result.ReturnCodeEnum;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/**
 * @author 贝利亚大王
 * @desc 把列表查询参数翻译成 MyBatis-Plus 条件。
 *
 * <p>集中在这里的原因：筛选规则（分组展开、日期区间校验、排序默认值）
 * 散落在 Service 里容易口径不一致。</p>
 *
 * @date 2026/11/15 22:00
 */
@Component
public class AppointmentQueryBuilder {

    /** 排序：就诊时间正序（待就诊列表用它，最近要看的排前面） */
    public static final String SORT_SLOT_ASC = "SLOT_ASC";
    /** 排序：就诊时间倒序（已就诊/失效列表用它） */
    public static final String SORT_SLOT_DESC = "SLOT_DESC";
    /** 排序：下单时间倒序 */
    public static final String SORT_CREATED_DESC = "CREATED_DESC";

    /**
     * 构造查询条件。
     *
     * @param patientId 已确定的下单居民ID；为 null 时不追加归属条件（管理端场景）
     * @param query     前端传入的筛选条件，不能为 null
     */
    public LambdaQueryWrapper<Appointment> build(Long patientId, AppointmentListQueryDto query) {
        LambdaQueryWrapper<Appointment> wrapper = Wrappers.lambdaQuery();

        // 1. 归属：只能看自己的
        wrapper.eq(patientId != null, Appointment::getPatientId, patientId);

        // 2. 状态筛选：精确状态优先，其次状态分组
        applyStatus(wrapper, query);

        // 3. 日期筛选
        applyDate(wrapper, query);

        // 4. 其它维度
        wrapper.eq(query.getVisitPersonId() != null, Appointment::getVisitPersonId, query.getVisitPersonId());
        wrapper.eq(query.getHospitalId() != null, Appointment::getHospitalId, query.getHospitalId());

        // 关键字：预约单号 / 取号密码，两者都有唯一索引，模糊匹配也只扫少量行
        String keyword = trimToNull(query.getKeyword());
        if (keyword != null) {
            wrapper.and(w -> w.like(Appointment::getAppointmentNo, keyword)
                    .or()
                    .like(Appointment::getPickupCode, keyword));
        }

        // 5. 排序
        applySort(wrapper, query);

        return wrapper;
    }

    /* ==================== 状态 ==================== */

    private void applyStatus(LambdaQueryWrapper<Appointment> wrapper, AppointmentListQueryDto query) {
        Integer status = query.getStatus();
        if (status != null) {
            if (!AppointmentStatus.isValid(status)) {
                throw new BusinessException(ReturnCodeEnum.APPOINTMENT_STATUS_INVALID);
            }
            wrapper.eq(Appointment::getStatus, status);
            return;
        }

        String groupValue = trimToNull(query.getStatusGroup());
        if (groupValue == null) {
            return;
        }
        AppointmentStatusGroup group = AppointmentStatusGroup.parse(groupValue);
        if (group == null) {
            throw new BusinessException(ReturnCodeEnum.APPOINTMENT_STATUS_INVALID,
                    "状态分组仅支持 PENDING/VISITED/CANCELLED/NO_SHOW/CLOSED/INVALID/ALL");
        }
        if (group.isFiltering()) {
            List<Integer> codes = group.getCodes();
            if (codes.size() == 1) {
                // 单状态用 eq，能命中 status 前缀索引
                wrapper.eq(Appointment::getStatus, codes.get(0));
            } else {
                wrapper.in(Appointment::getStatus, codes);
            }
        }
    }

    /* ==================== 日期 ==================== */

    private void applyDate(LambdaQueryWrapper<Appointment> wrapper, AppointmentListQueryDto query) {
        LocalDate from = query.getVisitDateFrom();
        LocalDate to = query.getVisitDateTo();
        if (from != null && to != null && from.isAfter(to)) {
            throw new BusinessException(ReturnCodeEnum.APPOINTMENT_DATE_RANGE_INVALID);
        }

        String scope = trimToNull(query.getDateScope());
        // 两套日期参数同时传时语义冲突（TODAY 会覆盖显式区间），直接拒绝，
        // 比悄悄取其中一个更容易排查
        if (scope != null && (from != null || to != null)) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR,
                    "dateScope 与 visitDateFrom/visitDateTo 不能同时使用");
        }

        if (scope != null) {
            LocalDate today = LocalDate.now();
            switch (scope.toUpperCase(Locale.ROOT)) {
                case "TODAY" -> {
                    from = today;
                    to = today;
                }
                case "UPCOMING" -> from = today;
                case "HISTORY" -> to = today.minusDays(1);
                default -> throw new BusinessException(ReturnCodeEnum.PARAM_ERROR,
                        "dateScope 仅支持 TODAY/UPCOMING/HISTORY");
            }
        }

        wrapper.ge(from != null, Appointment::getVisitDate, from);
        wrapper.le(to != null, Appointment::getVisitDate, to);
    }

    /* ==================== 排序 ==================== */

    private void applySort(LambdaQueryWrapper<Appointment> wrapper, AppointmentListQueryDto query) {
        String sort = trimToNull(query.getSort());
        if (sort != null) {
            switch (sort.toUpperCase(Locale.ROOT)) {
                case SORT_SLOT_ASC -> {
                    wrapper.orderByAsc(Appointment::getSlotStartAt);
                    wrapper.orderByDesc(Appointment::getId);
                    return;
                }
                case SORT_SLOT_DESC -> {
                    wrapper.orderByDesc(Appointment::getSlotStartAt);
                    wrapper.orderByDesc(Appointment::getId);
                    return;
                }
                case SORT_CREATED_DESC -> {
                    wrapper.orderByDesc(Appointment::getCreatedAt);
                    wrapper.orderByDesc(Appointment::getId);
                    return;
                }
                default -> throw new BusinessException(ReturnCodeEnum.PARAM_ERROR,
                        "sort 仅支持 SLOT_ASC/SLOT_DESC/CREATED_DESC");
            }
        }

        // 没有显式排序时按状态给默认值：
        // 待就诊类看"快要去的那一单"，其它看"最近发生的那一单"
        Integer status = query.getStatus();
        boolean pending = status == null
                || status == AppointmentStatus.WAITING.getCode()
                || status == AppointmentStatus.CHECKED_IN.getCode();
        if (pending) {
            wrapper.orderByAsc(Appointment::getSlotStartAt);
        } else {
            wrapper.orderByDesc(Appointment::getSlotStartAt);
        }
        // 同时间的单子按 id 兜底，保证分页稳定不重复
        wrapper.orderByDesc(Appointment::getId);
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
