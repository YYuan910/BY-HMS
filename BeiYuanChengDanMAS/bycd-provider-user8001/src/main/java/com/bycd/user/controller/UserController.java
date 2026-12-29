package com.bycd.user.controller;
import com.bycd.result.ResultData;
import com.bycd.user.dto.RealNameDto;
import com.bycd.user.dto.VisitPersonDto;
import com.bycd.user.service.ProfileService;
import com.bycd.user.service.RealNameService;
import com.bycd.user.service.VisitPersonService;
import com.bycd.user.vo.PatientVO;
import com.bycd.user.vo.ProfileVO;
import com.bycd.user.vo.VisitPersonVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * @author Yuan
 * @desc 用户控制层
 * @date 2026/11/11 16:57
 */

@Tag(name = "用户", description = "实名认证与就诊人管理")
@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

    private final RealNameService realNameService;
    private final VisitPersonService visitPersonService;
    private final ProfileService profileService;

    @Operation(summary = "实名认证")
    @PostMapping("/patient/verify")
    public ResultData<PatientVO> verify(@RequestBody @Valid RealNameDto dto) {
        return ResultData.ok(realNameService.verify(dto));
    }

    @Operation(summary = "查询本人实名信息")
    @GetMapping("/patient")
    public ResultData<PatientVO> patient() {
        return ResultData.ok(realNameService.getMine());
    }

    @Operation(summary = "个人中心信息",
            description = "聚合实名信息 + 就诊人；未实名时返回 verifyStatus=0，不报错。"
                    + "预约/报告/评价数量由前端并行调各服务的 stat 接口")
    @GetMapping("/profile")
    public ResultData<ProfileVO> profile() {
        return ResultData.ok(profileService.getMine());
    }

    @Operation(summary = "就诊人列表")
    @GetMapping("/persons")
    public ResultData<List<VisitPersonVO>> persons() {
        return ResultData.ok(visitPersonService.list());
    }

    @Operation(summary = "新增就诊人")
    @PostMapping("/persons")
    public ResultData<VisitPersonVO> addPerson(@RequestBody @Valid VisitPersonDto dto) {
        return ResultData.ok(visitPersonService.add(dto));
    }

    @Operation(summary = "修改就诊人")
    @PutMapping("/persons/{id}")
    public ResultData<Void> updatePerson(@PathVariable Long id,
                                         @RequestBody @Valid VisitPersonDto dto) {
        visitPersonService.update(id, dto);
        return ResultData.ok();
    }

    @Operation(summary = "删除就诊人")
    @DeleteMapping("/persons/{id}")
    public ResultData<Void> deletePerson(@PathVariable Long id) {
        visitPersonService.delete(id);
        return ResultData.ok();
    }

    @Operation(summary = "设为默认就诊人")
    @PutMapping("/persons/{id}/default")
    public ResultData<Void> setDefault(@PathVariable Long id) {
        visitPersonService.setDefault(id);
        return ResultData.ok();
    }
}
