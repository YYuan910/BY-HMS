package com.bycd.user.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.bycd.dto.PatientDTO;
import com.bycd.result.ResultData;
import com.bycd.user.entity.Patient;
import com.bycd.user.mapper.PatientMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/internal/platform")
@RequiredArgsConstructor
public class InternalPlatformUserController {

    private static final int MAX_BATCH_SIZE = 200;

    private final PatientMapper patientMapper;

    @GetMapping("/patients/batch")
    public ResultData<List<PatientDTO>> listPatients(@RequestParam("ids") List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return ResultData.ok(Collections.emptyList());
        }
        List<Long> validIds = ids.stream()
                .filter(Objects::nonNull)
                .distinct()
                .limit(MAX_BATCH_SIZE)
                .toList();
        if (validIds.isEmpty()) {
            return ResultData.ok(Collections.emptyList());
        }
        return ResultData.ok(patientMapper.selectBatchIds(validIds).stream()
                .map(this::toDTO)
                .toList());
    }

    @GetMapping("/patient/by-account/{accountId}")
    public ResultData<PatientDTO> getPatientByAccount(@PathVariable Long accountId) {
        Patient patient = patientMapper.selectOne(Wrappers.<Patient>lambdaQuery()
                .eq(Patient::getAccountId, accountId)
                .orderByAsc(Patient::getId)
                .last("LIMIT 1"));
        return ResultData.ok(patient == null ? null : toDTO(patient));
    }

    private PatientDTO toDTO(Patient patient) {
        PatientDTO dto = new PatientDTO();
        dto.setId(patient.getId());
        dto.setAccountId(patient.getAccountId());
        dto.setRealName(patient.getRealName());
        dto.setIdCardMask(patient.getIdCardMask());
        dto.setGender(patient.getGender());
        dto.setBirthDate(patient.getBirthDate());
        dto.setVerifyStatus(patient.getVerifyStatus());
        return dto;
    }
}
