package com.bycd.apis;

import com.bycd.dto.AuditRecordDTO;
import com.bycd.result.ResultData;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * 平台审核记录 Feign 契约。
 *
 * <p>审核流水按设计放在 bycd_platform.audit_record，业务服务通过本接口读写，
 * 不直接跨库操作。写入失败会抛出业务异常，由调用方事务回滚。</p>
 */
@FeignClient(
        name = "bycd-provider-platform",
        contextId = "platformAuditApi",
        path = "/platform/audit",
        fallback = PlatformAuditApiFallback.class
)
public interface PlatformAuditApi {

    /**
     * 写一条审核记录
     */
    @PostMapping("/record")
    ResultData<Void> record(@RequestBody AuditRecordDTO dto);

    /**
     * 按业务查审核历史，按时间倒序
     */
    @GetMapping("/history")
    ResultData<List<AuditRecordDTO>> history(@RequestParam("bizType") Integer bizType,
                                             @RequestParam("bizId") Long bizId);
}
