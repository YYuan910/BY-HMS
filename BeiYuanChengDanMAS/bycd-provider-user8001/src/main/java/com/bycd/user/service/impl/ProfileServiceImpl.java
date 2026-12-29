package com.bycd.user.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.bycd.user.entity.Patient;
import com.bycd.user.entity.VisitPerson;
import com.bycd.user.mapper.PatientMapper;
import com.bycd.user.mapper.VisitPersonMapper;
import com.bycd.user.service.ProfileService;
import com.bycd.user.vo.ProfileVO;
import com.bycd.user.vo.VisitPersonVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.Period;
import java.util.Comparator;
import java.util.List;

/**
 * @author 贝利亚大王
 * @desc 个人中心服务实现：只聚合本服务的实名信息与就诊人，不跨服务扇出。
 * @date 2026/11/15 23:24
 */
@Service
@RequiredArgsConstructor
public class ProfileServiceImpl implements ProfileService {

    /** 实名状态：0 未认证 */
    private static final int VERIFY_NONE = 0;
    private static final int VERIFY_OK = 1;
    private static final int VERIFY_FAILED = 2;

    /** 就诊人状态：1 正常 */
    private static final int PERSON_ENABLED = 1;

    private final PatientMapper patientMapper;
    private final VisitPersonMapper visitPersonMapper;

    @Override
    public ProfileVO getMine() {
        Long accountId = StpUtil.getLoginIdAsLong();

        ProfileVO vo = new ProfileVO();
        vo.setAccountId(accountId);
        vo.setVerifyStatus(VERIFY_NONE);
        vo.setVerifyStatusDesc(verifyDesc(VERIFY_NONE));
        vo.setVisitPersonCount(0);
        vo.setVisitPersons(List.of());

        Patient patient = patientMapper.selectOne(
                Wrappers.<Patient>lambdaQuery().eq(Patient::getAccountId, accountId));
        if (patient == null) {
            // 未实名：仍然返回一个可渲染的结构，前端据此引导去认证
            return vo;
        }

        vo.setPatientId(patient.getId());
        vo.setRealName(patient.getRealName());
        vo.setIdCardMask(patient.getIdCardMask());
        vo.setGender(patient.getGender());
        vo.setGenderDesc(genderDesc(patient.getGender()));
        vo.setBirthDate(patient.getBirthDate());
        vo.setAge(ageOf(patient.getBirthDate()));
        vo.setVerifyStatus(patient.getVerifyStatus());
        vo.setVerifyStatusDesc(verifyDesc(patient.getVerifyStatus()));
        vo.setVerifyTime(patient.getVerifyTime());
        vo.setRegisteredAt(patient.getCreatedAt());

        List<VisitPerson> persons = visitPersonMapper.selectList(
                Wrappers.<VisitPerson>lambdaQuery()
                        .eq(VisitPerson::getPatientId, patient.getId())
                        .eq(VisitPerson::getStatus, PERSON_ENABLED)
                        // 默认就诊人排最前，其余按创建时间
                        .orderByDesc(VisitPerson::getIsDefault)
                        .orderByAsc(VisitPerson::getId));
        List<VisitPersonVO> personVOs = persons.stream().map(this::toVO).toList();
        vo.setVisitPersons(personVOs);
        vo.setVisitPersonCount(personVOs.size());

        VisitPersonVO defaultPerson = personVOs.stream()
                .filter(person -> person.getIsDefault() != null && person.getIsDefault() == 1)
                .findFirst()
                // 没有显式默认就诊人时退回第一个，保证"联系手机号"有值可用
                .orElse(personVOs.isEmpty() ? null : personVOs.get(0));
        vo.setDefaultVisitPerson(defaultPerson);
        vo.setContactPhone(defaultPerson == null ? null : defaultPerson.getPhone());

        return vo;
    }

    private VisitPersonVO toVO(VisitPerson person) {
        return new VisitPersonVO(
                person.getId(),
                person.getPersonName(),
                person.getIdCardMask(),
                person.getGender(),
                person.getBirthDate(),
                person.getPhone(),
                person.getRelation(),
                person.getIsDefault()
        );
    }

    /**
     * 按出生日期算周岁；出生日期为空或晚于今天返回 null
     */
    private Integer ageOf(LocalDate birthDate) {
        if (birthDate == null || birthDate.isAfter(LocalDate.now())) {
            return null;
        }
        return Period.between(birthDate, LocalDate.now()).getYears();
    }

    private String genderDesc(Integer gender) {
        if (gender == null) {
            return "未知";
        }
        return switch (gender) {
            case 1 -> "男";
            case 2 -> "女";
            default -> "未知";
        };
    }

    private String verifyDesc(Integer status) {
        if (status == null) {
            return "未认证";
        }
        return switch (status) {
            case VERIFY_OK -> "已认证";
            case VERIFY_FAILED -> "认证失败";
            default -> "未认证";
        };
    }
}
