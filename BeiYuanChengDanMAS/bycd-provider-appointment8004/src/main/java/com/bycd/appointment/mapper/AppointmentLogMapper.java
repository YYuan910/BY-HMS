package com.bycd.appointment.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.bycd.appointment.entity.AppointmentLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * @author Yuan
 * @desc    预约状态流水Mapper
 * @date 2026/11/12 9:20
 */
@Mapper
public interface AppointmentLogMapper extends BaseMapper<AppointmentLog> {
}
