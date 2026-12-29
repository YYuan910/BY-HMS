package com.bycd.apis;

import com.bycd.result.ResultData;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(
        name = "bycd-provider-platform",
        contextId = "platformConfigFeignApi",
        path = "/internal/config"
)
public interface PlatformConfigFeignApi {

    @GetMapping("/value")
    ResultData<String> getValue(@RequestParam("key") String key);
}
