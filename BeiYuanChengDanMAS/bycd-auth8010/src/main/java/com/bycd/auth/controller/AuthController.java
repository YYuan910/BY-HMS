package com.bycd.auth.controller;

import com.bycd.auth.dto.AvatarParam;
import com.bycd.auth.dto.LoginDto;
import com.bycd.auth.dto.NicknameParam;
import com.bycd.auth.dto.RegisterDto;
import com.bycd.auth.dto.ResetPasswordDto;
import com.bycd.auth.dto.SendSmsDTO;
import com.bycd.auth.service.AuthService;
import com.bycd.auth.vo.AccountVO;
import com.bycd.auth.vo.LoginVO;
import com.bycd.result.ResultData;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author Yuan
 * @desc
 * @date 2026/11/10 1:19
 */
@RestController
@RequestMapping("/auth")
@Tag(name = "认证", description = "登录注册")
public class AuthController {
    @Resource
    private AuthService authService;
    /**
     * 手机号 + 密码登录。
     */
    @Operation(summary = "密码登录")
    @PostMapping("/login")
    public ResultData<LoginVO> login(@RequestBody @Valid LoginDto dto) {
        return ResultData.ok(authService.login(dto));
    }
    /**
     * 手机号 + 密码注册。
     */
    @Operation(summary = "注册")
    @PostMapping("/register")
    public ResultData<LoginVO> register(@RequestBody @Valid RegisterDto dto) {
        return ResultData.ok(authService.register(dto));
    }
    /**
     * 发送短信验证码。
     */
    @Operation(summary = "发送验证码")
    @PostMapping("/sms/send")
    public ResultData<Void> sendSms(@RequestBody @Valid SendSmsDTO dto) {
        authService.sendSms(dto);
        return ResultData.ok();
    }
    /**
     * 重置密码。
     */
    @Operation(summary = "重置密码")
    @PostMapping("/password/reset")
    public ResultData<Void> resetPassword(@RequestBody @Valid ResetPasswordDto dto) {
        authService.resetPassword(dto);
        return ResultData.ok();
    }
    /**
     * 退出登录。
     */
    @Operation(summary = "退出登录")
    @PostMapping("/logout")
    public ResultData<Void> logout() {
        authService.logout();
        return ResultData.ok();
    }

    /**
     * 修改头像。先调文件服务的 /file/upload 拿到 url，再调这个接口保存。
     */
    @Operation(summary = "修改头像")
    @PutMapping("/avatar")
    public ResultData<AccountVO> updateAvatar(@RequestBody @Valid AvatarParam param) {
        return ResultData.ok(authService.updateAvatar(param));
    }

    /**
     * 修改昵称。个人中心展示的是昵称，不是实名信息里的真实姓名。
     */
    @Operation(summary = "修改昵称")
    @PutMapping("/profile")
    public ResultData<AccountVO> updateProfile(@RequestBody @Valid NicknameParam param) {
        return ResultData.ok(authService.updateNickname(param));
    }

    /**
     * 当前登录账号资料。个人中心/设置页进入时刷新，避免用登录时缓存的旧昵称和头像。
     */
    @Operation(summary = "当前账号资料")
    @GetMapping("/account")
    public ResultData<AccountVO> account() {
        return ResultData.ok(authService.getMine());
    }
}
