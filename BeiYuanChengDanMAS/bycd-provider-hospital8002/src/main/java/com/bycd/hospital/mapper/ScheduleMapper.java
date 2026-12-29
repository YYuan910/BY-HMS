package com.bycd.hospital.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.bycd.hospital.entity.Schedule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/9 11:41
 * @Description: 排班表 Mapper
 */
@Mapper
public interface ScheduleMapper extends BaseMapper<Schedule> {
    @Update("UPDATE schedule SET booked_count = booked_count + 1 WHERE id = #{scheduleId}")
    int increaseBooked(@Param("scheduleId") Long scheduleId);

    @Update("UPDATE schedule SET booked_count = booked_count - 1 " +
            "WHERE id = #{scheduleId} AND booked_count > 0")
    int decreaseBooked(@Param("scheduleId") Long scheduleId);
}
