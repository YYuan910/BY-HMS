package com.bycd.hospital.service;

import com.bycd.hospital.dto.ScheduleQueryParam;
import com.bycd.hospital.vo.DoctorScheduleVO;
import com.bycd.hospital.vo.ExpertVO;
import com.bycd.hospital.vo.ScheduleVO;
import com.bycd.hospital.vo.TimeSlotVO;
import com.bycd.result.PageResult;

import java.time.LocalDate;
import java.util.List;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/9 11:45
 * @Description: 号源查询：排班、时段、剩余号源、按疾病找专家。
 *
 * <p>数据都在 bycd_hospital 库（schedule / time_slot），医生姓名等资料通过
 * {@code DoctorFeignApi} 调用 bycd-provider-doctor 批量补全。</p>
 */
public interface ScheduleQueryService {

    /**
     * 号源查询主列表：分页查询某医院/科室/医生在日期范围内的排班
     */
    PageResult<ScheduleVO> searchSchedules(ScheduleQueryParam param);

    /**
     * 排班详情：包含每个时段的剩余号源
     */
    ScheduleVO getScheduleDetail(Long scheduleId);

    /**
     * 某个排班的时段列表（查看剩余号源与挂号费用）
     */
    List<TimeSlotVO> listTimeSlots(Long scheduleId);

    /**
     * 医生排班日历：按日期分组返回上午/下午排班及时间时段
     */
    DoctorScheduleVO getDoctorSchedule(Long doctorId, LocalDate startDate, LocalDate endDate);

    /**
     * 按疾病搜索专家：匹配医生擅长疾病，并补全最近可约日期和剩余号源
     */
    PageResult<ExpertVO> searchExperts(String disease, Long hospitalId, Long deptId,
                                       long pageNum, long pageSize);
}
