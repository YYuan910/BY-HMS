package com.bycd.apis;

import com.bycd.dto.UserDTO;
import com.bycd.result.ResultData;
import com.bycd.result.ReturnCodeEnum;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;

/**
 * 用户服务降级兜底：用户服务不可用时返回统一失败结果，避免整个链路雪崩。
 *该 bean 会被 Feign 读取
 */
@Component
@ConditionalOnClass(FeignClient.class)
public class UserFeignApiFallback implements UserFeignApi {

    @Override
    public ResultData<UserDTO> getById(Long userId) {
        return ResultData.fail(ReturnCodeEnum.RC503, "用户服务暂不可用");
    }

    @Override
    public ResultData<List<UserDTO>> listByIds(Collection<Long> ids) {
        return ResultData.fail(ReturnCodeEnum.RC503, "用户服务暂不可用");
    }
}
