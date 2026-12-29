package com.bycd.hospital.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.bycd.hospital.entity.TimeSlot;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/9 11:41
 * @Description: 时段号源表 Mapper
 */
@Mapper
public interface TimeSlotMapper extends BaseMapper<TimeSlot> {
    /**
     * 占用一个号源。
     *
     * @return 1 成功；0 表示号源已满或已停用
     */
    @Update("UPDATE time_slot SET used_count = used_count + 1 " +
            "WHERE id = #{slotId} AND used_count < quota AND status = 1")
    int lockSlot(@Param("slotId") Long slotId);

    /**
     * 释放一个号源。
     *
     * @return 1 成功；0 表示没有可释放的号源
     */
    @Update("UPDATE time_slot SET used_count = used_count - 1 " +
            "WHERE id = #{slotId} AND used_count > 0")
    int releaseSlot(@Param("slotId") Long slotId);
}
