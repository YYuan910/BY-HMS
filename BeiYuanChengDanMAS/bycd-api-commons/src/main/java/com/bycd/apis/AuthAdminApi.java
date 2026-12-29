package com.bycd.apis;

import com.bycd.dto.AdminProvisionDTO;
import com.bycd.result.ResultData;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 认证服务内部接口：开通医院管理员。
 *
 * <p>走 {@code /internal/**} 前缀，网关只路由 /auth/**、/user/** 等业务前缀，
 * 因此该接口公网访问不到，仅限服务间 Feign 调用。</p>
 */
@FeignClient(
        name = "bycd-auth",
        contextId = "authAdminApi",
        path = "/internal/admin",
        fallback = AuthAdminApiFallback.class
)
public interface AuthAdminApi {

    /**
     * 把申请人账号升级为医院管理员并绑定医院；已绑定则更新绑定关系。
     *
     * @return 账号ID
     */
    @PostMapping("/hospital-admin")
    ResultData<Long> provisionHospitalAdmin(@RequestBody AdminProvisionDTO dto);
}
