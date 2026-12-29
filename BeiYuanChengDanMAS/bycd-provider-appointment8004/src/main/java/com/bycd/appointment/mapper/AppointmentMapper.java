package com.bycd.appointment.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.bycd.appointment.entity.Appointment;
import org.apache.ibatis.annotations.Mapper;

/**
 * @author Yuan
 * @desc 预约Mapper
 * @date 2026/11/12 9:19
 */
@Mapper
public interface AppointmentMapper extends BaseMapper<Appointment> {

}
