package com.bycd.hospital.support;

import com.bycd.apis.DoctorInternalFeignApi;
import com.bycd.dto.DoctorDTO;
import com.bycd.exception.BusinessException;
import com.bycd.result.ReturnCodeEnum;
import com.bycd.util.ResultDataUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 医生身份解析器。
 *
 * 医院服务的数据库里没有医生账号信息，所以用网关写入的账号ID调用医生服务，
 * 换取 doctorId、hospitalId、deptId，避免相信前端传的 doctorId。
 *
 * @author 贝利亚大王
 * @date 2026/11/19
 */
@Component
@RequiredArgsConstructor
public class DoctorIdentityResolver {

    private final DoctorInternalFeignApi doctorInternalFeignApi;

    /**
     * 取医生档案，不存在直接报错。
     */
    public DoctorDTO requireDoctor(Long accountId) {
        if (accountId == null) {
            throw new BusinessException(ReturnCodeEnum.RC401);
        }
        DoctorDTO doctor = ResultDataUtils.getData(doctorInternalFeignApi.getByAccount(accountId));
        if (doctor == null) {
            throw new BusinessException(ReturnCodeEnum.DOCTOR_PROFILE_NOT_FOUND);
        }
        return doctor;
    }

    /**
     * 取档案并校验可以出诊：审核通过且状态正常。
     */
    public DoctorDTO requireActiveDoctor(Long accountId) {
        DoctorDTO doctor = requireDoctor(accountId);
        if (!Objects.equals(doctor.getAuditStatus(), 1)
                || !Objects.equals(doctor.getStatus(), 1)) {
            throw new BusinessException(ReturnCodeEnum.DOCTOR_PROFILE_NOT_FOUND,
                    "医生档案未通过审核或已停用，暂不能排班");
        }
        return doctor;
    }
}
