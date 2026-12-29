package com.bycd.apis;

import com.bycd.dto.UserDTO;
import com.bycd.result.ResultData;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Collection;
import java.util.List;

/**
 * 用户服务 Feign 契约。
 */
@FeignClient(
        name = "bycd-provider-user",
        contextId = "userFeignApi",
        path = "/user",
        fallback = UserFeignApiFallback.class
)
public interface UserFeignApi {

    /**
     * 根据用户ID查询用户信息
     */
    @GetMapping("/{userId}")
    ResultData<UserDTO> getById(@PathVariable("userId") Long userId);

    /**
     * 批量查询用户信息
     */
    @GetMapping("/batch")
    ResultData<List<UserDTO>> listByIds(@RequestParam("ids") Collection<Long> ids);
}
