package com.bycd.hospital.controller;

import com.bycd.hospital.dto.AuditParam;
import com.bycd.hospital.dto.DepartmentManageQueryParam;
import com.bycd.hospital.dto.DepartmentSaveParam;
import com.bycd.hospital.service.DepartmentManageService;
import com.bycd.hospital.support.ResidentIdentityResolver;
import com.bycd.hospital.vo.ApplyTimelineVO;
import com.bycd.hospital.vo.DepartmentManageVO;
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
 * 科室管理（医院端维护 + 平台端审核）。
 *
 * <p>三条功能：新增科室、修改资料/提交审核、查看审核状态。</p>
 *
 * <p>医院范围来自网关注入的 {@code X-Hospital-Id}，医院管理员只能看到/操作本院科室；
 * 平台管理员审核走 {@code /{deptId}/audit}，单独校验 userType=4。</p>
 *
 * @author 贝利亚大王
 * @date 2026/11/18
 */
@Tag(name = "科室管理", description = "新增、修改提交审核、审核状态、平台审核")
@RestController
@RequestMapping("/hospital/manage/departments")
@RequiredArgsConstructor
public class DepartmentManageController {

    private final DepartmentManageService departmentManageService;
    private final ResidentIdentityResolver identityResolver;

    @Operation(summary = "科室分页", description = "按审核状态/启用状态/关键字筛选；医院管理员只看本院")
    @GetMapping
    public ResultData<PageResult<DepartmentManageVO>> page(@ModelAttribute DepartmentManageQueryParam param) {
        Long hospitalId = identityResolver.requireBoundHospital();
        return ResultData.ok(departmentManageService.page(hospitalId, param));
    }

    @Operation(summary = "新增科室", description = "submit=true 保存并提交审核；否则先存草稿")
    @PostMapping
    public ResultData<DepartmentManageVO> create(@RequestBody @Valid DepartmentSaveParam param) {
        Long hospitalId = identityResolver.requireBoundHospital();
        Long accountId = identityResolver.requireAccountId();
        return ResultData.ok(departmentManageService.create(hospitalId, param, accountId));
    }

    @Operation(summary = "科室详情")
    @GetMapping("/{deptId}")
    public ResultData<DepartmentManageVO> detail(@PathVariable Long deptId) {
        Long hospitalId = identityResolver.requireBoundHospital();
        return ResultData.ok(departmentManageService.detail(hospitalId, deptId));
    }

    @Operation(summary = "修改科室资料",
            description = "草稿/驳回可保存；已通过的科室修改后自动重新提交审核；审核中的科室不可改")
    @PutMapping("/{deptId}")
    public ResultData<DepartmentManageVO> update(@PathVariable Long deptId,
                                                 @RequestBody @Valid DepartmentSaveParam param) {
        Long hospitalId = identityResolver.requireBoundHospital();
        Long accountId = identityResolver.requireAccountId();
        return ResultData.ok(departmentManageService.update(hospitalId, deptId, param, accountId));
    }

    @Operation(summary = "提交审核", description = "草稿或驳回 → 待审核")
    @PostMapping("/{deptId}/submit")
    public ResultData<Void> submit(@PathVariable Long deptId) {
        Long hospitalId = identityResolver.requireBoundHospital();
        Long accountId = identityResolver.requireAccountId();
        departmentManageService.submit(hospitalId, deptId, accountId);
        return ResultData.ok();
    }

    @Operation(summary = "启用/禁用科室", description = "status=1 启用，0 停用")
    @PutMapping("/{deptId}/status")
    public ResultData<Void> updateStatus(@PathVariable Long deptId, @RequestParam Integer status) {
        Long hospitalId = identityResolver.requireBoundHospital();
        departmentManageService.updateStatus(hospitalId, deptId, status);
        return ResultData.ok();
    }

    @Operation(summary = "科室审核时间线")
    @GetMapping("/{deptId}/timeline")
    public ResultData<List<ApplyTimelineVO>> timeline(@PathVariable Long deptId) {
        Long hospitalId = identityResolver.requireBoundHospital();
        return ResultData.ok(departmentManageService.timeline(hospitalId, deptId));
    }

    @Operation(summary = "平台审核科室", description = "仅平台管理员；驳回时 auditRemark 必填")
    @PutMapping("/{deptId}/audit")
    public ResultData<Void> audit(@PathVariable Long deptId,
                                  @RequestBody @Valid AuditParam param,
                                  @RequestHeader(value = "X-User-Id", required = false) Long auditorId) {
        identityResolver.requirePlatformAdmin();
        departmentManageService.audit(deptId, param, auditorId);
        return ResultData.ok();
    }
}
