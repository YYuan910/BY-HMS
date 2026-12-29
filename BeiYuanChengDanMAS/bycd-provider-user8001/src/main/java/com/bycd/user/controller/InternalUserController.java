package com.bycd.user.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.bycd.dto.VisitPersonDTO;
import com.bycd.result.ResultData;
import com.bycd.user.entity.Patient;
import com.bycd.user.entity.VisitPerson;
import com.bycd.user.mapper.PatientMapper;
import com.bycd.user.mapper.VisitPersonMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 用户服务内部接口，只给其它服务调用。
 *
 * <p>路径 /internal/** 不经过网关。</p>
 *
 * @author Yuan
 * @date 2026/11/12 10:24
 */
@RestController
@RequestMapping("/internal")
@RequiredArgsConstructor
public class InternalUserController {

    /** 一次批量查询允许的最大 ID 数，防止 URL 过长 */
    private static final int MAX_BATCH_SIZE = 200;

    private final VisitPersonMapper visitPersonMapper;
    private final PatientMapper patientMapper;

    /**
     * 根据登录账号查实名信息ID
     *
     * @return 未实名时 data 为 null
     */
    @GetMapping("/patient/{accountId}")
    public ResultData<Long> getPatientId(@PathVariable Long accountId) {
        Patient patient = patientMapper.selectOne(
                Wrappers.<Patient>lambdaQuery().eq(Patient::getAccountId, accountId));
        return ResultData.ok(patient == null ? null : patient.getId());
    }

    /**
     * 查就诊人并校验归属。
     *
     * <p>就诊人存在、状态正常、且所属 patient.accountId 等于传入 accountId 才返回数据，
     * 否则返回 null，由调用方决定报 404 还是 403。</p>
     */
    @GetMapping("/visit-person/{id}")
    public ResultData<VisitPersonDTO> getVisitPerson(@PathVariable Long id,
                                                     @RequestParam Long accountId) {
        VisitPerson person = visitPersonMapper.selectById(id);
        if (person == null || person.getStatus() == null || person.getStatus() == 0) {
            return ResultData.<VisitPersonDTO>ok(null);
        }
        Patient patient = patientMapper.selectById(person.getPatientId());
        if (patient == null || !accountId.equals(patient.getAccountId())) {
            return ResultData.<VisitPersonDTO>ok(null);
        }
        return ResultData.ok(toDTO(person, patient));
    }

    /**
     * 批量查就诊人，预约/报告列表用它一次性把 visitPersonId 翻译成姓名。
     *
     * <p>只返回状态正常的就诊人。因为不知道调用方是谁、要查谁的，
     * 这里<b>不做归属过滤</b>，调用方必须自己按 patientId 校验。</p>
     */
    @GetMapping("/visit-person/batch")
    public ResultData<List<VisitPersonDTO>> listVisitPersons(@RequestParam("ids") List<Long> ids) {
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

        List<VisitPerson> persons = visitPersonMapper.selectBatchIds(validIds);
        if (persons.isEmpty()) {
            return ResultData.ok(Collections.emptyList());
        }

        Set<Long> patientIds = persons.stream()
                .map(VisitPerson::getPatientId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, Patient> patientMap = patientIds.isEmpty()
                ? Collections.emptyMap()
                : patientMapper.selectBatchIds(patientIds).stream()
                        .collect(Collectors.toMap(Patient::getId, p -> p, (left, right) -> left));

        List<VisitPersonDTO> result = persons.stream()
                .filter(person -> person.getStatus() != null && person.getStatus() == 1)
                .map(person -> {
                    Patient patient = patientMap.get(person.getPatientId());
                    return patient == null ? null : toDTO(person, patient);
                })
                .filter(Objects::nonNull)
                .toList();
        return ResultData.ok(result);
    }

    private VisitPersonDTO toDTO(VisitPerson person, Patient patient) {
        VisitPersonDTO dto = new VisitPersonDTO();
        dto.setId(person.getId());
        dto.setPatientId(person.getPatientId());
        dto.setAccountId(patient.getAccountId());
        dto.setPersonName(person.getPersonName());
        dto.setIdCardMask(person.getIdCardMask());
        dto.setGender(person.getGender());
        dto.setBirthDate(person.getBirthDate());
        dto.setPhone(person.getPhone());
        dto.setRelation(person.getRelation());
        return dto;
    }
}
