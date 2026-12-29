package com.bycd.platform.controller;

import com.bycd.dto.AuditRecordDTO;
import com.bycd.platform.dto.AuditRecordQueryParam;
import com.bycd.platform.service.AuditRecordService;
import com.bycd.result.PageResult;
import com.bycd.result.ResultData;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 审核记录接口。
 *
 * <p>{@code /platform/**} 在网关只放行平台管理员（userType=4）；
 * 服务间 Feign 调用不经过网关，直接访问 provider。</p>
 *
 * @author 贝利亚大王
 * @date 2026/11/18
 */
@Tag(name = "审核记录", description = "审核流水写入与查询")
@RestController
@RequestMapping("/platform/audit")
@RequiredArgsConstructor
public class AuditRecordController {

    private final AuditRecordService auditRecordService;

    @Operation(summary = "写审核记录", description = "业务服务审核成功后调用，失败时调用方回滚自身事务")
    @PostMapping("/record")
    public ResultData<Void> record(@RequestBody AuditRecordDTO dto) {
        auditRecordService.record(dto);
        return ResultData.ok();
    }

    @Operation(summary = "审核历史", description = "进度时间线用，按时间倒序")
    @GetMapping("/history")
    public ResultData<List<AuditRecordDTO>> history(@RequestParam Integer bizType,
                                                    @RequestParam Long bizId) {
        return ResultData.ok(auditRecordService.history(bizType, bizId));
    }

    @Operation(summary = "审核流水分页")
    @GetMapping("/page")
    public ResultData<PageResult<AuditRecordDTO>> page(AuditRecordQueryParam param) {
        return ResultData.ok(auditRecordService.page(param));
    }
}
