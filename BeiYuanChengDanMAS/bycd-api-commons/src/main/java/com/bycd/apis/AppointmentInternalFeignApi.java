package com.bycd.apis;

import com.bycd.dto.AppointmentDTO;
import com.bycd.result.ResultData;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * @author 贝利亚大王
 * @desc 预约服务内部接口（服务间调用，不经过网关鉴权）。
 *
 * <p>报告详情要展示"关联预约单号"，医院服务用它回查预约快照。
 * 走 {@code /internal/**} 而不是 {@code /appointment/{id}}，因为后者挂了居民登录拦截，
 * 服务间调用没有居民 token 会被 401。</p>
 *
 * @date 2026/11/15 23:07
 */
@FeignClient(
        name = "bycd-provider-appointment",
        contextId = "appointmentInternalFeignApi",
        path = "/internal/appointment"
)
public interface AppointmentInternalFeignApi {

    /**
     * 预约快照
     *
     * @param appointmentId 预约ID
     * @return 预约不存在时 data 为 null
     */
    @GetMapping("/{appointmentId}/snapshot")
    ResultData<AppointmentDTO> getSnapshot(@PathVariable("appointmentId") Long appointmentId);
}
