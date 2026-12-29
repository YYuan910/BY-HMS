package com.bycd.hospital.controller;

import com.bycd.hospital.dto.HospitalApplyParam;
import com.bycd.hospital.service.HospitalApplyService;
import com.bycd.hospital.support.ResidentIdentityResolver;
import com.bycd.hospital.vo.ApplyTimelineVO;
import com.bycd.hospital.vo.HospitalApplyVO;
import com.bycd.result.ResultData;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 医院入驻（申请人端）。
 *
 * <p>三条功能对应：填写资料提交、查看审核进度、驳回后修改重提。</p>
 *
 * <p>这里不用医院管理员身份校验：申请人此时还没绑定医院，只按登录账号
 * {@code X-User-Id} 定位自己的申请，避免未入驻账号查不到进度。</p>
 *
 * @author 贝利亚大王
 * @date 2026/11/18
 */
@Tag(name = "医院入驻", description = "资料提交、审核进度、驳回重提")
@Validated
@RestController
@RequestMapping("/hospital/apply")
@RequiredArgsConstructor
public class HospitalApplyController {

    private final HospitalApplyService hospitalApplyService;
    private final ResidentIdentityResolver identityResolver;

    @Operation(summary = "我的入驻申请", description = "未提交过返回 null；驳回态会带上驳回原因和重提按钮标记")
    @GetMapping("/current")
    public ResultData<HospitalApplyVO> current() {
        Long accountId = identityResolver.requireAccountId();
        return ResultData.ok(hospitalApplyService.current(accountId));
    }

    @Operation(summary = "提交入驻申请", description = "首次提交；审核中/已通过会返回对应业务码")
    @PostMapping("/submit")
    public ResultData<HospitalApplyVO> submit(@RequestBody @Valid HospitalApplyParam param) {
        Long accountId = identityResolver.requireAccountId();
        return ResultData.ok(hospitalApplyService.submit(accountId, param));
    }

    @Operation(summary = "驳回后修改重提", description = "仅 audit_status=2 可调用，成功后回到待审核")
    @PutMapping("/resubmit")
    public ResultData<HospitalApplyVO> resubmit(@RequestBody @Valid HospitalApplyParam param) {
        Long accountId = identityResolver.requireAccountId();
        return ResultData.ok(hospitalApplyService.resubmit(accountId, param));
    }

    @Operation(summary = "审核进度时间线", description = "提交/重提事件 + 平台审核记录，按时间倒序")
    @GetMapping("/timeline")
    public ResultData<List<ApplyTimelineVO>> timeline() {
        Long accountId = identityResolver.requireAccountId();
        return ResultData.ok(hospitalApplyService.timeline(accountId));
    }

    @Operation(summary = "入驻表单字典", description = "医院等级、类别、审核状态文案")
    @GetMapping("/dict")
    public ResultData<Map<String, Object>> dict() {
        return ResultData.ok(hospitalApplyService.dict());
    }
}
