package com.bycd.apis;

import com.bycd.dto.DoctorDTO;
import com.bycd.dto.DoctorQueryParam;
import com.bycd.result.PageResult;
import com.bycd.result.ResultData;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(
        name = "bycd-provider-doctor",
        contextId = "doctorFeignApi",
        path = "/doctor",
        fallback = DoctorFeignApiFallback.class
)
public interface DoctorFeignApi {

    @PostMapping("/search")
    ResultData<PageResult<DoctorDTO>> search(@RequestBody DoctorQueryParam param);

    @GetMapping("/{doctorId}")
    ResultData<DoctorDTO> getById(@PathVariable("doctorId") Long doctorId);

    @GetMapping("/batch")
    ResultData<List<DoctorDTO>> listByIds(@RequestParam("ids") List<Long> ids);
}