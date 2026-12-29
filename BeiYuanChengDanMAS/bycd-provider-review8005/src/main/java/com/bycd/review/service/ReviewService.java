package com.bycd.review.service;

import com.bycd.result.PageResult;
import com.bycd.review.dto.MyReviewQueryParam;
import com.bycd.review.dto.ReviewAdminQueryParam;
import com.bycd.review.dto.ReviewAuditParam;
import com.bycd.review.dto.ReviewCreateParam;
import com.bycd.review.dto.ReviewQueryParam;
import com.bycd.review.dto.ReviewReplyParam;
import com.bycd.review.dto.ReviewTagSaveParam;
import com.bycd.review.vo.ReviewContextVO;
import com.bycd.review.vo.ReviewSubmitVO;
import com.bycd.review.vo.ReviewSummaryVO;
import com.bycd.review.vo.ReviewTagVO;
import com.bycd.review.vo.ReviewVO;

import java.util.List;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12
 * @Description: 评价服务接口：居民评价、公开查询、管理端审核回复、标签管理。
 */
public interface ReviewService {

    /* ==================== 居民端 ==================== */

    ReviewContextVO context(Long appointmentId);

    ReviewSubmitVO submit(ReviewCreateParam param);

    PageResult<ReviewVO> myReviews(MyReviewQueryParam param);

    ReviewVO getById(Long reviewId);

    ReviewVO getByAppointment(Long appointmentId);

    /* ==================== 公开查询 ==================== */

    PageResult<ReviewVO> doctorReviews(Long doctorId, ReviewQueryParam param);

    PageResult<ReviewVO> hospitalReviews(Long hospitalId, ReviewQueryParam param);

    ReviewSummaryVO summary(Long doctorId, Long hospitalId);

    List<ReviewTagVO> enabledTags();

    /* ==================== 管理端 ==================== */

    List<ReviewTagVO> allTags();

    PageResult<ReviewVO> adminSearch(ReviewAdminQueryParam param);

    ReviewVO audit(Long reviewId, ReviewAuditParam param);

    ReviewVO reply(Long reviewId, ReviewReplyParam param);

    ReviewTagVO createTag(ReviewTagSaveParam param);

    ReviewTagVO updateTag(Long tagId, ReviewTagSaveParam param);

    ReviewTagVO updateTagStatus(Long tagId, Integer status);
}
