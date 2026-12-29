package com.bycd.hospital.controller;

import com.bycd.dto.SlotInfoDTO;
import com.bycd.dto.SlotLockDTO;
import com.bycd.hospital.service.SlotStockService;
import com.bycd.result.ResultData;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author Yuan
 * @desc 内部号源接口，只给预约服务调用。
 * 路径 /internal/** 不在网关路由里，公网访问不到。
 * @date 2026/11/12 10:23
 */
@RestController
@RequestMapping("/internal/slot")
@RequiredArgsConstructor
public class InternalSlotController {

    private final SlotStockService slotStockService;
    /**
     * 获取号源
     */
    @GetMapping("/{slotId}")
    public ResultData<SlotInfoDTO> getSlot(@PathVariable Long slotId) {
        return ResultData.ok(slotStockService.getSlot(slotId));
    }

    /**
     * 锁号
     */
    /**
     * 查询排班下的全部时段
     */
    @GetMapping("/schedule/{scheduleId}")
    public ResultData<List<SlotInfoDTO>> listBySchedule(@PathVariable Long scheduleId) {
        return ResultData.ok(slotStockService.listBySchedule(scheduleId));
    }

    @PostMapping("/{slotId}/lock")
    public ResultData<SlotLockDTO> lock(@PathVariable Long slotId) {
        return ResultData.ok(slotStockService.lock(slotId));
    }
    /**
     * 解锁
     */

    @PostMapping("/{slotId}/release")
    public ResultData<Void> release(@PathVariable Long slotId) {
        slotStockService.release(slotId);
        return ResultData.ok();
    }
}
