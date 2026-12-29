package com.bycd.auth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.bycd.auth.entity.AdminUser;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * @author Yuan
 * @desc 管理端用户查询：医院管理员绑定的医院与角色
 * @date 2026/11/17 15:20
 */
@Mapper
public interface AdminUserMapper extends BaseMapper<AdminUser> {

    /**
     * 医院管理员绑定的医院ID；平台管理员或非管理员返回 null
     */
    @Select("SELECT hospital_id FROM admin_user " +
            "WHERE account_id = #{accountId} AND admin_type = 1 AND status = 1 LIMIT 1")
    Long findHospitalId(@Param("accountId") Long accountId);

    /**
     * 管理员的角色编码，来自 role 表
     */
    @Select("SELECT r.role_code FROM admin_user_role aur " +
            "JOIN role r ON r.id = aur.role_id " +
            "WHERE aur.admin_user_id = (" +
            "    SELECT id FROM admin_user WHERE account_id = #{accountId} LIMIT 1" +
            ") AND r.status = 1")
    List<String> findRoleCodes(@Param("accountId") Long accountId);

    /**
     * 绑定角色；重复绑定由唯一键 uk_user_role 忽略
     */
    @Insert("INSERT IGNORE INTO admin_user_role (admin_user_id, role_id) " +
            "SELECT #{adminUserId}, id FROM role WHERE role_code = #{roleCode}")
    int bindRole(@Param("adminUserId") Long adminUserId, @Param("roleCode") String roleCode);
}
