package com.bycd.appointment.service;

import com.bycd.dto.BlacklistCreateDTO;
import com.bycd.dto.BlacklistDTO;
import com.bycd.dto.DailyStatDTO;
import com.bycd.dto.HospitalStatDTO;
import com.bycd.dto.PlatformMonitorDTO;
import com.bycd.dto.ViolationRecordDTO;

import java.util.List;

public interface PlatformAdminService {

    List<BlacklistDTO> listBlacklists(Integer status, Long patientId);

    Long addBlacklist(BlacklistCreateDTO dto);

    void releaseBlacklist(Long id, String reason, Long operatorId);

    List<ViolationRecordDTO> listViolations(Long patientId, Integer status);

    PlatformMonitorDTO monitorOverview(Integer days, Long hospitalId);
}
