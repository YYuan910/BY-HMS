package com.bycd.controller;

import com.bycd.result.ResultData;
import com.bycd.result.ReturnCodeEnum;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/11 15:10
 * @Description: 网关熔断/降级兜底。
 */
@RestController
@RequestMapping("/fallback")
public class FallbackController {

    @GetMapping("/service-unavailable")
    public Mono<ResultData<Void>> serviceUnavailable() {
        return Mono.just(ResultData.fail(ReturnCodeEnum.RC503));
    }
}
