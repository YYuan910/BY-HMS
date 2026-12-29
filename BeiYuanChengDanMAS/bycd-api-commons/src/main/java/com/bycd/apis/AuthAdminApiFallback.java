package com.bycd.apis;

import com.bycd.dto.AdminProvisionDTO;
import com.bycd.result.ResultData;
import com.bycd.result.ReturnCodeEnum;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.stereotype.Component;

/**
 * 开通医院管理员降级兜底：认证服务不可用时审核不能算成功。
 */
@Component
@ConditionalOnClass(FeignClient.class)
public class AuthAdminApiFallback implements AuthAdminApi {

    @Override
    public ResultData<Long> provisionHospitalAdmin(AdminProvisionDTO dto) {
        return ResultData.fail(ReturnCodeEnum.RC503, "认证服务暂不可用，无法开通管理员账号");
    }
}
