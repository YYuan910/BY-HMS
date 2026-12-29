package com.bycd.hospital.service;

import com.bycd.hospital.dto.AuditParam;
import com.bycd.hospital.dto.HospitalApplyParam;
import com.bycd.hospital.dto.HospitalApplyQueryParam;
import com.bycd.hospital.vo.ApplyTimelineVO;
import com.bycd.hospital.vo.HospitalApplyVO;
import com.bycd.result.PageResult;

import java.util.List;
import java.util.Map;

/**
 * 医院入驻服务。
 *
 * <p>三类角色：申请人（提交、查看进度、驳回重提）、平台审核员（列表、详情、审核）。</p>
 *
 * @author 贝利亚大王
 * @date 2026/11/18
 */
public interface HospitalApplyService {

    /**
     * 当前账号的入驻申请；未提交过返回 null
     */
    HospitalApplyVO current(Long accountId);

    /**
     * 首次提交入驻申请
     */
    HospitalApplyVO submit(Long accountId, HospitalApplyParam param);

    /**
     * 驳回后修改并重新提交
     */
    HospitalApplyVO resubmit(Long accountId, HospitalApplyParam param);

    /**
     * 当前账号的审核进度时间线
     */
    List<ApplyTimelineVO> timeline(Long accountId);

    /**
     * 平台端：入驻申请分页
     */
    PageResult<HospitalApplyVO> page(HospitalApplyQueryParam query);

    /**
     * 平台端：申请详情
     */
    HospitalApplyVO detail(Long hospitalId);

    /**
     * 平台端：某个申请的审核时间线
     */
    List<ApplyTimelineVO> timelineByHospital(Long hospitalId);

    /**
     * 平台端：审核通过 / 驳回
     */
    void audit(Long hospitalId, AuditParam param, Long auditorId);

    /**
     * 入驻表单字典（等级、类别、状态文案）
     */
    Map<String, Object> dict();
}
