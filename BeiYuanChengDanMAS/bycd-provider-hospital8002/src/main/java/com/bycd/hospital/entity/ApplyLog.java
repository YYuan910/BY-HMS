package com.bycd.hospital.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 入驻/科室提交记录（bycd_hospital.apply_log）。
 *
 * <p>与 audit_record 分工：apply_log 记录"提交"动作，audit_record 记录"审核"动作，
 * 两者合并成审核进度时间线。</p>
 *
 * @author 贝利亚大王
 * @date 2026/11/18
 */
@Data
@TableName("apply_log")
public class ApplyLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 1医院入驻 2科室 */
    private Integer bizType;

    private Long bizId;

    /** 提交人账号ID */
    private Long accountId;

    /** 1首次提交 2驳回后重提 3修改后提交 */
    private Integer action;

    /** 提交内容快照，JSON 字符串 */
    private String snapshot;

    private LocalDateTime createdAt;
}
