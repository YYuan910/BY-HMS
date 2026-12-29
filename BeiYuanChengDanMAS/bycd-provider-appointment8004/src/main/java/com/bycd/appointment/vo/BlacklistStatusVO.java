package com.bycd.appointment.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * @author 贝利亚大王
 * @desc 黑名单状态查看。
 *
 * <p>居民端需要一次看到三件事：现在是否被限制、距离进黑名单还差几次、历史违约记录。
 * 所以一个接口把状态、规则、记录全返回，避免前端串三次请求。</p>
 *
 * @date 2026/11/15 23:30
 */
@Data
public class BlacklistStatusVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 当前是否处于黑名单生效期 */
    private Boolean banned;

    /** 当前能否预约（与下单校验同一口径） */
    private Boolean canBook;

    /** 禁用原因，未命中时为空 */
    private String bannedReason;

    /** 当前生效的黑名单记录，未命中时为 null */
    private Current current;

    /** 规则说明，前端展示"90天内累计违约3次将进入黑名单30天" */
    private Rule rule;

    /** 统计窗口内的有效违约次数 */
    private Integer violationCountInWindow;

    /** 还需要违约几次才会进黑名单；已命中时为 0 */
    private Integer remainingViolations;

    /** 违约记录（最近 50 条，含已撤销） */
    private List<Violation> violations;

    /** 历史黑名单记录 */
    private List<History> history;

    /**
     * 当前生效的黑名单。
     */
    @Data
    public static class Current {
        private Long id;
        /** 加入时累计违约次数 */
        private Integer violationCount;
        private String reason;
        private LocalDateTime startAt;
        private LocalDateTime endAt;
        /** 剩余天数，不足一天按 1 天算；已过期为 0 */
        private Long remainDays;
    }

    /**
     * 黑名单规则（来自 Nacos 配置，前端只读展示）。
     */
    @Data
    public static class Rule {
        /** 违约多少次进黑名单 */
        private Integer noShowThreshold;
        /** 统计违约的时间窗口，天 */
        private Integer violationWindowDays;
        /** 黑名单时长，天 */
        private Integer blacklistDays;
        /** 拼接好的展示文案 */
        private String tip;
    }

    /**
     * 违约记录。
     */
    @Data
    public static class Violation {
        private Long id;
        private Long appointmentId;
        private String appointmentNo;
        private Long hospitalId;
        private String hospitalName;
        private Long visitPersonId;
        private String visitPersonName;
        private LocalDate violationDate;
        /** 1有效 2已撤销 */
        private Integer status;
        private String statusDesc;
        /** 是否已撤销 */
        private Boolean revoked;
        private String revokeReason;
    }

    /**
     * 历史黑名单记录。
     */
    @Data
    public static class History {
        private Long id;
        private Integer violationCount;
        private String reason;
        private LocalDateTime startAt;
        private LocalDateTime endAt;
        /** 1生效 0已解除 */
        private Integer status;
        private String statusDesc;
        private LocalDateTime releaseAt;
        private String releaseReason;
    }
}
