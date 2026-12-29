package com.bycd.auth.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.bycd.auth.dto.AvatarParam;
import com.bycd.auth.dto.LoginDto;
import com.bycd.auth.dto.NicknameParam;
import com.bycd.auth.dto.RegisterDto;
import com.bycd.auth.dto.ResetPasswordDto;
import com.bycd.auth.dto.SendSmsDTO;
import com.bycd.auth.entity.Account;
import com.bycd.auth.mapper.AccountMapper;
import com.bycd.auth.mapper.LoginLogMapper;
import com.bycd.auth.service.AuthService;
import com.bycd.auth.support.SmsSender;
import com.bycd.auth.support.TokenService;
import com.bycd.auth.vo.AccountVO;
import com.bycd.auth.vo.LoginVO;
import com.bycd.exception.BusinessException;
import com.bycd.result.ReturnCodeEnum;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * @author Yuan
 * @desc
 * @date 2026/11/9 11:30
 */
@Service
@Slf4j
@RequiredArgsConstructor//自动生成构造函数，包含所有final属性
public class AuthServiceImpl implements AuthService {

    private static final int MAX_FAIL = 5;
    private static final int LOCK_MINUTES = 15;
    private static final String NICK_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    /** 防时序枚举用的假哈希，启动时可以换成 passwordEncoder.encode("dummy") */
    private static final String DUMMY_HASH =
            "$2a$10$7EqJtq98hPqEX7fNZaFWoO7u0m9cVh8yYQ0M0nR0v1h1o8Q9x9Q9K";
    private final LoginLogMapper loginLogMapper;
    private final PasswordEncoder passwordEncoder;
    private final AccountMapper accountMapper;
    private final TokenService tokenService;
    private final SmsSender smsSender;

