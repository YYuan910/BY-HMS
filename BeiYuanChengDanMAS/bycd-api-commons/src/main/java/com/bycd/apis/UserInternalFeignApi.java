package com.bycd.apis;
import com.bycd.dto.VisitPersonDTO;
import com.bycd.result.ResultData;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * @author Yuan
 * @desc 用户服务内部接口。
 * 预约服务用它校验就诊人是否属于当前登录账号，并拿到 patientId。
 * @date 2026/11/12 9:51
 */
@FeignClient(
        name = "bycd-provider-user",
        contextId = "userInternalFeignApi",
        path = "/internal"
)
public interface UserInternalFeignApi {

    /**
     * 查询就诊人并校验归属。
     *
     * @param id        就诊人ID
     * @param accountId 当前登录账号ID
     * @return 不属于该账号时 data 为 null
     */
    @GetMapping("/visit-person/{id}")
    ResultData<VisitPersonDTO> getVisitPerson(@PathVariable("id") Long id,
                                              @RequestParam("accountId") Long accountId);

    /**
     * 根据登录账号查实名信息ID
     *
     * @return 未实名时 data 为 null
     */
    @GetMapping("/patient/{accountId}")
    ResultData<Long> getPatientId(@PathVariable("accountId") Long accountId);

    /**
     * 批量查询就诊人，预约列表/报告列表用它一次性把 visitPersonId 翻译成姓名。
     *
     * @param ids 就诊人ID集合
     * @return 不存在或已停用的就诊人不会出现在结果里
     */
    @GetMapping("/visit-person/batch")
    ResultData<List<VisitPersonDTO>> listVisitPersons(@RequestParam("ids") List<Long> ids);
}
