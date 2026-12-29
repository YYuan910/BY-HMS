package com.bycd.hospital.service;

import com.bycd.hospital.dto.ReportQueryParam;
import com.bycd.hospital.dto.ReportSaveParam;
import com.bycd.hospital.vo.ReportDetailVO;
import com.bycd.hospital.vo.ReportListItemVO;
import com.bycd.hospital.vo.ReportStatVO;
import com.bycd.result.PageResult;

/**
 * @author 贝利亚大王
 * @desc 检验检查报告服务。
 *
 * <p>居民端只读已发布报告，且只能读自己的；管理端负责录入、发布、作废。</p>
 *
 * @date 2026/11/15 23:05
 */
public interface ReportService {

    /* ==================== 居民端 ==================== */

    /**
     * 我的报告列表：只返回 {@code status=1 已发布} 的本人报告。
     */
    PageResult<ReportListItemVO> myPage(ReportQueryParam param);

    /**
     * 报告详情：报告头 + 明细项 + 关联就诊信息。
     *
     * @throws com.bycd.exception.BusinessException 不存在/非本人 → REPORT_NOT_FOUND；
     *                                              未发布 → REPORT_NOT_PUBLISHED；
     *                                              已作废 → REPORT_REVOKED
     */
    ReportDetailVO detail(Long id);

    /**
     * 我的报告数量统计，用于个人中心角标。
     */
    ReportStatVO myStat();

    /* ==================== 管理端 ==================== */

    /**
     * 录入报告（默认待发布）。
     *
     * @param param  报告头 + 明细项
     * @param scopeHospitalId 当前管理员的医院范围，null 表示平台管理员不限
     * @return 新建报告ID
     */
    Long create(ReportSaveParam param, Long scopeHospitalId);

    /**
     * 发布报告：待发布 → 已发布，写入 publishAt。
     */
    void publish(Long id, Long scopeHospitalId);

    /**
     * 作废报告：已发布/待发布 → 已作废。
     */
    void revoke(Long id, Long scopeHospitalId);
}
