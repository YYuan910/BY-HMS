package com.bycd.apis;

import com.bycd.dto.AuditRecordDTO;
import com.bycd.result.ResultData;
import com.bycd.result.ReturnCodeEnum;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/**
 * 平台审核记录降级兜底。
 *
 * <p>写失败必须让调用方感知（返回 503），否则审核状态改了却没有流水；
 * 读失败返回空列表，进度页仍可展示本地提交记录。</p>
 */
@Component
@ConditionalOnClass(FeignClient.class)
public class PlatformAuditApiFallback implements PlatformAuditApi {

    @Override
    public ResultData<Void> record(AuditRecordDTO dto) {
        return ResultData.fail(ReturnCodeEnum.RC503, "审核记录服务暂不可用");
    }

    @Override
    public ResultData<List<AuditRecordDTO>> history(Integer bizType, Long bizId) {
        return ResultData.ok(Collections.emptyList());
    }
}
