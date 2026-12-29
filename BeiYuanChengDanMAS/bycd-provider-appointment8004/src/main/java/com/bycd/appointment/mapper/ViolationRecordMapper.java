package com.bycd.appointment.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.bycd.appointment.entity.ViolationRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * @author Yuan
 * @desc 违约记录Mapper
 * @date 2026/11/12 9:20
 */
@Mapper
public interface ViolationRecordMapper extends BaseMapper<ViolationRecord> {
}
