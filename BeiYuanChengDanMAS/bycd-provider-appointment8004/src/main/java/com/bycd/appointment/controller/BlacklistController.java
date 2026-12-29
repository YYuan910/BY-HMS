package com.bycd.appointment.controller;

import com.bycd.appointment.service.BlacklistService;
import com.bycd.appointment.vo.BlacklistStatusVO;
import com.bycd.result.ResultData;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author 贝利亚大王
 * @desc 黑名单状态查看接口。
 *
 * <p>路径放在 {@code /appointment/blacklist} 下，复用 {@code SaTokenConfigure}
 * 对 {@code /appointment/**} 的登录拦截，不需要额外的拦截配置。</p>
 *
 * <p>注意与 {@code /appointment/{id}} 的路由优先级：Spring 会优先匹配字面量路径，
 * 所以 {@code /appointment/blacklist} 不会被当成 {@code id=blacklist}。</p>
 *
 * @date 2026/11/15 23:38
 */
@Tag(name = "黑名单", description = "黑名单状态与违约记录查询")
@RestController
@RequestMapping("/appointment/blacklist")
@RequiredArgsConstructor
public class BlacklistController {

    private final BlacklistService blacklistService;

    @Operation(summary = "我的黑名单状态",
            description = "返回是否被限制、剩余天数、规则说明、统计窗口内违约次数、违约记录与历史黑名单")
    @GetMapping
    public ResultData<BlacklistStatusVO> status() {
        return ResultData.ok(blacklistService.myStatus());
    }
}
