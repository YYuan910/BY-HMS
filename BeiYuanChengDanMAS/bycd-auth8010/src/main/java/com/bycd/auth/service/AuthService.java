package com.bycd.auth.service;

import com.bycd.auth.dto.AvatarParam;
import com.bycd.auth.dto.LoginDto;
import com.bycd.auth.dto.NicknameParam;
import com.bycd.auth.dto.RegisterDto;
import com.bycd.auth.dto.ResetPasswordDto;
import com.bycd.auth.dto.SendSmsDTO;
import com.bycd.auth.vo.AccountVO;
import com.bycd.auth.vo.LoginVO;

/**
 * @author Yuan
 * @desc
 * @date 2026/11/9 11:25
 */
public interface AuthService {
    /**
     * 登录
     * @param loginDto 登录参数
     * @return 登录结果
     */
    LoginVO login(LoginDto loginDto);
    /**
     * 注册
      * @param registerDto 注册参数
     * @return 注册结果
     */
    LoginVO register(RegisterDto registerDto);

    /**
     * 发送短信
     * @param sendSmsDTO 发送短信参数
     */
    void sendSms(SendSmsDTO sendSmsDTO);

    /**
     * 重置密码
     * @param resetPasswordDto 重置密码参数
     */
    void resetPassword(ResetPasswordDto resetPasswordDto);

    /**
     * 登出,注销当前token
     */
    void logout();

    /**
     * 修改当前登录账号的头像
     * @param avatarParam 头像地址，由文件服务上传后返回
     * @return 更新后的账号信息
     */
    AccountVO updateAvatar(AvatarParam avatarParam);

    /**
     * 修改当前登录账号的昵称
     * @param nicknameParam 新昵称
     * @return 更新后的账号信息
     */
    AccountVO updateNickname(NicknameParam nicknameParam);

    /**
     * 查询当前登录账号的资料，供个人中心/设置页刷新昵称和头像
     * @return 账号信息
     */
    AccountVO getMine();
}
