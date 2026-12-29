package com.bycd.hospital.service.impl;

import com.bycd.dto.SlotInfoDTO;
import com.bycd.dto.SlotLockDTO;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.bycd.exception.BusinessException;
import com.bycd.hospital.entity.Schedule;
import com.bycd.hospital.entity.TimeSlot;
import com.bycd.hospital.mapper.ScheduleMapper;
import com.bycd.hospital.mapper.TimeSlotMapper;
import com.bycd.hospital.service.SlotStockService;
import com.bycd.result.ReturnCodeEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * @author Yuan
 * @desc 号源库存服务。
 * 锁定和释放都在本地事务里执行，靠 time_slot 的原子 UPDATE 保证并发安全，
 *  * 不需要 Redis 分布式锁。
 * @date 2026/11/12 9:56
 */

@Service
@RequiredArgsConstructor
public class SlotStockServiceImpl implements SlotStockService {

    private final TimeSlotMapper timeSlotMapper;
    private final ScheduleMapper scheduleMapper;
    /**
     * 根据 id 获取号源信息。
     */
    @Override
    public SlotInfoDTO getSlot(Long slotId) {
        TimeSlot slot = timeSlotMapper.selectById(slotId);
        if (slot == null || slot.getStatus() == null || slot.getStatus() == 0) {
            throw new BusinessException(ReturnCodeEnum.SLOT_NOT_FOUND);
        }
        Schedule schedule = scheduleMapper.selectById(slot.getScheduleId());
        if (schedule == null) {
            throw new BusinessException(ReturnCodeEnum.SLOT_NOT_FOUND);
        }
        return toInfo(slot, schedule);
    }

    /**
     * 锁定号源。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public SlotLockDTO lock(Long slotId) {
        TimeSlot slot = timeSlotMapper.selectById(slotId);
        if (slot == null || slot.getStatus() == null || slot.getStatus() == 0) {
            throw new BusinessException(ReturnCodeEnum.SLOT_NOT_FOUND);
        }
        Schedule schedule = scheduleMapper.selectById(slot.getScheduleId());
        if (schedule == null) {
            throw new BusinessException(ReturnCodeEnum.SLOT_NOT_FOUND);
        }
        if (schedule.getStatus() == null || schedule.getStatus() != 1) {
            throw new BusinessException(ReturnCodeEnum.SLOT_CLOSED);
        }
        if (schedule.getWorkDate().isBefore(LocalDate.now())) {
            throw new BusinessException(ReturnCodeEnum.SLOT_EXPIRED);
        }

        int updated = timeSlotMapper.lockSlot(slotId);
        if (updated == 0) {
            throw new BusinessException(ReturnCodeEnum.APPOINTMENT_SOLD_OUT);
        }
        scheduleMapper.increaseBooked(schedule.getId());

        TimeSlot latest = timeSlotMapper.selectById(slotId);
        SlotLockDTO dto = new SlotLockDTO();
        dto.setSlotId(slotId);
        dto.setScheduleId(schedule.getId());
        dto.setUsedCount(latest.getUsedCount());
        dto.setQueueNo(latest.getUsedCount());
        return dto;
    }

    /**
     * 释放号源。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void release(Long slotId) {
        TimeSlot slot = timeSlotMapper.selectById(slotId);
        if (slot == null) {
            return;
        }
        int updated = timeSlotMapper.releaseSlot(slotId);
        if (updated > 0) {
            scheduleMapper.decreaseBooked(slot.getScheduleId());
        }
    }

    /**
     * 将 TimeSlot 转换为 SlotInfoDTO。
     */
    @Override
    public List<SlotInfoDTO> listBySchedule(Long scheduleId) {
        if (scheduleId == null) {
            return List.of();
        }
        Schedule schedule = scheduleMapper.selectById(scheduleId);
        if (schedule == null) {
            return List.of();
        }
        List<TimeSlot> slots = timeSlotMapper.selectList(Wrappers.<TimeSlot>lambdaQuery()
                .eq(TimeSlot::getScheduleId, scheduleId)
                .orderByAsc(TimeSlot::getStartTime));
        return slots.stream().map(slot -> toInfo(slot, schedule)).toList();
    }

    private SlotInfoDTO toInfo(TimeSlot slot, Schedule schedule) {
        SlotInfoDTO dto = new SlotInfoDTO();
        dto.setSlotId(slot.getId());
        dto.setScheduleId(schedule.getId());
        dto.setHospitalId(schedule.getHospitalId());
        dto.setDeptId(schedule.getDeptId());
        dto.setDoctorId(schedule.getDoctorId());
        dto.setWorkDate(schedule.getWorkDate());
        dto.setPeriod(schedule.getPeriod());
        dto.setStartTime(slot.getStartTime());
        dto.setEndTime(slot.getEndTime());
        dto.setSlotStartAt(LocalDateTime.of(schedule.getWorkDate(), slot.getStartTime()));
        dto.setSlotEndAt(LocalDateTime.of(schedule.getWorkDate(), slot.getEndTime()));
        dto.setFeeCent(schedule.getRegFeeCent());
        dto.setQuota(slot.getQuota());
        dto.setUsedCount(slot.getUsedCount());
        dto.setRemainCount(slot.getQuota() - slot.getUsedCount());
        dto.setStatus(slot.getStatus());
        return dto;
    }
}
