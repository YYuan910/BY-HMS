package com.bycd.user.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.bycd.exception.BusinessException;
import com.bycd.result.ReturnCodeEnum;
import com.bycd.user.dto.VisitPersonDto;
import com.bycd.user.entity.Patient;
import com.bycd.user.entity.VisitPerson;
import com.bycd.user.mapper.PatientMapper;
import com.bycd.user.mapper.VisitPersonMapper;
import com.bycd.user.service.VisitPersonService;
import com.bycd.user.support.IdCardCrypto;
import com.bycd.user.support.IdCardUtils;
import com.bycd.user.vo.VisitPersonVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * @author Yuan
 * @desc   就诊人服务实现
 * @date 2026/11/11 16:54
 */
@Service
@RequiredArgsConstructor
public class VisitPersonServiceImpl implements VisitPersonService {

    private final PatientMapper patientMapper;
    private final VisitPersonMapper visitPersonMapper;
    private final IdCardCrypto idCardCrypto;

    @Value("${bycd.user.max-visit-person:5}")
    private int maxVisitPerson;
    /**
     * 根据用户ID查询就诊人列表
     *
     * @return 就诊人列表
     */
    @Override
    public List<VisitPersonVO> list() {
        Patient patient = requireVerifiedPatient();
        List<VisitPerson> list = visitPersonMapper.selectList(
                Wrappers.<VisitPerson>lambdaQuery()
                        .eq(VisitPerson::getPatientId, patient.getId())
                        .eq(VisitPerson::getStatus, 1)
                        .orderByDesc(VisitPerson::getIsDefault)
                        .orderByAsc(VisitPerson::getId));
        return list.stream().map(this::toVO).toList();
    }

    /**
     * 添加就诊人
     *
     * @param dto 就诊人信息
     * @return 添加的就诊人信息
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public VisitPersonVO add(VisitPersonDto dto) {
        Patient patient = requireVerifiedPatient();

        long count = visitPersonMapper.selectCount(
                Wrappers.<VisitPerson>lambdaQuery()
                        .eq(VisitPerson::getPatientId, patient.getId())
                        .eq(VisitPerson::getStatus, 1));
        if (count >= maxVisitPerson) {
            throw new BusinessException(ReturnCodeEnum.PERSON_LIMIT_EXCEEDED);
        }

        if (!IdCardUtils.isValid(dto.getIdCard())) {
            throw new BusinessException(ReturnCodeEnum.ID_CARD_INVALID);
        }

        String hash = idCardCrypto.hash(dto.getIdCard());
        long dup = visitPersonMapper.selectCount(
                Wrappers.<VisitPerson>lambdaQuery()
                        .eq(VisitPerson::getPatientId, patient.getId())
                        .eq(VisitPerson::getIdCardHash, hash));
        if (dup > 0) {
            throw new BusinessException(ReturnCodeEnum.PERSON_DUPLICATED);
        }

        VisitPerson person = new VisitPerson(
                null,                                          // id
                patient.getId(),                               // patientId
                dto.getPersonName(),                           // personName
                idCardCrypto.encrypt(dto.getIdCard()),         // idCardCipher
                IdCardUtils.mask(dto.getIdCard()),             // idCardMask
                hash,                                          // idCardHash
                IdCardUtils.gender(dto.getIdCard()),           // gender
                IdCardUtils.birthDate(dto.getIdCard()),        // birthDate
                dto.getPhone(),                                // phone
                dto.getRelation(),                             // relation
                0,                                             // isDefault
                1,                                             // status
                null,                                          // createdAt
                null                                           // updatedAt
        );
        visitPersonMapper.insert(person);

        if (dto.getIsDefault() != null && dto.getIsDefault() == 1) {
            changeDefault(patient.getId(), person.getId());
            person.setIsDefault(1);
        }
        return toVO(person);
    }

    /**
     * 更新就诊人信息
     *
     * @param id  就诊人ID
     * @param dto 就诊人信息
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, VisitPersonDto dto) {
        Patient patient = requireVerifiedPatient();
        VisitPerson person = findOwned(patient.getId(), id);

        if (!IdCardUtils.isValid(dto.getIdCard())) {
            throw new BusinessException(ReturnCodeEnum.ID_CARD_INVALID);
        }

        String hash = idCardCrypto.hash(dto.getIdCard());
        long dup = visitPersonMapper.selectCount(
                Wrappers.<VisitPerson>lambdaQuery()
                        .eq(VisitPerson::getPatientId, patient.getId())
                        .eq(VisitPerson::getIdCardHash, hash)
                        .ne(VisitPerson::getId, id));
        if (dup > 0) {
            throw new BusinessException(ReturnCodeEnum.PERSON_DUPLICATED);
        }

        VisitPerson update = new VisitPerson(
                id,                                            // id
                person.getPatientId(),                         // patientId
                dto.getPersonName(),                           // personName
                idCardCrypto.encrypt(dto.getIdCard()),         // idCardCipher
                IdCardUtils.mask(dto.getIdCard()),             // idCardMask
                hash,                                          // idCardHash
                IdCardUtils.gender(dto.getIdCard()),           // gender
                IdCardUtils.birthDate(dto.getIdCard()),        // birthDate
                dto.getPhone(),                                // phone
                dto.getRelation(),                             // relation
                null,                                          // isDefault 不变
                null,                                          // status 不变
                null,                                          // createdAt
                null                                           // updatedAt
        );
        visitPersonMapper.updateById(update);

        if (dto.getIsDefault() != null && dto.getIsDefault() == 1) {
            changeDefault(patient.getId(), id);
        }
    }

    /**
     * 删除就诊人
     *
     * @param id 就诊人ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Patient patient = requireVerifiedPatient();
        findOwned(patient.getId(), id);

        visitPersonMapper.updateById(new VisitPerson(
                id, null, null, null, null, null, null, null, null, null,
                0,     // isDefault
                0,     // status = 停用
                null, null
        ));

        // 如果删的是默认就诊人，把剩下的第一个设为默认
        VisitPerson first = visitPersonMapper.selectOne(
                Wrappers.<VisitPerson>lambdaQuery()
                        .eq(VisitPerson::getPatientId, patient.getId())
                        .eq(VisitPerson::getStatus, 1)
                        .orderByAsc(VisitPerson::getId)
                        .last("limit 1"));
        if (first != null) {
            changeDefault(patient.getId(), first.getId());
        }
    }

    /**
     * 设置默认就诊人
     *
     * @param id 就诊人ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setDefault(Long id) {
        Patient patient = requireVerifiedPatient();
        findOwned(patient.getId(), id);
        changeDefault(patient.getId(), id);
    }

    /**
     * 修改默认就诊人
     *
     * @param patientId 患者ID
     * @param personId  就诊人ID
     */
    private void changeDefault(Long patientId, Long personId) {
        visitPersonMapper.update(null, Wrappers.<VisitPerson>lambdaUpdate()
                .eq(VisitPerson::getPatientId, patientId)
                .set(VisitPerson::getIsDefault, 0));
        visitPersonMapper.update(null, Wrappers.<VisitPerson>lambdaUpdate()
                .eq(VisitPerson::getId, personId)
                .set(VisitPerson::getIsDefault, 1));
    }

