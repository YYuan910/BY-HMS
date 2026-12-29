package com.bycd.platform.controller;

import com.bycd.platform.service.BlacklistAdminService;
import com.bycd.platform.vo.BlacklistAddParam;
import com.bycd.platform.vo.BlacklistRowVO;
import com.bycd.platform.vo.BlacklistStatsVO;
import com.bycd.platform.vo.ViolationRowVO;
import com.bycd.result.PageResult;
import com.bycd.result.ResultData;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/platform/blacklist")
@RequiredArgsConstructor
public class BlacklistAdminController {

    private final BlacklistAdminService blacklistAdminService;

    @GetMapping("/page")
    public ResultData<PageResult<BlacklistRowVO>> page(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        return ResultData.ok(blacklistAdminService.page(keyword, status, pageNum, pageSize));
    }

    @GetMapping("/stats")
    public ResultData<BlacklistStatsVO> stats() {
        return ResultData.ok(blacklistAdminService.stats());
    }

    @PostMapping("/add")
    public ResultData<Long> add(@RequestBody BlacklistAddParam param,
                                @RequestHeader(value = "X-User-Id", required = false) Long operatorId) {
        return ResultData.ok(blacklistAdminService.add(param, operatorId));
    }

    @PostMapping("/{id}/release")
    public ResultData<Void> release(@PathVariable Long id,
                                    @RequestParam(required = false) String reason,
                                    @RequestHeader(value = "X-User-Id", required = false) Long operatorId) {
        blacklistAdminService.release(id, reason, operatorId);
        return ResultData.ok();
    }

    @GetMapping("/violations/page")
    public ResultData<PageResult<ViolationRowVO>> violationPage(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        return ResultData.ok(blacklistAdminService.violationPage(keyword, status, pageNum, pageSize));
    }
}
