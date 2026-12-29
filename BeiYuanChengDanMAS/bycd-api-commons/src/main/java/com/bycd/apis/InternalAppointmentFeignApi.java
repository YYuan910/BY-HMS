package com.bycd.apis;

import com.bycd.dto.ScheduleAppointmentDTO;
import com.bycd.result.ResultData;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * 预约服务内部接口，用于停诊批量和替诊迁移。
 *
 * 路径前缀 /internal/** 不在网关路由表里，公网访问不到。
 *
 * @author 贝利亚大王
 * @date 2026/11/17
 */
@FeignClient(
        name = "bycd-provider-appointment",
        contextId = "internalAppointmentFeignApi",
        path = "/internal/appointment"
)
public interface InternalAppointmentFeignApi {

    /**
     * 按排班批量退号：把该排班下所有待就诊/已取号的预约退掉并释放号源。
     *
     * @return 影响的预约数量
     */
    @PostMapping("/cancel-by-schedule")
    ResultData<Integer> cancelBySchedule(@RequestParam("scheduleId") Long scheduleId,
                                         @RequestParam("reason") String reason);

    /**
     * 查询排班下的活跃预约，停诊替诊时用于判断需要迁移多少单。
     */
    @GetMapping("/active-by-schedule")
    ResultData<List<ScheduleAppointmentDTO>> listActiveBySchedule(
            @RequestParam("scheduleId") Long scheduleId);

    /**
     * 把原排班下的活跃预约整体迁移到替诊排班。
     *
     * @param oldScheduleId 原排班ID
     * @param newScheduleId 替诊排班ID
     * @param newDoctorId   替诊医生ID
     * @return 实际迁移的预约数量
     */
    @PostMapping("/replace-by-schedule")
    ResultData<Integer> replaceBySchedule(@RequestParam("oldScheduleId") Long oldScheduleId,
                                          @RequestParam("newScheduleId") Long newScheduleId,
                                          @RequestParam("newDoctorId") Long newDoctorId);
}