    /**
     * 根据患者ID和就诊人ID查询就诊人
     *
     * @param patientId 患者ID
     * @param id        就诊人ID
     * @return 就诊人
     */
    private VisitPerson findOwned(Long patientId, Long id) {
        VisitPerson person = visitPersonMapper.selectOne(
                Wrappers.<VisitPerson>lambdaQuery()
                        .eq(VisitPerson::getId, id)
                        .eq(VisitPerson::getPatientId, patientId)
                        .eq(VisitPerson::getStatus, 1));
        if (person == null) {
            throw new BusinessException(ReturnCodeEnum.PERSON_NOT_FOUND);
        }
        return person;
    }

    /**
     * 获取当前登录的患者信息
     *
     * @return 患者信息
     */
    private Patient requireVerifiedPatient() {
        Long accountId = StpUtil.getLoginIdAsLong();
        Patient patient = patientMapper.selectOne(
                Wrappers.<Patient>lambdaQuery().eq(Patient::getAccountId, accountId));
        if (patient == null || patient.getVerifyStatus() == null || patient.getVerifyStatus() != 1) {
            throw new BusinessException(ReturnCodeEnum.REALNAME_REQUIRED);
        }
        return patient;
    }

    /**
     * 将就诊人转换为就诊人VO
     *
     * @param person 就诊人
     * @return 就诊人VO
     */
    private VisitPersonVO toVO(VisitPerson person) {
        return new VisitPersonVO(
                person.getId(),           // id
                person.getPersonName(),   // personName
                person.getIdCardMask(),   // idCardMask
                person.getGender(),       // gender
                person.getBirthDate(),    // birthDate
                person.getPhone(),        // phone
                person.getRelation(),     // relation
                person.getIsDefault()     // isDefault
        );
    }
}
