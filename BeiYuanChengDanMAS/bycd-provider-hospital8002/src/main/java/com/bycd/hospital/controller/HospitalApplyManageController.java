package com.bycd.hospital.controller;

import com.bycd.hospital.dto.AuditParam;
import com.bycd.hospital.dto.HospitalApplyQueryParam;
import com.bycd.hospital.service.HospitalApplyService;
import com.bycd.hospital.support.ResidentIdentityResolver;
import com.bycd.hospital.vo.ApplyTimelineVO;
import com.bycd.hospital.vo.HospitalApplyVO;
import com.bycd.result.PageResult;
import com.bycd.result.ResultData;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 平台端：医院入驻审核。
 *
 * <p>网关 {@code /hospital/manage/**} 放行 3/4 两类账号，但审核只允许平台管理员，
 * 这里再校验一次 userType=4（纵深防御，防止医院管理员越权审核）。</p>
 *
 * @author 贝利亚大王
 * @date 2026/11/18
 */
@Tag(name = "医院入驻审核", description = "平台端：待审列表、详情、通过/驳回")
@RestController
@RequestMapping("/hospital/manage/applies")
@RequiredArgsConstructor
public class HospitalApplyManageController {

    private final HospitalApplyService hospitalApplyService;
    private final ResidentIdentityResolver identityResolver;

    @Operation(summary = "入驻申请分页", description = "auditStatus 传 0 可查待审核；keyword 匹配名称/许可证号")
    @GetMapping
    public ResultData<PageResult<HospitalApplyVO>> page(@ModelAttribute HospitalApplyQueryParam param) {
        identityResolver.requirePlatformAdmin();
        return ResultData.ok(hospitalApplyService.page(param));
    }

    @Operation(summary = "入驻申请详情")
    @GetMapping("/{hospitalId}")
    public ResultData<HospitalApplyVO> detail(@PathVariable Long hospitalId) {
        identityResolver.requirePlatformAdmin();
        return ResultData.ok(hospitalApplyService.detail(hospitalId));
    }

    @Operation(summary = "入驻申请审核时间线")
    @GetMapping("/{hospitalId}/timeline")
    public ResultData<List<ApplyTimelineVO>> timeline(@PathVariable Long hospitalId) {
        identityResolver.requirePlatformAdmin();
        return ResultData.ok(hospitalApplyService.timelineByHospital(hospitalId));
    }

    @Operation(summary = "审核通过/驳回", description = "驳回时 auditRemark 必填；通过会自动开通医院管理员账号")
    @PutMapping("/{hospitalId}/audit")
    public ResultData<Void> audit(@PathVariable Long hospitalId,
                                  @RequestBody @Valid AuditParam param,
                                  @RequestHeader(value = "X-User-Id", required = false) Long auditorId) {
        identityResolver.requirePlatformAdmin();
        hospitalApplyService.audit(hospitalId, param, auditorId);
        return ResultData.ok();
    }
}
