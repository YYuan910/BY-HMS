package com.bycd.user.service.impl;
import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.bycd.exception.BusinessException;
import com.bycd.result.ReturnCodeEnum;
import com.bycd.user.dto.RealNameDto;
import com.bycd.user.entity.Patient;
import com.bycd.user.entity.VisitPerson;
import com.bycd.user.mapper.PatientMapper;
import com.bycd.user.mapper.VisitPersonMapper;
import com.bycd.user.service.RealNameService;
import com.bycd.user.support.IdCardCrypto;
import com.bycd.user.support.IdCardUtils;
import com.bycd.user.support.JuheIdCardClient;
import com.bycd.user.vo.PatientVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * @author Yuan
 * @desc   实名认证服务实现
 * @date 2026/11/11 16:32
 */

@Slf4j
@Service
@RequiredArgsConstructor
public class RealNameServiceImpl implements RealNameService {

    private final PatientMapper patientMapper;
    private final VisitPersonMapper visitPersonMapper;
    private final IdCardCrypto idCardCrypto;
    private final JuheIdCardClient juheIdCardClient;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PatientVO verify(RealNameDto dto) {
        if (!IdCardUtils.isValid(dto.getIdCard())) {
            throw new BusinessException(ReturnCodeEnum.ID_CARD_INVALID);
        }

        Long accountId = StpUtil.getLoginIdAsLong();
        Patient exist = patientMapper.selectOne(
                Wrappers.<Patient>lambdaQuery().eq(Patient::getAccountId, accountId));

        // 已认证且身份证没变，直接返回，不再付费调用
        if (exist != null
                && exist.getVerifyStatus() != null
                && exist.getVerifyStatus() == 1
                && dto.getIdCard().equals(idCardCrypto.decrypt(exist.getIdCardCipher()))) {
            ensureSelfVisitPerson(exist, dto.getIdCard());
            return toVO(exist);
        }

        if (!juheIdCardClient.verify(dto.getRealName(), dto.getIdCard())) {
            throw new BusinessException(ReturnCodeEnum.REALNAME_FAILED);
        }

        Patient patient = new Patient(
                exist == null ? null : exist.getId(),          // id
                accountId,                                     // accountId
                dto.getRealName(),                             // realName
                idCardCrypto.encrypt(dto.getIdCard()),         // idCardCipher
                IdCardUtils.mask(dto.getIdCard()),             // idCardMask
                IdCardUtils.gender(dto.getIdCard()),           // gender
                IdCardUtils.birthDate(dto.getIdCard()),        // birthDate
                1,                                             // verifyStatus
                LocalDateTime.now(),                           // verifyTime
                1,                                             // status
                null,                                          // createdAt
                null                                           // updatedAt
        );

        if (exist == null) {
            patientMapper.insert(patient);
        } else {
            patientMapper.updateById(patient);
        }
        ensureSelfVisitPerson(patient, dto.getIdCard());
        return toVO(patient);
    }

    /**
     * 实名成功后，自动把本人补成一条就诊人，relation=本人。
     *
     * <p>这样预约时可以直接选“本人”，不用先手动添加。
     * 失败不阻断实名主流程，只记日志。</p>
     */
    private void ensureSelfVisitPerson(Patient patient, String idCard) {
        if (patient == null || patient.getId() == null) {
            return;
        }
        try {
            VisitPerson exist = visitPersonMapper.selectOne(
                    Wrappers.<VisitPerson>lambdaQuery()
                            .eq(VisitPerson::getPatientId, patient.getId())
                            .eq(VisitPerson::getRelation, "本人")
                            .last("limit 1"));

            Long defaultCount = visitPersonMapper.selectCount(
                    Wrappers.<VisitPerson>lambdaQuery()
                            .eq(VisitPerson::getPatientId, patient.getId())
                            .eq(VisitPerson::getIsDefault, 1));

            int isDefault;
            if (exist != null) {
                isDefault = exist.getIsDefault() == null ? 0 : exist.getIsDefault();
            } else {
                isDefault = (defaultCount == null || defaultCount == 0) ? 1 : 0;
            }

            if (exist == null) {
                visitPersonMapper.insert(VisitPerson.builder()
                        .patientId(patient.getId())
                        .personName(patient.getRealName())
                        .idCardCipher(idCardCrypto.encrypt(idCard))
                        .idCardMask(IdCardUtils.mask(idCard))
                        .idCardHash(idCardCrypto.hash(idCard))
                        .gender(patient.getGender())
                        .birthDate(patient.getBirthDate())
                        .relation("本人")
                        .isDefault(isDefault)
                        .status(1)
                        .build());
            } else {
                exist.setPersonName(patient.getRealName());
                exist.setIdCardCipher(idCardCrypto.encrypt(idCard));
                exist.setIdCardMask(IdCardUtils.mask(idCard));
                exist.setIdCardHash(idCardCrypto.hash(idCard));
                exist.setGender(patient.getGender());
                exist.setBirthDate(patient.getBirthDate());
                exist.setStatus(1);
                visitPersonMapper.updateById(exist);
            }
        } catch (Exception e) {
            log.warn("自动创建本人就诊人失败，patientId={}", patient.getId(), e);
        }
    }

    @Override
    public PatientVO getMine() {
        Long accountId = StpUtil.getLoginIdAsLong();
        Patient patient = patientMapper.selectOne(
                Wrappers.<Patient>lambdaQuery().eq(Patient::getAccountId, accountId));
        return patient == null ? null : toVO(patient);
    }

    private PatientVO toVO(Patient patient) {
        return new PatientVO(
                patient.getId(),          // id
                patient.getRealName(),    // realName
                patient.getIdCardMask(),  // idCardMask
                patient.getGender(),      // gender
                patient.getBirthDate(),   // birthDate
                patient.getVerifyStatus() // verifyStatus
        );
    }
}