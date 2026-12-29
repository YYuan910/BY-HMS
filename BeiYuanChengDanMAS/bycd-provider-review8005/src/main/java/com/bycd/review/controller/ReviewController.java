package com.bycd.review.controller;

import com.bycd.result.PageResult;
import com.bycd.result.ResultData;
import com.bycd.review.dto.MyReviewQueryParam;
import com.bycd.review.dto.ReviewAdminQueryParam;
import com.bycd.review.dto.ReviewAuditParam;
import com.bycd.review.dto.ReviewCreateParam;
import com.bycd.review.dto.ReviewQueryParam;
import com.bycd.review.dto.ReviewReplyParam;
import com.bycd.review.dto.ReviewTagSaveParam;
import com.bycd.review.service.ReviewService;
import com.bycd.review.support.OperatorContext;
import com.bycd.review.vo.ReviewContextVO;
import com.bycd.review.vo.ReviewSubmitVO;
import com.bycd.review.vo.ReviewSummaryVO;
import com.bycd.review.vo.ReviewTagVO;
import com.bycd.review.vo.ReviewVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12
 * @Description: 评价接口：评价提交、评价列表、审核回复、标签管理、评分统计。
 */
@Tag(name = "评价", description = "就诊评价、审核、回复、评分统计")
@Validated
@RestController
@RequestMapping("/review")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;
    private final OperatorContext operatorContext;

    @Operation(summary = "评价上下文", description = "评价页进入时调用：是否可评、截止时间、预约快照、标签、已有评价")
    @GetMapping("/context")
    public ResultData<ReviewContextVO> context(
            @RequestParam("appointmentId") @NotNull @Positive Long appointmentId) {
        return ResultData.ok(reviewService.context(appointmentId));
    }

    @Operation(summary = "提交评价", description = "一单一评；默认进入待审核")
    @PostMapping
    public ResultData<ReviewSubmitVO> submit(@Valid @RequestBody ReviewCreateParam param) {
        return ResultData.ok(reviewService.submit(param));
    }

    @Operation(summary = "我的评价")
    @GetMapping("/my")
    public ResultData<PageResult<ReviewVO>> my(
            @Valid @ModelAttribute MyReviewQueryParam param) {
        return ResultData.ok(reviewService.myReviews(param));
    }

    @Operation(summary = "按预约查询我的评价")
    @GetMapping("/appointment/{appointmentId:[0-9]+}")
    public ResultData<ReviewVO> byAppointment(
            @PathVariable("appointmentId") Long appointmentId) {
        return ResultData.ok(reviewService.getByAppointment(appointmentId));
    }

    @Operation(summary = "评价详情")
    @GetMapping("/{reviewId:[0-9]+}")
    public ResultData<ReviewVO> detail(@PathVariable("reviewId") Long reviewId) {
        return ResultData.ok(reviewService.getById(reviewId));
    }

    @Operation(summary = "医生已发布评价")
    @GetMapping("/doctor/{doctorId:[0-9]+}")
    public ResultData<PageResult<ReviewVO>> doctorReviews(
            @PathVariable("doctorId") Long doctorId,
            @Valid @ModelAttribute ReviewQueryParam param) {
        return ResultData.ok(reviewService.doctorReviews(doctorId, param));
    }

    @Operation(summary = "医院已发布评价")
    @GetMapping("/hospital/{hospitalId:[0-9]+}")
    public ResultData<PageResult<ReviewVO>> hospitalReviews(
            @PathVariable("hospitalId") Long hospitalId,
            @Valid @ModelAttribute ReviewQueryParam param) {
        return ResultData.ok(reviewService.hospitalReviews(hospitalId, param));
    }

    @Operation(summary = "评分汇总", description = "doctorId 和 hospitalId 二选一")
    @GetMapping("/summary")
    public ResultData<ReviewSummaryVO> summary(
            @RequestParam(value = "doctorId", required = false) Long doctorId,
            @RequestParam(value = "hospitalId", required = false) Long hospitalId) {
        return ResultData.ok(reviewService.summary(doctorId, hospitalId));
    }

    @Operation(summary = "启用中的评价标签")
    @GetMapping("/tags")
    public ResultData<List<ReviewTagVO>> tags() {
        return ResultData.ok(reviewService.enabledTags());
    }

    @Operation(summary = "管理端评价列表")
    @PostMapping("/admin/search")
    public ResultData<PageResult<ReviewVO>> adminSearch(
            @Valid @RequestBody(required = false) ReviewAdminQueryParam param) {
        return ResultData.ok(reviewService.adminSearch(param));
    }

    @Operation(summary = "审核评价", description = "status=1发布 2隐藏 3违规")
    @PutMapping("/admin/{reviewId:[0-9]+}/audit")
    public ResultData<ReviewVO> audit(
            @PathVariable("reviewId") Long reviewId,
            @Valid @RequestBody ReviewAuditParam param) {
        return ResultData.ok(reviewService.audit(reviewId, param));
    }

    @Operation(summary = "回复评价", description = "平台管理员/本院管理员/本人医生")
    @PutMapping("/admin/{reviewId:[0-9]+}/reply")
    public ResultData<ReviewVO> reply(
            @PathVariable("reviewId") Long reviewId,
            @Valid @RequestBody ReviewReplyParam param) {
        return ResultData.ok(reviewService.reply(reviewId, param));
    }

    @Operation(summary = "管理端标签列表")
    @GetMapping("/admin/tags")
    public ResultData<List<ReviewTagVO>> adminTags() {
        operatorContext.requireStaff();
        return ResultData.ok(reviewService.allTags());
    }

    @Operation(summary = "新增标签")
    @PostMapping("/admin/tags")
    public ResultData<ReviewTagVO> createTag(@Valid @RequestBody ReviewTagSaveParam param) {
        operatorContext.requirePlatformAdmin();
        return ResultData.ok(reviewService.createTag(param));
    }

    @Operation(summary = "修改标签")
    @PutMapping("/admin/tags/{tagId:[0-9]+}")
    public ResultData<ReviewTagVO> updateTag(
            @PathVariable("tagId") Long tagId,
            @Valid @RequestBody ReviewTagSaveParam param) {
        operatorContext.requirePlatformAdmin();
        return ResultData.ok(reviewService.updateTag(tagId, param));
    }

    @Operation(summary = "启用/停用标签")
    @PutMapping("/admin/tags/{tagId:[0-9]+}/status")
    public ResultData<ReviewTagVO> updateTagStatus(
            @PathVariable("tagId") Long tagId,
            @RequestParam("status") Integer status) {
        operatorContext.requirePlatformAdmin();
        return ResultData.ok(reviewService.updateTagStatus(tagId, status));
    }
}
