package com.bycd.dto;

import lombok.Data;

/**
 * @author Yuan
 * @desc 号源锁定结果。
 * 锁定成功后，usedCount 就是该时段的就诊序号（queueNo）。
 * @date 2026/11/12 9:46
 */
@Data
public class SlotLockDTO {

    private Long slotId;
    private Long scheduleId;

    /** 锁定后的已用号源数，作为就诊序号 */
    private Integer usedCount;

    /** 就诊序号 */
    private Integer queueNo;
}