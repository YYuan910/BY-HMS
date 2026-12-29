package com.bycd.auth.service;

import com.bycd.auth.dto.AdminAccountCreateDto;
import com.bycd.dto.AdminProvisionDTO;

/**
 * @author Yuan
 * @desc 管理端账号操作
 * @date 2026/11/17 15:31
 */
public interface AdminAccountService {

    /**
     * 创建医生登录账号（user_type=2）
     *
     * @return 新账号ID
     */
    Long createDoctorAccount(AdminAccountCreateDto dto);

    /**
     * 启用/禁用账号；禁用时注销该账号所有 token
     */
    void updateStatus(Long accountId, Integer status);

    /** 查询账号手机号 */
    String getPhone(Long accountId);

    /** 修改账号手机号（手机号唯一） */
    void updatePhone(Long accountId, String phone);

    /**
     * 医院入驻审核通过后开通医院管理员：
     * 1) 申请人账号升级为 user_type=3；
     * 2) 写入/更新 admin_user 绑定医院；
     * 3) 绑定 HOSPITAL_ADMIN 角色；
     * 4) 踢掉旧 token，强制重新登录刷新 hospitalId。
     *
     * @return 账号ID
     */
    Long provisionHospitalAdmin(AdminProvisionDTO dto);
}
