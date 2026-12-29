package com.bycd.apis;

import com.bycd.dto.BlacklistCreateDTO;
import com.bycd.dto.BlacklistDTO;
import com.bycd.dto.PlatformMonitorDTO;
import com.bycd.dto.ViolationRecordDTO;
import com.bycd.result.ResultData;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(
        name = "bycd-provider-appointment",
        contextId = "appointmentPlatformFeignApi",
        path = "/internal/platform"
)
public interface AppointmentPlatformFeignApi {

    @GetMapping("/blacklists")
    ResultData<List<BlacklistDTO>> listBlacklists(@RequestParam(value = "status", required = false) Integer status,
                                                  @RequestParam(value = "patientId", required = false) Long patientId);

    @PostMapping("/blacklists")
    ResultData<Long> addBlacklist(@RequestBody BlacklistCreateDTO dto);

    @PostMapping("/blacklists/{id}/release")
    ResultData<Void> releaseBlacklist(@PathVariable("id") Long id,
                                      @RequestParam("reason") String reason,
                                      @RequestParam("operatorId") Long operatorId);

    @GetMapping("/violations")
    ResultData<List<ViolationRecordDTO>> listViolations(@RequestParam(value = "patientId", required = false) Long patientId,
                                                        @RequestParam(value = "status", required = false) Integer status);

    @GetMapping("/monitor/overview")
    ResultData<PlatformMonitorDTO> monitorOverview(@RequestParam(value = "days", defaultValue = "30") Integer days,
                                                   @RequestParam(value = "hospitalId", required = false) Long hospitalId);
}
