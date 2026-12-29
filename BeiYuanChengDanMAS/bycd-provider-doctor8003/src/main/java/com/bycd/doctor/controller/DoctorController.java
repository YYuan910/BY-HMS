package com.bycd.doctor.controller;

import com.bycd.doctor.dto.DoctorAuditParam;
import com.bycd.doctor.dto.DoctorCreateParam;
import com.bycd.doctor.dto.DoctorManageQueryParam;
import com.bycd.doctor.dto.DoctorStatusParam;
import com.bycd.doctor.dto.DoctorUpdateParam;
import com.bycd.doctor.service.DoctorService;
import com.bycd.dto.DoctorDTO;
import com.bycd.dto.DoctorQueryParam;
import com.bycd.exception.BusinessException;
import com.bycd.result.PageResult;
import com.bycd.result.ResultData;
import com.bycd.result.ReturnCodeEnum;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/9 11:35
 * @Description: 医生档案接口。
 *
 * <p>查询路径与 {@code com.bycd.apis.DoctorFeignApi} 的契约保持一致，
 * 医院服务、号源查询通过 Feign 调用；管理端接口用于医院/平台维护医生档案。</p>
 *
 * <p>权限说明：当前未加 Sa-Token 注解。实际部署时，管理端接口应只允许
 * 医院管理员（本院）和平台管理员访问，患者端只允许调用 search/getById/batch。</p>
 */
@Tag(name = "医生档案")
@Validated
@RestController
@RequestMapping("/doctor")
@RequiredArgsConstructor
public class DoctorController {

    private final DoctorService doctorService;

    @Operation(summary = "分页查询医生", description = "患者端/医院端使用，只返回审核通过且状态正常的医生")
    @PostMapping("/search")
    public ResultData<PageResult<DoctorDTO>> search(@RequestBody(required = false) DoctorQueryParam param) {
        return ResultData.ok(doctorService.searchDoctors(param));
    }

    @Operation(summary = "管理端分页查询医生", description = "可查待审核、审核驳回、停用的医生，支持工号/姓名/擅长疾病关键字")
    @PostMapping("/manage/search")
    public ResultData<PageResult<DoctorDTO>> manageSearch(
            @RequestHeader(value = "X-User-Type", required = false) Integer userType,
            @RequestHeader(value = "X-Hospital-Id", required = false) Long hospitalId,
            @Valid @RequestBody(required = false) DoctorManageQueryParam param) {
        DoctorManageQueryParam query = param == null ? new DoctorManageQueryParam() : param;
        // 医院管理员只能看本院医生；平台管理员不受限
        if (userType != null && userType == 3) {
            if (hospitalId == null || hospitalId <= 0) {
                throw new BusinessException(ReturnCodeEnum.RC403, "未绑定医院，无法查看医生");
            }
            query.setHospitalId(hospitalId);
        }
        return ResultData.ok(doctorService.manageDoctors(query));
    }

    @Operation(summary = "查询医生详情")
    @GetMapping("/{doctorId}")
    public ResultData<DoctorDTO> getById(@PathVariable("doctorId") Long doctorId) {
        return ResultData.ok(doctorService.getDoctorById(doctorId));
    }

    @Operation(summary = "按ID批量查询医生", description = "号源列表批量补全医生姓名、职称、头像，避免 N+1 查询")
    @GetMapping("/batch")
    public ResultData<List<DoctorDTO>> listByIds(@RequestParam("ids") List<Long> ids) {
        return ResultData.ok(doctorService.listDoctorsByIds(ids));
    }

    @Operation(summary = "新增医生档案", description = "新增后默认待审核、正常状态；工号在同一医院内唯一，账号全局唯一")
    @PostMapping
    public ResultData<DoctorDTO> create(
            @RequestHeader(value = "X-User-Type", required = false) Integer userType,
            @RequestHeader(value = "X-Hospital-Id", required = false) Long hospitalId,
            @Valid @RequestBody DoctorCreateParam param) {
        forceHospital(userType, hospitalId, param::setHospitalId, param.getHospitalId());
        return ResultData.ok(doctorService.createDoctor(param));
    }

    @Operation(summary = "修改医生档案", description = "只更新非空字段；审核状态、启用状态需调用独立接口")
    @PutMapping("/{doctorId}")
    public ResultData<DoctorDTO> update(
            @PathVariable("doctorId") Long doctorId,
            @RequestHeader(value = "X-User-Type", required = false) Integer userType,
            @RequestHeader(value = "X-Hospital-Id", required = false) Long hospitalId,
            @Valid @RequestBody DoctorUpdateParam param) {
        forceHospital(userType, hospitalId, param::setHospitalId, param.getHospitalId());
        return ResultData.ok(doctorService.updateDoctor(doctorId, param));
    }

    @Operation(summary = "启用/停用医生", description = "status=1正常，status=0停诊或停用")
    @PutMapping("/{doctorId}/status")
    public ResultData<DoctorDTO> updateStatus(@PathVariable("doctorId") Long doctorId,
                                              @Valid @RequestBody DoctorStatusParam param) {
        return ResultData.ok(doctorService.updateDoctorStatus(doctorId, param.getStatus()));
    }

    @Operation(summary = "医生资质审核", description = "auditStatus=1通过，2驳回；驳回时必须填写审核意见")
    @PutMapping("/{doctorId}/audit")
    public ResultData<DoctorDTO> audit(@PathVariable("doctorId") Long doctorId,
                                       @Valid @RequestBody DoctorAuditParam param) {
        return ResultData.ok(doctorService.auditDoctor(doctorId, param));
    }

    @Operation(summary = "逻辑删除医生", description = "把 status 置为 0，保留历史排班和预约关联，不物理删除")
    @DeleteMapping("/{doctorId}")
    public ResultData<Void> remove(@PathVariable("doctorId") Long doctorId) {
        doctorService.removeDoctor(doctorId);
        return ResultData.ok();
    }

    /**
     * 医院管理员只能操作本院：忽略前端传的 hospitalId，强制用网关写的医院
     */
    private void forceHospital(Integer userType, Long headerHospitalId,
                               java.util.function.Consumer<Long> setter, Long current) {
        if (userType != null && userType == 3) {
            if (headerHospitalId == null || headerHospitalId <= 0) {
                throw new BusinessException(ReturnCodeEnum.RC403, "未绑定医院，无法操作医生");
            }
            setter.accept(headerHospitalId);
        }
    }
}