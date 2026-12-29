package com.bycd.hospital.service;

import com.bycd.dto.SlotInfoDTO;
import com.bycd.dto.SlotLockDTO;

import java.util.List;

/**
 * @author Yuan
 * @desc 号源库存服务
 * @date 2026/11/12 9:55
 */

public interface SlotStockService {

    /**
     * 获取号源信息
     *
     * @param slotId 号源ID
     * @return 号源信息
     */
    SlotInfoDTO getSlot(Long slotId);

    /**
     * 占用号源
     *
     * @param slotId 号源ID
     * @return 占用结果
     */
    SlotLockDTO lock(Long slotId);

    /**
     * 释放号源
     *
     * @param slotId 号源ID
     */
    void release(Long slotId);

    /**
     * 查询排班下的全部时段，替诊迁移预约时使用
     *
     * @param scheduleId 排班ID
     * @return 时段列表，排班不存在时返回空集合
     */
    List<SlotInfoDTO> listBySchedule(Long scheduleId);
}
