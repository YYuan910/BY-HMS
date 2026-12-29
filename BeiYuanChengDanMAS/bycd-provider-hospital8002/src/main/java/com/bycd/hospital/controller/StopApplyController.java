package com.bycd.hospital.controller;

import com.bycd.exception.BusinessException;
import com.bycd.hospital.dto.StopApplyAuditDto;
import com.bycd.hospital.service.StopApplyService;
import com.bycd.hospital.vo.StopApplyVO;
import com.bycd.result.PageResult;
import com.bycd.result.ResultData;
import com.bycd.result.ReturnCodeEnum;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author Yuan
 * @desc 医院端停诊审批接口
 * @date 2026/11/17 16:27
 */
@Tag(name = "医院端停诊审批", description = "停诊申请列表、审批通过、驳回")
@RestController
@RequestMapping("/hospital/manage/stop-applies")
@RequiredArgsConstructor
public class StopApplyController {

    private final StopApplyService stopApplyService;

    @Operation(summary = "停诊申请列表", description = "默认查待审批；applyStatus 可传 0/1/2/3")
    @GetMapping
    public ResultData<PageResult<StopApplyVO>> page(
            @RequestHeader(value = "X-User-Type", required = false) Integer userType,
            @RequestHeader(value = "X-Hospital-Id", required = false) Long hospitalId,
            @RequestParam(required = false) Integer applyStatus,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        return ResultData.ok(stopApplyService.page(resolveHospital(userType, hospitalId),
                applyStatus, pageNum, pageSize));
    }

    @Operation(summary = "审批通过", description = "排班停诊、该排班下预约批量退号并释放号源")
    @PutMapping("/{applyId}/approve")
    public ResultData<Void> approve(
            @RequestHeader(value = "X-User-Type", required = false) Integer userType,
            @RequestHeader(value = "X-Hospital-Id", required = false) Long hospitalId,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @PathVariable Long applyId,
            @RequestBody(required = false) StopApplyAuditDto dto) {
        stopApplyService.approve(resolveHospital(userType, hospitalId), applyId, dto, userId);
        return ResultData.ok();
    }

    @Operation(summary = "审批驳回")
    @PutMapping("/{applyId}/reject")
    public ResultData<Void> reject(
            @RequestHeader(value = "X-User-Type", required = false) Integer userType,
            @RequestHeader(value = "X-Hospital-Id", required = false) Long hospitalId,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @PathVariable Long applyId,
            @RequestBody StopApplyAuditDto dto) {
        stopApplyService.reject(resolveHospital(userType, hospitalId), applyId, dto, userId);
        return ResultData.ok();
    }

    private Long resolveHospital(Integer userType, Long hospitalId) {
        if (userType == null || (userType != 3 && userType != 4)) {
            throw new BusinessException(ReturnCodeEnum.RC403);
        }
        if (userType == 4) {
            return null;
        }
        if (hospitalId == null || hospitalId <= 0) {
            throw new BusinessException(ReturnCodeEnum.RC403, "未绑定医院");
        }
        return hospitalId;
    }
}
