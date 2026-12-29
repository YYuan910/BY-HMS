package com.bycd.hospital.controller;

import com.bycd.dto.DoctorDTO;
import com.bycd.hospital.service.HospitalQueryService;
import com.bycd.hospital.service.ScheduleQueryService;
import com.bycd.hospital.vo.DepartmentVO;
import com.bycd.hospital.vo.ExpertVO;
import com.bycd.hospital.vo.HospitalVO;
import com.bycd.result.PageResult;
import com.bycd.result.ResultData;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/9 11:50
 * @Description: 号源查询-分类查询与按疾病找专家。
 *
 * <p>前端典型调用顺序：医院列表 -> 科室树 -> 医生列表 -> 医生排班 -> 时段号源。</p>
 */
@Tag(name = "号源查询-分类查询")
@Validated
@RestController
@RequestMapping("/hospital/query")
@RequiredArgsConstructor
public class HospitalQueryController {

    private final HospitalQueryService hospitalQueryService;
    private final ScheduleQueryService scheduleQueryService;

    @Operation(summary = "医院列表", description = "只返回审核通过且启用的医院")
    @GetMapping("/hospitals")
    public ResultData<PageResult<HospitalVO>> listHospitals(
            @Parameter(description = "医院名称/简称关键字")
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") @Min(value = 1, message = "页码不能小于1") long pageNum,
            @RequestParam(defaultValue = "20")
            @Min(value = 1, message = "每页条数不能小于1")
            @Max(value = 100, message = "每页条数不能超过100") long pageSize) {
        return ResultData.ok(hospitalQueryService.listHospitals(keyword, pageNum, pageSize));
    }

    @Operation(summary = "医院科室树", description = "只返回审核通过且启用的科室，按 sortNo 排序并组装父子结构")
    @GetMapping("/hospitals/{hospitalId}/departments")
    public ResultData<List<DepartmentVO>> listDepartments(
            @PathVariable("hospitalId") Long hospitalId) {
        return ResultData.ok(hospitalQueryService.listDepartments(hospitalId));
    }

    @Operation(summary = "医院/科室下的医生", description = "调用医生服务查询，只返回审核通过且状态正常的医生")
    @GetMapping("/hospitals/{hospitalId}/doctors")
    public ResultData<PageResult<DoctorDTO>> listDoctors(
            @PathVariable("hospitalId") Long hospitalId,
            @RequestParam(required = false) Long deptId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") @Min(value = 1, message = "页码不能小于1") long pageNum,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "每页条数不能小于1")
            @Max(value = 100, message = "每页条数不能超过100") long pageSize) {
        return ResultData.ok(hospitalQueryService.listDoctors(
                hospitalId, deptId, keyword, pageNum, pageSize));
    }

    @Operation(summary = "按疾病搜索专家", description = "匹配医生擅长疾病，并返回最近可约日期和未来可预约天数内的剩余号源")
    @GetMapping("/experts")
    public ResultData<PageResult<ExpertVO>> searchExperts(
            @Parameter(description = "疾病名称，例如：高血压")
            @RequestParam("disease") @NotBlank(message = "请输入疾病名称")
            @Size(max = 50, message = "疾病名称不能超过50个字符") String disease,
            @RequestParam(required = false) Long hospitalId,
            @RequestParam(required = false) Long deptId,
            @RequestParam(defaultValue = "1") @Min(value = 1, message = "页码不能小于1") long pageNum,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "每页条数不能小于1")
            @Max(value = 100, message = "每页条数不能超过100") long pageSize) {
        return ResultData.ok(scheduleQueryService.searchExperts(
                disease, hospitalId, deptId, pageNum, pageSize));
    }
}
