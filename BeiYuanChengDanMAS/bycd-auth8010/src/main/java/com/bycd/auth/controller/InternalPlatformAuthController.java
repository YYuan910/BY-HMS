package com.bycd.auth.controller;

import com.bycd.auth.entity.Account;
import com.bycd.auth.mapper.AccountMapper;
import com.bycd.dto.AccountBriefDTO;
import com.bycd.result.ResultData;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/internal/platform")
@RequiredArgsConstructor
public class InternalPlatformAuthController {

    private static final int MAX_BATCH_SIZE = 200;

    private final AccountMapper accountMapper;

    @GetMapping("/accounts/batch")
    public ResultData<List<AccountBriefDTO>> listAccounts(@RequestParam("ids") List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return ResultData.ok(Collections.emptyList());
        }
        List<Long> validIds = ids.stream()
                .filter(Objects::nonNull)
                .distinct()
                .limit(MAX_BATCH_SIZE)
                .toList();
        if (validIds.isEmpty()) {
            return ResultData.ok(Collections.emptyList());
        }
        return ResultData.ok(accountMapper.selectBatchIds(validIds).stream()
                .map(this::toDTO)
                .toList());
    }

    @GetMapping("/account/by-phone")
    public ResultData<AccountBriefDTO> getAccountByPhone(@RequestParam String phone) {
        Account account = accountMapper.findByPhone(phone);
        return ResultData.ok(account == null ? null : toDTO(account));
    }

    private AccountBriefDTO toDTO(Account account) {
        AccountBriefDTO dto = new AccountBriefDTO();
        dto.setId(account.getId());
        dto.setPhone(account.getPhone());
        dto.setNickname(account.getNickname());
        dto.setUserType(account.getUserType());
        dto.setStatus(account.getStatus());
        return dto;
    }
}
