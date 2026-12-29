package com.bycd.auth.controller;

import com.bycd.auth.service.AdminAccountService;
import com.bycd.dto.AdminProvisionDTO;
import com.bycd.result.ResultData;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 内部接口：只给其它微服务通过 Feign 调用。
 *
 * <p>前缀是 {@code /internal/**}，网关不路由，公网访问不到；
 * SaTokenConfigure 里也放行了该前缀，避免服务间调用没有 token 被拦。</p>
 *
 * @author 贝利亚大王
 * @date 2026/11/18
 */
@Tag(name = "内部-账号", description = "服务间调用，公网不可达")
@RestController
@RequestMapping("/internal/admin")
@RequiredArgsConstructor
public class InternalAccountController {

    private final AdminAccountService adminAccountService;

    @Operation(summary = "开通医院管理员", description = "医院入驻审核通过后调用；账号升级为医院管理员并绑定医院")
    @PostMapping("/hospital-admin")
    public ResultData<Long> provisionHospitalAdmin(@RequestBody AdminProvisionDTO dto) {
        return ResultData.ok(adminAccountService.provisionHospitalAdmin(dto));
    }
}
