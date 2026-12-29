package com.bycd.auth.support;

import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.SaTokenInfo;
import cn.dev33.satoken.stp.StpUtil;
import com.bycd.auth.entity.Account;
import com.bycd.auth.mapper.AdminUserMapper;
import com.bycd.auth.vo.AccountVO;
import com.bycd.auth.vo.LoginVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 登录令牌封装。
 * 本类借鉴ai
 * Sa-Token 的调用集中在这里，业务层只依赖本类，不直接碰 StpUtil：
 * 注册、密码登录、验证码登录都复用 {@link #issue(Account)}。
 */
@Component
@RequiredArgsConstructor
public class TokenService {

    private final AdminUserMapper adminUserMapper;

    /**
     * 签发 token 并组装登录响应。
     */
    public LoginVO issue(Account account) {
        // 生成 token、写 Redis、建立 token -> accountId 映射
        StpUtil.login(account.getId());

        // 网关需要从 Token Session 读取用户类型/角色，登录时写入
        SaSession session = StpUtil.getTokenSession();
        Integer userType = account.getUserType();
        session.set("userType", userType);
        session.set("roles", resolveRoles(account));

        // 医院管理员/平台管理员：写入所属医院，网关会转成 X-Hospital-Id
        if (userType != null && (userType == 3 || userType == 4)) {
            Long hospitalId = adminUserMapper.findHospitalId(account.getId());
            session.set("hospitalId", hospitalId == null ? 0L : hospitalId);
        }

        SaTokenInfo info = StpUtil.getTokenInfo();

        LoginVO vo = new LoginVO();
        vo.setTokenName(info.getTokenName());
        vo.setTokenValue(info.getTokenValue());
        vo.setExpiresIn(info.getTokenTimeout());
        vo.setAccount(toVO(account));
        return vo;
    }

    /**
     * 退出登录：删除当前请求携带的 token。
     */
    public void logout() {
        StpUtil.logout();
    }

    /**
     * 当前登录账号 ID。
     */
    public Long currentAccountId() {
        return StpUtil.getLoginIdAsLong();
    }

    /**
     * 当前是否已登录。
     */
    public boolean isLogin() {
        return StpUtil.isLogin();
    }

    /**
     * 角色优先取数据库（admin_user_role → role），查不到再回退到按账号类型的默认角色。
     */
    private List<String> resolveRoles(Account account) {
        Integer userType = account.getUserType();
        if (userType != null && (userType == 3 || userType == 4)) {
            List<String> dbRoles = adminUserMapper.findRoleCodes(account.getId());
            if (dbRoles != null && !dbRoles.isEmpty()) {
                return dbRoles;
            }
        }
        return rolesOf(userType);
    }

    private java.util.List<String> rolesOf(Integer userType) {
        if (userType == null) {
            return java.util.List.of();
        }
        return switch (userType) {
            case 2 -> java.util.List.of("DOCTOR");
            case 3 -> java.util.List.of("HOSPITAL_ADMIN");
            case 4 -> java.util.List.of("SUPER_ADMIN");
            default -> java.util.List.of();
        };
    }

    /**
     * 实体转 VO，避免把 passwordHash 返回给前端。
     */
    public AccountVO toVO(Account account) {
        AccountVO vo = new AccountVO();
        vo.setId(account.getId());
        vo.setPhone(account.getPhone());
        vo.setNickname(account.getNickname());
        vo.setAvatarUrl(account.getAvatarUrl());
        vo.setUserType(account.getUserType());
        return vo;
    }

    /**
     * 注销某个账号的全部 token（改密、找回密码时使用）。
     */
    public void logoutAll(Long accountId) {
        StpUtil.logout(accountId);
    }
}
