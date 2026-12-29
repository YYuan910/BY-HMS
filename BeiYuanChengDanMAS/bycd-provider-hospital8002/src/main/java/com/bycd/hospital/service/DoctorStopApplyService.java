package com.bycd.hospital.service;

import com.bycd.hospital.dto.DoctorStopApplyQueryParam;
import com.bycd.hospital.dto.DoctorStopApplySubmitParam;
import com.bycd.hospital.vo.DoctorStopApplyVO;
import com.bycd.hospital.vo.ReplaceDoctorVO;
import com.bycd.result.PageResult;

import java.util.List;

/**
 * 医生停诊与替诊服务：提交申请、查看审批进度、撤销、查询可替诊医生。
 *
 * @author 贝利亚大王
 * @date 2026/11/19
 */
public interface DoctorStopApplyService {

    /**
     * 提交停诊申请，stopType=2 时同时指定替诊医生。
     */
    DoctorStopApplyVO submit(Long accountId, DoctorStopApplySubmitParam param);

    /**
     * 我的停诊申请分页。
     */
    PageResult<DoctorStopApplyVO> page(Long accountId, DoctorStopApplyQueryParam param);

    /**
     * 停诊申请详情，含审批意见。
     */
    DoctorStopApplyVO detail(Long accountId, Long applyId);

    /**
     * 撤销待审批的申请。
     */
    void cancel(Long accountId, Long applyId);

    /**
     * 查询某条排班可选替诊医生，并标记该时段是否可用。
     */
    List<ReplaceDoctorVO> replaceDoctors(Long accountId, Long scheduleId);
}
