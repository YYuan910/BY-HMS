package com.bycd.hospital.vo;

import lombok.Data;

import java.time.LocalTime;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/9 11:43
 * @Description: 时段号源（号源查询-查看剩余号源）
 */
@Data
public class TimeSlotVO {

    private Long id;
    private LocalTime startTime;
    private LocalTime endTime;
    /**
     * 展示用，例如 09:00-09:30
     */
    private String timeRange;
    private Integer quota;
    private Integer usedCount;
    /**
     * 剩余号源 = quota - used_count
     */
    private Integer remainingCount;
    /**
     * 状态：1可用 0停用
     */
    private Integer status;
    /**
     * 是否可预约：status=1 且 remainingCount>0
     */
    private Boolean available;
}
