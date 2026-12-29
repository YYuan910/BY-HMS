package com.bycd.hospital.controller;

import com.bycd.hospital.dto.ReportQueryParam;
import com.bycd.hospital.dto.ReportSaveParam;
import com.bycd.hospital.service.ReportService;
import com.bycd.hospital.support.ResidentIdentityResolver;
import com.bycd.hospital.vo.ReportDetailVO;
import com.bycd.hospital.vo.ReportListItemVO;
import com.bycd.hospital.vo.ReportStatVO;
import com.bycd.result.PageResult;
import com.bycd.result.ResultData;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author 贝利亚大王
 * @desc 检验检查报告接口。
 *
 * <p>两类路径分开，方便网关按前缀做权限控制：</p>
 * <ul>
 *     <li>{@code /report/**}：居民端，只读自己的已发布报告</li>
 *     <li>{@code /report/manage/**}：管理端，仅医院管理员/平台管理员（网关规则拦截）</li>
 * </ul>
 *
 * <p>居民身份来自网关写入的 {@code X-Patient-Id}，详见 {@link ResidentIdentityResolver}。</p>
 *
 * @date 2026/11/15 23:12
 */
@Tag(name = "检验报告", description = "报告列表、报告详情、报告录入与发布")
@RestController
@RequestMapping("/report")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;
    private final ResidentIdentityResolver identityResolver;

    /* ==================== 居民端 ==================== */

    @Operation(summary = "我的报告列表",
            description = "只返回已发布的本人报告；支持类型(1检验/2检查)、日期区间、就诊人、关键字筛选")
    @GetMapping("/list")
    public ResultData<PageResult<ReportListItemVO>> list(@Valid ReportQueryParam param) {
        return ResultData.ok(reportService.myPage(param));
    }

    @Operation(summary = "我的报告数量统计", description = "用于个人中心角标：总数、检验数、检查数、含异常的报告数")
    @GetMapping("/stat")
    public ResultData<ReportStatVO> stat() {
        return ResultData.ok(reportService.myStat());
    }

    @Operation(summary = "报告详情", description = "报告头 + 明细项(含参考范围/异常标记) + 关联就诊信息")
    @GetMapping("/{id}")
    public ResultData<ReportDetailVO> detail(@PathVariable Long id) {
        return ResultData.ok(reportService.detail(id));
    }

    /* ==================== 管理端 ==================== */

    @Operation(summary = "录入报告（管理端）", description = "报告头 + 明细项一次性提交；录入后为待发布状态")
    @PostMapping("/manage")
    public ResultData<Long> create(@Valid @RequestBody ReportSaveParam param) {
        Long scope = identityResolver.requireManagerHospitalScope();
        return ResultData.ok(reportService.create(param, scope));
    }

    @Operation(summary = "发布报告（管理端）", description = "待发布 → 已发布，发布后居民可见")
    @PutMapping("/manage/{id}/publish")
    public ResultData<Void> publish(@PathVariable Long id) {
        Long scope = identityResolver.requireManagerHospitalScope();
        reportService.publish(id, scope);
        return ResultData.ok();
    }

    @Operation(summary = "作废报告（管理端）", description = "已发布/待发布 → 已作废，居民不可再查看")
    @PutMapping("/manage/{id}/revoke")
    public ResultData<Void> revoke(@PathVariable Long id) {
        Long scope = identityResolver.requireManagerHospitalScope();
        reportService.revoke(id, scope);
        return ResultData.ok();
    }
}
