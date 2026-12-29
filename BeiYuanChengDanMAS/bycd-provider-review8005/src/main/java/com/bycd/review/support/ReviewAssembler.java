package com.bycd.review.support;

import cn.hutool.json.JSONUtil;
import com.bycd.review.entity.Review;
import com.bycd.review.vo.ReviewTagVO;
import com.bycd.review.vo.ReviewVO;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Objects;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12 11:03
 * @Description: 评价实体转 VO，按公开/本人/管理端视角脱敏。
 */
@Component
public class ReviewAssembler {

    public ReviewVO toVO(Review review,
                         List<ReviewTagVO> tags,
                         ReviewViewMode mode,
                         Long viewerPatientId,
                         OperatorContext.Operator operator) {
        if (review == null) {
            return null;
        }
        ReviewViewMode viewMode = mode == null ? ReviewViewMode.PUBLIC : mode;
        ReviewVO vo = new ReviewVO();

        vo.setId(review.getId());
        vo.setHospitalId(review.getHospitalId());
        vo.setHospitalName(review.getHospitalName());
        vo.setDeptId(review.getDeptId());
        vo.setDeptName(review.getDeptName());
        vo.setDoctorId(review.getDoctorId());
        vo.setDoctorName(review.getDoctorName());
        vo.setVisitDate(review.getVisitDate());
        vo.setTimeSlot(review.getTimeSlot());

        vo.setScore(review.getScore());
        vo.setDoctorScore(review.getDoctorScore());
        vo.setServiceScore(review.getServiceScore());
        vo.setContent(review.getContent());
        vo.setImages(parseImages(review.getImages()));
        vo.setLikeCount(review.getLikeCount() == null ? 0 : review.getLikeCount());
        vo.setTags(tags == null ? List.of() : tags);

        boolean anonymous = review.getAnonymous() != null && review.getAnonymous() == 1;
        vo.setAnonymous(anonymous);
        if (viewMode == ReviewViewMode.PUBLIC) {
            vo.setPatientName(anonymous ? "匿名用户" : maskName(review.getPatientName()));
        } else {
            vo.setPatientName(review.getPatientName());
        }

        if (viewMode != ReviewViewMode.PUBLIC) {
            vo.setAppointmentId(review.getAppointmentId());
            vo.setAppointmentNo(review.getAppointmentNo());
            vo.setPatientId(review.getPatientId());
            vo.setAuditRemark(review.getAuditRemark());
            vo.setAuditAt(review.getAuditAt());
        }
        if (viewMode == ReviewViewMode.ADMIN) {
            vo.setVisitPersonId(review.getVisitPersonId());
            vo.setAuditBy(review.getAuditBy());
            vo.setReplyBy(review.getReplyBy());
        }

        vo.setStatus(review.getStatus());
        vo.setStatusName(ReviewStatus.labelOf(review.getStatus()));
        vo.setReplyContent(review.getReplyContent());
        vo.setReplyAt(review.getReplyAt());
        vo.setCreatedAt(review.getCreatedAt());

        vo.setMine(viewerPatientId != null && Objects.equals(viewerPatientId, review.getPatientId()));
        vo.setCanReply(canReply(operator, review));
        return vo;
    }

    private boolean canReply(OperatorContext.Operator operator, Review review) {
        if (operator == null || review.getStatus() == null
                || review.getStatus() != ReviewStatus.PUBLISHED.getCode()) {
            return false;
        }
        if (operator.isSuperAdmin()) {
            return true;
        }
        if (operator.hasRole("HOSPITAL_ADMIN")
                && operator.hospitalId() != null
                && Objects.equals(operator.hospitalId(), review.getHospitalId())) {
            return true;
        }
        return operator.hasRole("DOCTOR")
                && operator.doctorId() != null
                && Objects.equals(operator.doctorId(), review.getDoctorId());
    }

    private List<String> parseImages(String json) {
        if (!StringUtils.hasText(json)) {
            return List.of();
        }
        try {
            List<String> images = JSONUtil.toList(json, String.class);
            return images == null ? List.of() : images;
        } catch (Exception e) {
            return List.of();
        }
    }

    private String maskName(String name) {
        if (!StringUtils.hasText(name)) {
            return "用户";
        }
        if (name.length() == 1) {
            return name + "*";
        }
        return name.charAt(0) + "*".repeat(name.length() - 1);
    }
}
