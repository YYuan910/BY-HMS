package com.bycd.hospital.controller;

import com.bycd.hospital.dto.DoctorStopApplyQueryParam;
import com.bycd.hospital.dto.DoctorStopApplySubmitParam;
import com.bycd.hospital.service.DoctorStopApplyService;
import com.bycd.hospital.vo.DoctorStopApplyVO;
import com.bycd.hospital.vo.ReplaceDoctorVO;
import com.bycd.result.PageResult;
import com.bycd.result.ResultData;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 医生端停诊与替诊接口。
 *
 * 审批仍由医院管理员在 /hospital/manage/stop-applies 处理，这里只负责医生侧
 * 提交申请、查看进度、撤销以及查询可选替诊医生。
 *
 * @author 贝利亚大王
 * @date 2026/11/19
 */
@Tag(name = "医生端-停诊替诊", description = "提交停诊申请、指定替诊医生、查看审批进度")
@RestController
@RequestMapping("/doctor/self/stop-applies")
@RequiredArgsConstructor
public class DoctorStopApplyController {

    private final DoctorStopApplyService doctorStopApplyService;

    @Operation(summary = "提交停诊申请",
            description = "只有已放号且距开诊超过 24 小时的排班可申请；stopType=2 时必须指定替诊医生")
    @PostMapping
    public ResultData<DoctorStopApplyVO> submit(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestBody @Valid DoctorStopApplySubmitParam param) {
        return ResultData.ok(doctorStopApplyService.submit(userId, param));
    }

    @Operation(summary = "我的停诊申请", description = "按审批状态筛选，倒序返回")
    @GetMapping
    public ResultData<PageResult<DoctorStopApplyVO>> page(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @ModelAttribute DoctorStopApplyQueryParam param) {
        return ResultData.ok(doctorStopApplyService.page(userId, param));
    }

    @Operation(summary = "停诊申请详情", description = "包含审批意见、影响预约数和替诊医生")
    @GetMapping("/{applyId}")
    public ResultData<DoctorStopApplyVO> detail(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @PathVariable Long applyId) {
        return ResultData.ok(doctorStopApplyService.detail(userId, applyId));
    }

    @Operation(summary = "撤销售停申请", description = "仅待审批状态可撤销")
    @PutMapping("/{applyId}/cancel")
    public ResultData<Void> cancel(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @PathVariable Long applyId) {
        doctorStopApplyService.cancel(userId, applyId);
        return ResultData.ok();
    }

    @Operation(summary = "可选替诊医生", description = "同院同科医生，并标记该时段是否已有排班")
    @GetMapping("/replace-doctors")
    public ResultData<List<ReplaceDoctorVO>> replaceDoctors(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestParam Long scheduleId) {
        return ResultData.ok(doctorStopApplyService.replaceDoctors(userId, scheduleId));
    }
}
