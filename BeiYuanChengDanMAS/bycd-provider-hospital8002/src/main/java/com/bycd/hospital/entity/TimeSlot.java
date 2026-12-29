package com.bycd.hospital.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/9 11:40
 * @Description: 时段号源表（bycd_hospital.time_slot）
 *
 * <p>一个排班（上午/下午）下面有多个时段，例如 09:00-09:30。
 * 剩余号源 = quota - used_count，status=1 才可预约。</p>
 */
@Data
@TableName("time_slot")
public class TimeSlot {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long scheduleId;
    private Long hospitalId;
    private Long doctorId;
    private LocalTime startTime;
    private LocalTime endTime;
    private Integer quota;
    private Integer usedCount;
    /**
     * 状态：1可用 0停用
     */
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
