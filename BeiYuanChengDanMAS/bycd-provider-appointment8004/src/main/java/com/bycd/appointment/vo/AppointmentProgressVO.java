package com.bycd.appointment.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @author 贝利亚大王
 * @desc 订单状态跟踪（就诊进度时间轴）。
 *
 * <p>与 {@code AppointmentLog} 的区别：流水是"数据库里发生过什么"，
 * 进度是"给用户看的正常流程走到哪一步"。它会把还没发生、但一定会发生的
 * 节点（比如待取号、待就诊）也画出来，前端直接渲染时间轴即可：</p>
 *
 * <pre>
 *  预约成功 ──► 已取号 ──► 已就诊 ──► 可评价
 *  09:12        进行中       待完成      待完成
 * </pre>
 *
 * <p>如果订单已经退号/违约/取消，后续正常节点会被"截断"，
 * 只保留已经真实发生的节点，并额外追加一个终止节点。</p>
 *
 * @date 2026/11/15 21:38
 */
@Data
public class AppointmentProgressVO {

    /** 预约单号 */
    private String appointmentNo;

    /** 当前状态码 */
    private Integer status;

    /** 当前状态中文 */
    private String statusDesc;

    /** 状态分组，前端用来着色：PENDING/VISITED/CANCELLED/NO_SHOW/CLOSED */
    private String statusGroup;

    /** 一句话状态说明，例如"请在 08:30 前到院取号" */
    private String tip;

    /** 是否已经走到终态（之后不会再有变化） */
    private Boolean finished;

    /** 就诊时段开始时间，前端做倒计时 */
    private LocalDateTime slotStartAt;

    /** 距离就诊开始还有多少分钟；已开始为负数 */
    private Long minutesToVisit;

    /** 距离最晚取号时间还有多少分钟；不适用时为 null */
    private Long minutesToCheckinDeadline;

    /** 时间轴节点，按时间正序 */
    private List<Node> nodes;

    /**
     * 时间轴节点。
     */
    @Data
    public static class Node {

        /** 节点编码：CREATED / CHECKED_IN / VISITED / REVIEWABLE / CANCELLED / NO_SHOW / CLOSED */
        private String code;

        /** 节点标题 */
        private String title;

        /** 节点说明 */
        private String description;

        /** 节点时间；尚未发生的节点为 null */
        private LocalDateTime time;

        /** 节点状态：DONE 已完成 / CURRENT 当前进行中 / PENDING 待完成 / TERMINATED 已终止 */
        private String state;

        public static Node of(String code, String title, String description,
                              LocalDateTime time, String state) {
            Node node = new Node();
            node.setCode(code);
            node.setTitle(title);
            node.setDescription(description);
            node.setTime(time);
            node.setState(state);
            return node;
        }
    }
}
