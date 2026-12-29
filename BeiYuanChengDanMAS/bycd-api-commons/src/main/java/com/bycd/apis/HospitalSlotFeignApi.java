package com.bycd.apis;

import com.bycd.dto.SlotInfoDTO;
import com.bycd.dto.SlotLockDTO;
import com.bycd.result.ResultData;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.List;

/**
 * 医院服务内部号源接口。
 * 只给预约服务调用，不经过网关；路径 /internal/slot 不对公网暴露。
 *
 * @author Yuan
 * @date 2026/11/12
 */
@FeignClient(
        name = "bycd-provider-hospital",
        contextId = "hospitalSlotFeignApi",
        path = "/internal/slot"
)
public interface HospitalSlotFeignApi {

    /**
     * 查时段详情
     */
    @GetMapping("/{slotId}")
    ResultData<SlotInfoDTO> getSlot(@PathVariable("slotId") Long slotId);

    /**
     * 锁定号源，返回队列号；失败表示号源已满或停用
     */
    @PostMapping("/{slotId}/lock")
    ResultData<SlotLockDTO> lock(@PathVariable("slotId") Long slotId);

    /**
     * 释放号源，用于退号和创建失败补偿
     */
    @PostMapping("/{slotId}/release")
    ResultData<Void> release(@PathVariable("slotId") Long slotId);

    /**
     * 查询某个排班下的全部时段；替诊迁移预约时按时间段匹配新时段
     */
    @GetMapping("/schedule/{scheduleId}")
    ResultData<List<SlotInfoDTO>> listBySchedule(@PathVariable("scheduleId") Long scheduleId);
}
