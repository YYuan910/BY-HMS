package com.bycd.hospital.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 审核进度时间线节点。
 *
 * @author 贝利亚大王
 * @date 2026/11/18
 */
@Data
public class ApplyTimelineVO {

    /** SUBMIT / RESUBMIT / MODIFY / APPROVE / REJECT */
    private String type;

    private String title;

    private LocalDateTime time;

    /** 操作人展示名 */
    private String operator;

    /** 审核意见 / 备注 */
    private String remark;
}