    @Override
    public LoginVO login(LoginDto loginDto) {
        Account account = accountMapper.findByPhone(loginDto.getPhone());
        // 账号不存在
        if(account==null){
            passwordEncoder.matches(loginDto.getPassword(), DUMMY_HASH); // 假校验
            throw new BusinessException(ReturnCodeEnum.USERNAME_OR_PASSWORD_ERROR);
        }
        // 账号被禁用
        if (account.getStatus() == null || account.getStatus() == 0) {
            throw new BusinessException(ReturnCodeEnum.USER_DISABLED);
        }
        // 账号被锁定
        if(account.getLockUntil()!=null && account.getLockUntil().isAfter(LocalDateTime.now())){
            throw new BusinessException(ReturnCodeEnum.ACCOUNT_LOCKED);
        }
        // 密码错误+次数大于五账号锁定15分钟
        if(!passwordEncoder.matches(loginDto.getPassword(), account.getPasswordHash())){
            int fails = (account.getLoginFailCnt() == null ? 0 : account.getLoginFailCnt()) + 1;
            Account update = new Account();
            update.setId(account.getId());
            update.setLoginFailCnt(fails);//组装更新失败次数
            // 达到阈值锁定账号
            if (fails >= MAX_FAIL) {
                update.setLockUntil(LocalDateTime.now().plusMinutes(LOCK_MINUTES));
            }
            accountMapper.updateById(update);
            throw new BusinessException(ReturnCodeEnum.USERNAME_OR_PASSWORD_ERROR);
        }
        // 登录成功，重置失败次数和更新登录时间-----yuan注：后续补ip
        Account update = new Account();
        update.setId(account.getId());
        update.setLoginFailCnt(0);
        update.setLastLoginAt(LocalDateTime.now());
        accountMapper.updateById(update);

        // 签发 token 并返回
        return tokenService.issue(account);
    }
    /**
     * 随机生成昵称
     */
    private String randomNickname() {
        StringBuilder sb = new StringBuilder("用户");
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < 6; i++) {
            sb.append(NICK_CHARS.charAt(random.nextInt(NICK_CHARS.length())));
        }
        return sb.toString();
    }

    /**
     * 注册
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public LoginVO register(RegisterDto dto) {
        // 1. 校验验证码（阿里云校验，PASS 才继续）
        if (!smsSender.verify(dto.getPhone(), "REGISTER", dto.getCode())) {
            throw new BusinessException(ReturnCodeEnum.SMS_CODE_ERROR);
        }

        // 2. 手机号查重
        Long count = accountMapper.selectCount(
                Wrappers.<Account>lambdaQuery().eq(Account::getPhone, dto.getPhone()));
        if (count != null && count > 0) {
            throw new BusinessException(ReturnCodeEnum.PHONE_ALREADY_REGISTERED);
        }

        // 3. 建账号
        Account account = new Account();
        account.setPhone(dto.getPhone());
        account.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
        account.setUserType(1);
        account.setNickname(randomNickname());
        account.setStatus(1);
        account.setLoginFailCnt(0);

        try {
            accountMapper.insert(account);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ReturnCodeEnum.PHONE_ALREADY_REGISTERED);
        }

        // 4. 注册即登录
        return tokenService.issue(account);
    }

    /**
     * 发送短信
     */
    @Override
    public void sendSms(SendSmsDTO sendSmsDTO) {
        String scene = sendSmsDTO.getScene().toUpperCase(Locale.ROOT);
        if (!Set.of("REGISTER", "LOGIN", "RESET").contains(scene)) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "不支持的业务场景");
        }

        Long count = accountMapper.selectCount(
                Wrappers.<Account>lambdaQuery().eq(Account::getPhone, sendSmsDTO.getPhone()));

        if ("REGISTER".equals(scene) && count != null && count > 0) {
            throw new BusinessException(ReturnCodeEnum.PHONE_ALREADY_REGISTERED);
        }
        if (!"REGISTER".equals(scene) && (count == null || count == 0)) {
            throw new BusinessException(ReturnCodeEnum.USER_NOT_FOUND, "该手机号未注册");
        }

        smsSender.send(sendSmsDTO.getPhone(), scene);

    }

    /**
     * 重置密码
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(ResetPasswordDto dto) {
        // 1. 验证码必须是 RESET 场景
        if (!smsSender.verify(dto.getPhone(), "RESET", dto.getCode())) {
            throw new BusinessException(ReturnCodeEnum.SMS_CODE_ERROR);
        }

        // 2. 账号存在且未禁用
        Account account = accountMapper.findByPhone(dto.getPhone());
        if (account == null) {
            throw new BusinessException(ReturnCodeEnum.USER_NOT_FOUND, "该手机号未注册");
        }
        if (account.getStatus() != null && account.getStatus() == 0) {
            throw new BusinessException(ReturnCodeEnum.USER_DISABLED);
        }

        // 3. 更新密码 + 清失败次数
        Account update = new Account();
        update.setId(account.getId());
        update.setPasswordHash(passwordEncoder.encode(dto.getNewPassword()));
        update.setPwdUpdateAt(LocalDateTime.now());
        update.setLoginFailCnt(0);
        accountMapper.updateById(update);

        // 4. 清锁定（updateById 忽略 null）
        accountMapper.update(null, Wrappers.<Account>lambdaUpdate()
                .eq(Account::getId, account.getId())
                .set(Account::getLockUntil, null));

        // 5. 该账号所有 token 作废
        tokenService.logoutAll(account.getId());
    }

    /**
     * 登出
     */
    @Override
    public void logout() {
        tokenService.logout();
    }

    /**
     * 修改当前登录账号的头像。
     * avatarUrl 来自文件服务的上传结果，这里只做保存。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public AccountVO updateAvatar(AvatarParam avatarParam) {
        Long accountId = tokenService.currentAccountId();

        Account account = accountMapper.selectById(accountId);
        if (account == null) {
            throw new BusinessException(ReturnCodeEnum.USER_NOT_FOUND);
        }

        Account update = new Account();
        update.setId(accountId);
        update.setAvatarUrl(avatarParam.getAvatarUrl());
        accountMapper.updateById(update);

        // 回填新头像后返回，前端可直接刷新页面展示
        account.setAvatarUrl(avatarParam.getAvatarUrl());
        return tokenService.toVO(account);
    }

    /**
     * 修改当前登录账号的昵称。
     * 只改 account.nickname，不碰实名信息（实名是 patient 表里的真实姓名）。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public AccountVO updateNickname(NicknameParam nicknameParam) {
        Long accountId = tokenService.currentAccountId();

        Account account = accountMapper.selectById(accountId);
        if (account == null) {
            throw new BusinessException(ReturnCodeEnum.USER_NOT_FOUND);
        }

        String nickname = nicknameParam.getNickname() == null
                ? "" : nicknameParam.getNickname().trim();
        if (nickname.isEmpty()) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "昵称不能为空");
        }

        Account update = new Account();
        update.setId(accountId);
        update.setNickname(nickname);
        accountMapper.updateById(update);

        account.setNickname(nickname);
        return tokenService.toVO(account);
    }

    /**
     * 查询当前登录账号资料。
     * 个人中心头部展示的是昵称和头像，必须从库里取，不能用登录时缓存的旧值。
     */
    @Override
    public AccountVO getMine() {
        Account account = accountMapper.selectById(tokenService.currentAccountId());
        if (account == null) {
            throw new BusinessException(ReturnCodeEnum.USER_NOT_FOUND);
        }
        return tokenService.toVO(account);
    }
}
