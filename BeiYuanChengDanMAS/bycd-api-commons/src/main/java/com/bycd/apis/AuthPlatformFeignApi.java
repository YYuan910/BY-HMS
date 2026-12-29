package com.bycd.apis;

import com.bycd.dto.AccountBriefDTO;
import com.bycd.result.ResultData;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(
        name = "bycd-auth",
        contextId = "authPlatformFeignApi",
        path = "/internal/platform"
)
public interface AuthPlatformFeignApi {

    @GetMapping("/accounts/batch")
    ResultData<List<AccountBriefDTO>> listAccounts(@RequestParam("ids") List<Long> ids);

    @GetMapping("/account/by-phone")
    ResultData<AccountBriefDTO> getAccountByPhone(@RequestParam("phone") String phone);
}
