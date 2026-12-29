package com.bycd.hospital.support;

import com.bycd.exception.BusinessException;
import com.bycd.hospital.entity.Schedule;
import com.bycd.hospital.entity.TimeSlot;
import com.bycd.hospital.mapper.TimeSlotMapper;
import com.bycd.result.ReturnCodeEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalTime;
import java.util.List;
import java.util.Objects;

/**
 * 排班时段生成器。
 *
 * 医院复核通过、替诊创建排班都复用这里的规则：上午从 9 点开始，下午从 14 点开始，
 * 每 30 分钟一段，一个排班最多 6 段，余数放在第一段。
 *
 * @author 贝利亚大王
 * @date 2026/11/19
 */
@Component
@RequiredArgsConstructor
public class ScheduleSlotFactory {

    private static final LocalTime MORNING_START = LocalTime.of(9, 0);
    private static final LocalTime AFTERNOON_START = LocalTime.of(14, 0);
    private static final int SLOT_MINUTES = 30;
    private static final int SLOTS_PER_PERIOD = 6;

    private final TimeSlotMapper timeSlotMapper;

    /**
     * 按排班总号源生成时段；已有时间段时不重复生成。
     */
    public void generate(Schedule schedule) {
        Long exists = timeSlotMapper.selectCount(
                com.baomidou.mybatisplus.core.toolkit.Wrappers.<TimeSlot>lambdaQuery()
                        .eq(TimeSlot::getScheduleId, schedule.getId()));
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
            create(schedule,
                    start.plusMinutes((long) SLOT_MINUTES * i),
                    start.plusMinutes((long) SLOT_MINUTES * (i + 1)),
                    base + (i == 0 ? remainder : 0));
        }
    }

    /**
     * 按原排班的时间段复制一份时段；每个时段号源等于该时段需要迁移的预约数。
     *
     * 用于替诊：只复制有人预约的时间段，避免替诊医生额外多出可约号源。
     */
    public void copyForReplacement(Schedule target, List<TimeSlot> sourceSlots,
                                   java.util.Map<LocalTime, Integer> demandByStartTime) {
        for (TimeSlot source : sourceSlots) {
            int demand = demandByStartTime.getOrDefault(source.getStartTime(), 0);
            if (demand <= 0) {
                continue;
            }
            create(target, source.getStartTime(), source.getEndTime(), demand);
        }
    }

    private void create(Schedule schedule, LocalTime start, LocalTime end, int quota) {
        TimeSlot slot = new TimeSlot();
        slot.setScheduleId(schedule.getId());
        slot.setHospitalId(schedule.getHospitalId());
        slot.setDoctorId(schedule.getDoctorId());
        slot.setStartTime(start);
        slot.setEndTime(end);
        slot.setQuota(quota);
        slot.setUsedCount(0);
        slot.setStatus(1);
        timeSlotMapper.insert(slot);
    }
}
