package com.bycd.apis;

import com.bycd.dto.PatientDTO;
import com.bycd.result.ResultData;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(
        name = "bycd-provider-user",
        contextId = "userPlatformFeignApi",
        path = "/internal/platform"
)
public interface UserPlatformFeignApi {

    @GetMapping("/patients/batch")
    ResultData<List<PatientDTO>> listPatients(@RequestParam("ids") List<Long> ids);

    @GetMapping("/patient/by-account/{accountId}")
    ResultData<PatientDTO> getPatientByAccount(@PathVariable("accountId") Long accountId);
}
