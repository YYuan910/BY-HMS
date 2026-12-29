package com.bycd.platform.service;

import com.bycd.apis.AppointmentPlatformFeignApi;
import com.bycd.dto.HospitalStatDTO;
import com.bycd.dto.PlatformMonitorDTO;
import com.bycd.util.ResultDataUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PlatformMonitorService {

    private final AppointmentPlatformFeignApi appointmentPlatformFeignApi;
    private final PlatformLookupService lookupService;

    public PlatformMonitorDTO overview(Integer days, Long hospitalId) {
        PlatformMonitorDTO overview = ResultDataUtils.getData(
                appointmentPlatformFeignApi.monitorOverview(days, hospitalId));
        if (overview == null) {
            overview = new PlatformMonitorDTO();
        }
        List<HospitalStatDTO> stats = overview.getHospitalStats();
        if (stats != null && !stats.isEmpty()) {
            Map<Long, String> names = lookupService.hospitalNames(stats.stream()
                    .map(HospitalStatDTO::getHospitalId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet()));
            stats.forEach(stat -> stat.setHospitalName(names.get(stat.getHospitalId())));
        }
        return overview;
    }
}
