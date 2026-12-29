package com.bycd.auth.service.impl;

import com.bycd.auth.dto.AdminAccountCreateDto;
import com.bycd.auth.entity.Account;
import com.bycd.auth.entity.AdminUser;
import com.bycd.auth.mapper.AccountMapper;
import com.bycd.auth.mapper.AdminUserMapper;
import com.bycd.auth.service.AdminAccountService;
import com.bycd.auth.support.TokenService;
import com.bycd.dto.AdminProvisionDTO;
import com.bycd.exception.BusinessException;
import com.bycd.result.ReturnCodeEnum;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Objects;

/**
 * @author Yuan
 * @desc 管理端账号操作实现
 * @date 2026/11/17 15:32
 */
@Service
@RequiredArgsConstructor
public class AdminAccountServiceImpl implements AdminAccountService {

    /** 医院管理员 */
    private static final int ADMIN_TYPE_HOSPITAL = 1;
    /** 账号类型：医院管理员 */
    private static final int USER_TYPE_HOSPITAL_ADMIN = 3;
    /** 账号类型：平台管理员 */
    private static final int USER_TYPE_PLATFORM_ADMIN = 4;

    private final AccountMapper accountMapper;
    private final AdminUserMapper adminUserMapper;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createDoctorAccount(AdminAccountCreateDto dto) {
        Long count = accountMapper.selectCount(
                Wrappers.<Account>lambdaQuery().eq(Account::getPhone, dto.getPhone()));
        if (count != null && count > 0) {
            throw new BusinessException(ReturnCodeEnum.PHONE_ALREADY_REGISTERED);
        }

        Account account = new Account();
        account.setPhone(dto.getPhone());
        account.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
        account.setUserType(2);
        account.setNickname(StringUtils.hasText(dto.getNickname())
                ? dto.getNickname()
                : "医生" + dto.getPhone().substring(dto.getPhone().length() - 4));
        account.setStatus(1);

        accountMapper.insert(account);
        return account.getId();
    }

    @Override
    public String getPhone(Long accountId) {
        Account account = accountMapper.selectById(accountId);
        if (account == null) {
            throw new BusinessException(ReturnCodeEnum.USER_NOT_FOUND);
        }
        return account.getPhone();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updatePhone(Long accountId, String phone) {
        if (phone == null || !phone.matches("^1[3-9]\\d{9}$")) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "手机号格式不正确");
        }
        Account account = accountMapper.selectById(accountId);
        if (account == null) {
            throw new BusinessException(ReturnCodeEnum.USER_NOT_FOUND);
        }
        if (!phone.equals(account.getPhone())) {
            Long count = accountMapper.selectCount(
                    Wrappers.<Account>lambdaQuery().eq(Account::getPhone, phone));
            if (count != null && count > 0) {
                throw new BusinessException(ReturnCodeEnum.PHONE_ALREADY_REGISTERED);
            }
        }
        Account update = new Account();
        update.setId(accountId);
        update.setPhone(phone);
        accountMapper.updateById(update);
    }

    @Override
    public void updateStatus(Long accountId, Integer status) {
        Account account = accountMapper.selectById(accountId);
        if (account == null) {
            throw new BusinessException(ReturnCodeEnum.USER_NOT_FOUND);
        }
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "状态只能是 0 或 1");
        }

        Account update = new Account();
        update.setId(accountId);
        update.setStatus(status);
        accountMapper.updateById(update);

        if (status == 0) {
            tokenService.logoutAll(accountId);
        }
    }

    /**
     * 医院入驻审核通过：开通/升级医院管理员账号。
     *
     * <p>幂等：同一医院重复调用只会更新绑定关系和角色，不会重复建账号。
     * 若账号已绑定其它医院则拒绝，避免一个账号管理两家医院造成数据越权。</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long provisionHospitalAdmin(AdminProvisionDTO dto) {
        if (dto == null || dto.getAccountId() == null || dto.getHospitalId() == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "账号ID和医院ID不能为空");
        }
        Account account = accountMapper.selectById(dto.getAccountId());
        if (account == null) {
            throw new BusinessException(ReturnCodeEnum.USER_NOT_FOUND, "申请人账号不存在，无法开通管理员");
        }
        if (Objects.equals(account.getUserType(), USER_TYPE_PLATFORM_ADMIN)) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "平台管理员不能变更为医院管理员");
        }

        // 1) 账号升级为医院管理员
        Account update = new Account();
        update.setId(account.getId());
        update.setUserType(USER_TYPE_HOSPITAL_ADMIN);
        update.setStatus(1);
        accountMapper.updateById(update);

        // 2) 绑定医院：一个账号只能管一家医院
        AdminUser admin = adminUserMapper.selectOne(Wrappers.<AdminUser>lambdaQuery()
                .eq(AdminUser::getAccountId, account.getId())
                .last("limit 1"));
        if (admin == null) {
            admin = new AdminUser();
            admin.setAccountId(account.getId());
            admin.setAdminType(ADMIN_TYPE_HOSPITAL);
            admin.setHospitalId(dto.getHospitalId());
            admin.setRealName(StringUtils.hasText(dto.getRealName()) ? dto.getRealName() : "医院管理员");
            admin.setPhone(account.getPhone());
            admin.setStatus(1);
            adminUserMapper.insert(admin);
        } else {
            if (admin.getHospitalId() != null
                    && admin.getHospitalId() > 0
                    && !Objects.equals(admin.getHospitalId(), dto.getHospitalId())) {
                throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "该账号已绑定其他医院");
            }
            admin.setHospitalId(dto.getHospitalId());
            if (StringUtils.hasText(dto.getRealName())) {
                admin.setRealName(dto.getRealName());
            }
            admin.setAdminType(ADMIN_TYPE_HOSPITAL);
            admin.setStatus(1);
            adminUserMapper.updateById(admin);
        }

        // 3) 绑定角色，管理端菜单与按钮权限依赖这张表
        adminUserMapper.bindRole(admin.getId(), "HOSPITAL_ADMIN");

        // 4) 旧 token 里的 userType/hospitalId 已过期，强制重新登录
        tokenService.logoutAll(account.getId());
        return account.getId();
    }
}
