package com.bycd.auth.controller;

import com.bycd.auth.dto.AdminAccountCreateDto;
import com.bycd.auth.service.AdminAccountService;
import com.bycd.result.ResultData;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author Yuan
 * @desc 管理端账号接口（医院端/平台端调用）
 * @date 2026/11/17 15:33
 */
@Tag(name = "管理端账号", description = "创建医生账号、启用禁用")
@RestController
@RequestMapping("/auth/admin/accounts")
@RequiredArgsConstructor
public class AdminAccountController {

    private final AdminAccountService adminAccountService;

    @Operation(summary = "创建医生登录账号")
    @PostMapping
    public ResultData<Long> createDoctorAccount(@RequestBody @Valid AdminAccountCreateDto dto) {
        return ResultData.ok(adminAccountService.createDoctorAccount(dto));
    }

    @Operation(summary = "查询账号手机号")
    @GetMapping("/{accountId}/phone")
    public ResultData<String> getPhone(@PathVariable Long accountId) {
        return ResultData.ok(adminAccountService.getPhone(accountId));
    }

    @Operation(summary = "修改账号手机号")
    @PutMapping("/{accountId}/phone")
    public ResultData<Void> updatePhone(@PathVariable Long accountId,
                                        @RequestParam String phone) {
        adminAccountService.updatePhone(accountId, phone);
        return ResultData.ok();
    }

    @Operation(summary = "启用/禁用账号", description = "status=1 启用，0 禁用")
    @PutMapping("/{accountId}/status")
    public ResultData<Void> updateStatus(@PathVariable Long accountId,
                                         @RequestParam Integer status) {
        adminAccountService.updateStatus(accountId, status);
        return ResultData.ok();
    }
}
