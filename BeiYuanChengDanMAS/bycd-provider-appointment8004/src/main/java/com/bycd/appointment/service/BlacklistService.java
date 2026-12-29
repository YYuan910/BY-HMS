package com.bycd.appointment.service;

import com.bycd.appointment.vo.BlacklistStatusVO;

/**
 * @author 贝利亚大王
 * @desc 黑名单状态查询服务。
 *
 * <p>只读：写入黑名单是 {@code AppointmentNoShowJob} 的职责，这里只负责把
 * "现在是否被限制 / 还差几次 / 有哪些违约记录"讲清楚，给居民端自助查看。</p>
 *
 * @date 2026/11/15 23:32
 */
public interface BlacklistService {

    /**
     * 查询当前登录居民的黑名单状态。
     *
     * @return 未命中黑名单时 {@code banned=false, current=null}，
     *         但仍然返回规则与历史违约记录，前端可展示"再违约 N 次将受限"
     */
    BlacklistStatusVO myStatus();
}
