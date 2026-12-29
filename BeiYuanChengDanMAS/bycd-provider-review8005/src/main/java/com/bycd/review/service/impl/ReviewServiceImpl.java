package com.bycd.review.service.impl;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bycd.exception.BusinessException;
import com.bycd.result.PageResult;
import com.bycd.result.ReturnCodeEnum;
import com.bycd.review.client.ReviewAppointmentClient;
import com.bycd.review.client.ReviewDoctorClient;
import com.bycd.review.client.dto.ReviewAppointmentDTO;
import com.bycd.review.client.dto.ReviewPatientDTO;
import com.bycd.dto.DoctorDTO;
import com.bycd.review.config.ReviewProperties;
import com.bycd.util.ResultDataUtils;
import com.bycd.review.dto.MyReviewQueryParam;
import com.bycd.review.dto.ReviewAdminQueryParam;
import com.bycd.review.dto.ReviewAuditParam;
import com.bycd.review.dto.ReviewCreateParam;
import com.bycd.review.dto.ReviewQueryParam;
import com.bycd.review.dto.ReviewReplyParam;
import com.bycd.review.dto.ReviewTagSaveParam;
import com.bycd.review.entity.Review;
import com.bycd.review.entity.ReviewTag;
import com.bycd.review.entity.ReviewTagRel;
import com.bycd.review.mapper.ReviewMapper;
import com.bycd.review.mapper.ReviewTagMapper;
import com.bycd.review.mapper.ReviewTagRelMapper;
import com.bycd.review.mapper.row.ReviewSummaryRow;
import com.bycd.review.mapper.row.ReviewTagStatRow;
import com.bycd.review.service.ReviewService;
import com.bycd.review.support.AppointmentStatus;
import com.bycd.review.support.CurrentPatientProvider;
import com.bycd.review.support.OperatorContext;
import com.bycd.review.support.ReviewAssembler;
import com.bycd.review.support.ReviewContentChecker;
import com.bycd.review.support.ReviewEligibility;
import com.bycd.review.support.ReviewStatus;
import com.bycd.review.support.ReviewTagType;
import com.bycd.review.support.ReviewViewMode;
import com.bycd.review.vo.ReviewAppointmentVO;
import com.bycd.review.vo.ReviewContextVO;
import com.bycd.review.vo.ReviewSubmitVO;
import com.bycd.review.vo.ReviewSummaryVO;
import com.bycd.review.vo.ReviewTagStatVO;
import com.bycd.review.vo.ReviewTagVO;
import com.bycd.review.vo.ReviewVO;
import com.bycd.util.ResultDataUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12
 * @Description: 评价服务实现：评价提交、评价查询、审核回复、标签管理、评分统计。
 */
@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 50;
    private static final int TOP_TAG_LIMIT = 5;

    private final ReviewMapper reviewMapper;
    private final ReviewTagMapper reviewTagMapper;
    private final ReviewTagRelMapper reviewTagRelMapper;
    private final ReviewAppointmentClient reviewAppointmentClient;
    private final CurrentPatientProvider currentPatientProvider;
    private final OperatorContext operatorContext;
    private final ReviewAssembler assembler;
    private final ReviewContentChecker contentChecker;
    private final ReviewProperties properties;
    private final ReviewDoctorClient reviewDoctorClient;

    /* ==================== 居民端 ==================== */

    @Override
    public ReviewContextVO context(Long appointmentId) {
        ReviewPatientDTO patient = currentPatientProvider.require();
        ReviewAppointmentDTO appointment = loadAppointment(appointmentId);
        checkOwner(appointment, patient);

        Review existing = findByAppointment(appointmentId);
        LocalDateTime deadline = resolveDeadline(appointment);
        ReviewEligibility eligibility = evaluate(appointment, existing, deadline);

        ReviewContextVO vo = new ReviewContextVO();
        vo.setEligible(eligibility == ReviewEligibility.OK);
        vo.setReasonCode(eligibility.name());
        vo.setReasonMessage(eligibility.getMessage());
        vo.setAllowDays(properties.getAllowDays());
        vo.setDeadline(deadline);
        vo.setAppointment(toAppointmentVO(appointment));
        vo.setTags(listEnabledTags());
        if (existing != null) {
            vo.setExistingReview(assembler.toVO(
                    existing,
                    tagsOf(existing.getId()),
                    ReviewViewMode.OWNER,
                    patient.getId(),
                    null
            ));
        }
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReviewSubmitVO submit(ReviewCreateParam param) {
        if (param == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "评价参数不能为空");
        }
        validateScore(param.getScore(), "综合评分");
        if (param.getDoctorScore() != null) {
            validateScore(param.getDoctorScore(), "医生评分");
        }
        if (param.getServiceScore() != null) {
            validateScore(param.getServiceScore(), "服务评分");
        }

        ReviewPatientDTO patient = currentPatientProvider.require();
        ReviewAppointmentDTO appointment = loadAppointment(param.getAppointmentId());
        checkOwner(appointment, patient);

        if (appointment.getStatus() == null
                || appointment.getStatus() != AppointmentStatus.VISITED.getCode()) {
            throw new BusinessException(ReturnCodeEnum.APPOINTMENT_STATUS_ERROR, "只有已就诊的预约才能评价");
        }
        LocalDateTime deadline = resolveDeadline(appointment);
        if (deadline == null) {
            throw new BusinessException(ReturnCodeEnum.APPOINTMENT_STATUS_ERROR, "预约信息不完整，暂不能评价");
        }
        if (LocalDateTime.now().isAfter(deadline)) {
            throw new BusinessException(ReturnCodeEnum.REVIEW_EXPIRED);
        }
        if (findByAppointment(param.getAppointmentId()) != null) {
            throw new BusinessException(ReturnCodeEnum.REVIEW_DUPLICATED);
        }

        String content = contentChecker.clean(param.getContent());
        if (param.getScore() <= 2 && !StringUtils.hasText(content)) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "低分评价请填写具体原因");
        }

        List<String> images = normalizeImages(param.getImages());
        List<Long> tagIds = normalizeTagIds(param.getTagIds());
        List<ReviewTag> tags = loadValidTags(tagIds);

        Review review = new Review();
        review.setAppointmentId(appointment.getId() != null ? appointment.getId() : param.getAppointmentId());
        review.setAppointmentNo(appointment.getAppointmentNo());
        review.setHospitalId(appointment.getHospitalId());
        review.setHospitalName(appointment.getHospitalName());
        review.setDeptId(appointment.getDeptId());
        review.setDeptName(appointment.getDeptName());
        review.setDoctorId(appointment.getDoctorId());
        review.setDoctorName(appointment.getDoctorName());
        review.setPatientId(patient.getId());
        review.setPatientName(patient.getRealName());
        review.setVisitPersonId(appointment.getVisitPersonId());
        review.setVisitDate(appointment.getVisitDate());
        review.setTimeSlot(appointment.getTimeSlot());
        review.setScore(param.getScore());
        review.setDoctorScore(param.getDoctorScore());
        review.setServiceScore(param.getServiceScore());
        review.setContent(content);
        review.setImages(images.isEmpty() ? null : JSONUtil.toJsonStr(images));
        review.setAnonymous(Boolean.TRUE.equals(param.getAnonymous()) ? 1 : 0);
        review.setStatus(properties.isAutoPublish()
                ? ReviewStatus.PUBLISHED.getCode()
                : ReviewStatus.PENDING.getCode());
        review.setAuditBy(0L);
        review.setLikeCount(0);
        if (properties.isAutoPublish()) {
            review.setAuditAt(LocalDateTime.now());
            review.setAuditRemark("系统自动发布");
        }

        try {
            reviewMapper.insert(review);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ReturnCodeEnum.REVIEW_DUPLICATED);
        }

        for (Long tagId : tagIds) {
            ReviewTagRel relation = new ReviewTagRel();
            relation.setReviewId(review.getId());
            relation.setTagId(tagId);
            reviewTagRelMapper.insert(relation);
        }

        Review saved = reviewMapper.selectById(review.getId());
        if (saved == null) {
            throw new BusinessException(ReturnCodeEnum.RC500, "评价保存失败");
        }
        List<ReviewTagVO> tagVOs = tags.stream().map(this::toTagVO).toList();
        ReviewVO vo = assembler.toVO(saved, tagVOs, ReviewViewMode.OWNER, patient.getId(), null);

        ReviewSubmitVO result = new ReviewSubmitVO();
        result.setReview(vo);
        result.setAuditRequired(!properties.isAutoPublish());
        result.setTips(properties.isAutoPublish() ? "评价已发布" : "评价已提交，审核通过后展示");
        return result;
    }

    @Override
    public PageResult<ReviewVO> myReviews(MyReviewQueryParam param) {
        ReviewPatientDTO patient = currentPatientProvider.require();
        MyReviewQueryParam query = param == null ? new MyReviewQueryParam() : param;
        if (query.getStatus() != null && (query.getStatus() < 0 || query.getStatus() > 3)) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "评价状态不合法");
        }

        Page<Review> page = reviewMapper.selectPage(
                new Page<>(normalizePageNum(query.getPageNum()), normalizePageSize(query.getPageSize())),
                Wrappers.<Review>lambdaQuery()
                        .eq(Review::getPatientId, patient.getId())
                        .eq(query.getStatus() != null, Review::getStatus, query.getStatus())
                        .orderByDesc(Review::getCreatedAt)
        );
        return toPage(page, ReviewViewMode.OWNER, patient.getId(), null);
    }

    @Override
    public ReviewVO getById(Long reviewId) {
        Review review = getExistingReview(reviewId);
        OperatorContext.Operator operator = operatorContext.current();

        if (canViewInternal(operator, review)) {
            return assembler.toVO(review, tagsOf(reviewId), ReviewViewMode.ADMIN, null, operator);
        }
        if (review.getStatus() != null && review.getStatus() == ReviewStatus.PUBLISHED.getCode()) {
            return assembler.toVO(review, tagsOf(reviewId), ReviewViewMode.PUBLIC, null, operator);
        }
        if (isStaff(operator)) {
            throw new BusinessException(ReturnCodeEnum.RC403, "无权查看该评价");
        }

        ReviewPatientDTO patient = currentPatientProvider.require();
        if (!Objects.equals(patient.getId(), review.getPatientId())) {
            throw new BusinessException(ReturnCodeEnum.REVIEW_NOT_FOUND);
        }
        return assembler.toVO(review, tagsOf(reviewId), ReviewViewMode.OWNER, patient.getId(), operator);
    }

    @Override
    public ReviewVO getByAppointment(Long appointmentId) {
        ReviewPatientDTO patient = currentPatientProvider.require();
        Review review = findByAppointment(appointmentId);
        if (review == null || !Objects.equals(patient.getId(), review.getPatientId())) {
            throw new BusinessException(ReturnCodeEnum.REVIEW_NOT_FOUND);
        }
        return assembler.toVO(review, tagsOf(review.getId()), ReviewViewMode.OWNER, patient.getId(), null);
    }

    /* ==================== 公开查询 ==================== */

    @Override
    public PageResult<ReviewVO> doctorReviews(Long doctorId, ReviewQueryParam param) {
        validateId(doctorId, "医生ID");
        ReviewQueryParam query = param == null ? new ReviewQueryParam() : param;

        LambdaQueryWrapper<Review> wrapper = Wrappers.<Review>lambdaQuery()
                .eq(Review::getDoctorId, doctorId)
                .eq(Review::getStatus, ReviewStatus.PUBLISHED.getCode());
        applyPublicFilters(wrapper, query);

        Page<Review> page = reviewMapper.selectPage(
                new Page<>(normalizePageNum(query.getPageNum()), normalizePageSize(query.getPageSize())),
                wrapper
        );
        return toPage(page, ReviewViewMode.PUBLIC, null, null);
    }

    @Override
    public PageResult<ReviewVO> hospitalReviews(Long hospitalId, ReviewQueryParam param) {
        validateId(hospitalId, "医院ID");
        ReviewQueryParam query = param == null ? new ReviewQueryParam() : param;

        LambdaQueryWrapper<Review> wrapper = Wrappers.<Review>lambdaQuery()
                .eq(Review::getHospitalId, hospitalId)
                .eq(Review::getStatus, ReviewStatus.PUBLISHED.getCode());
        applyPublicFilters(wrapper, query);

        Page<Review> page = reviewMapper.selectPage(
                new Page<>(normalizePageNum(query.getPageNum()), normalizePageSize(query.getPageSize())),
                wrapper
        );
        return toPage(page, ReviewViewMode.PUBLIC, null, null);
    }

    @Override
    public ReviewSummaryVO summary(Long doctorId, Long hospitalId) {
        if (doctorId == null && hospitalId == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "医生ID和医院ID不能同时为空");
        }
        if (doctorId != null && hospitalId != null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "医生ID和医院ID只能传一个");
        }
        if (doctorId != null && doctorId <= 0) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "医生ID不合法");
        }
        if (hospitalId != null && hospitalId <= 0) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "医院ID不合法");
        }

        ReviewSummaryRow row = doctorId != null
                ? reviewMapper.selectDoctorSummary(doctorId)
                : reviewMapper.selectHospitalSummary(hospitalId);
        List<ReviewTagStatRow> tagRows = doctorId != null
                ? reviewMapper.selectDoctorTagStats(doctorId, TOP_TAG_LIMIT)
                : reviewMapper.selectHospitalTagStats(hospitalId, TOP_TAG_LIMIT);

        long total = row == null ? 0 : nvl(row.getTotal());
        BigDecimal averageScore = row == null || row.getAvgScore() == null
                ? BigDecimal.ZERO
                : row.getAvgScore();
        averageScore = averageScore.setScale(1, RoundingMode.HALF_UP);

        long goodCount = nvl(row == null ? null : row.getScore4Count())
                + nvl(row == null ? null : row.getScore5Count());
        BigDecimal goodRate = total == 0
                ? BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP)
                : BigDecimal.valueOf(goodCount * 100.0 / total).setScale(1, RoundingMode.HALF_UP);

        Map<Integer, Long> distribution = new LinkedHashMap<>();
        distribution.put(1, nvl(row == null ? null : row.getScore1Count()));
        distribution.put(2, nvl(row == null ? null : row.getScore2Count()));
        distribution.put(3, nvl(row == null ? null : row.getScore3Count()));
        distribution.put(4, nvl(row == null ? null : row.getScore4Count()));
        distribution.put(5, nvl(row == null ? null : row.getScore5Count()));

        ReviewSummaryVO vo = new ReviewSummaryVO();
        vo.setDoctorId(doctorId);
        vo.setHospitalId(hospitalId);
        vo.setTotal(total);
        vo.setAverageScore(averageScore);
        vo.setGoodRate(goodRate);
        vo.setDistribution(distribution);
        vo.setTopTags(tagRows == null
                ? List.of()
                : tagRows.stream().map(this::toTagStatVO).toList());
        return vo;
    }

    @Override
    public List<ReviewTagVO> enabledTags() {
        return listEnabledTags();
    }

    // 管理端

    @Override
    public List<ReviewTagVO> allTags() {
        return reviewTagMapper.selectList(Wrappers.<ReviewTag>lambdaQuery()
                        .orderByAsc(ReviewTag::getSortNo)
                        .orderByAsc(ReviewTag::getId))
                .stream()
                .map(this::toTagVO)
                .toList();
    }

    @Override
    public PageResult<ReviewVO> adminSearch(ReviewAdminQueryParam param) {
        OperatorContext.Operator operator = operatorContext.current();
        ReviewAdminQueryParam query = param == null ? new ReviewAdminQueryParam() : param;

        if (!operator.isSuperAdmin()) {
            if (operator.hasRole("HOSPITAL_ADMIN") && operator.hospitalId() != null) {
                // 医院管理员：只看本院
                query.setHospitalId(operator.hospitalId());
            } else if (operator.hasRole("DOCTOR")) {
                // 医生：只看自己的评价
                Long doctorId = resolveDoctorId(operator);
                if (doctorId == null) {
                    throw new BusinessException(ReturnCodeEnum.RC403, "未找到医生档案");
                }
                query.setDoctorId(doctorId);
            } else {
                throw new BusinessException(ReturnCodeEnum.RC403, "仅平台管理员、医院管理员或医生可查看");
            }
        }
        if (query.getStatus() != null && (query.getStatus() < 0 || query.getStatus() > 3)) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "评价状态不合法");
        }

        String keyword = StringUtils.hasText(query.getKeyword())
                ? query.getKeyword().trim()
                : null;

        LambdaQueryWrapper<Review> wrapper = Wrappers.<Review>lambdaQuery()
                .eq(query.getStatus() != null, Review::getStatus, query.getStatus())
                .eq(query.getDoctorId() != null, Review::getDoctorId, query.getDoctorId())
                .eq(query.getHospitalId() != null, Review::getHospitalId, query.getHospitalId());
        if (keyword != null) {
            wrapper.and(w -> w.like(Review::getContent, keyword)
                    .or().like(Review::getDoctorName, keyword)
                    .or().like(Review::getHospitalName, keyword));
        }
        wrapper.orderByAsc(Review::getStatus).orderByDesc(Review::getCreatedAt);

        Page<Review> page = reviewMapper.selectPage(
                new Page<>(normalizePageNum(query.getPageNum()), normalizePageSize(query.getPageSize())),
                wrapper
        );
        return toPage(page, ReviewViewMode.ADMIN, null, operator);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReviewVO audit(Long reviewId, ReviewAuditParam param) {
        OperatorContext.Operator operator = operatorContext.requirePlatformAdmin();
        getExistingReview(reviewId);

        if (param == null || param.getStatus() == null
                || param.getStatus() < ReviewStatus.PUBLISHED.getCode()
                || param.getStatus() > ReviewStatus.VIOLATION.getCode()) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR,
                    "审核结果只能是1（发布）、2（隐藏）、3（违规）");
        }
        String remark = StringUtils.hasText(param.getRemark()) ? param.getRemark().trim() : null;
        if (param.getStatus() == ReviewStatus.VIOLATION.getCode() && remark == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "违规评价必须填写审核意见");
        }

        LambdaUpdateWrapper<Review> update = Wrappers.lambdaUpdate();
        update.eq(Review::getId, reviewId)
                .set(Review::getStatus, param.getStatus())
                .set(Review::getAuditBy, operator.accountId())
                .set(Review::getAuditAt, LocalDateTime.now())
                .set(Review::getAuditRemark, remark);
        reviewMapper.update(null, update);
        return adminVO(reviewId, operator);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReviewVO reply(Long reviewId, ReviewReplyParam param) {
        OperatorContext.Operator operator = operatorContext.requireStaff();
        Review review = getExistingReview(reviewId);

        if (review.getStatus() == null || review.getStatus() != ReviewStatus.PUBLISHED.getCode()) {
            throw new BusinessException(ReturnCodeEnum.REVIEW_STATUS_ERROR, "只有已发布的评价才能回复");
        }
        if (!canReply(operator, review)) {
            throw new BusinessException(ReturnCodeEnum.RC403, "只能回复本院或本人的评价");
        }
        if (param == null || !StringUtils.hasText(param.getContent())) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "回复内容不能为空");
        }
        String content = param.getContent().trim();
        if (content.length() > 1000) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "回复内容不能超过1000字");
        }

        LambdaUpdateWrapper<Review> update = Wrappers.lambdaUpdate();
        update.eq(Review::getId, reviewId)
                .set(Review::getReplyContent, content)
                .set(Review::getReplyBy, operator.accountId())
                .set(Review::getReplyAt, LocalDateTime.now());
        reviewMapper.update(null, update);
        return adminVO(reviewId, operator);
    }

    // 标签管理

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReviewTagVO createTag(ReviewTagSaveParam param) {
        if (param == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "标签参数不能为空");
        }
        String tagName = requireText(param.getTagName(), "标签名称不能为空");
        if (tagName.length() > 20) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "标签名称不能超过20字");
        }
        validateTagType(param.getTagType());
        int status = param.getStatus() == null ? 1 : param.getStatus();
        validateTagStatus(status);

        Long count = reviewTagMapper.selectCount(Wrappers.<ReviewTag>lambdaQuery()
                .eq(ReviewTag::getTagName, tagName));
        if (count != null && count > 0) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "标签名称已存在");
        }

        ReviewTag tag = new ReviewTag();
        tag.setTagName(tagName);
        tag.setTagType(param.getTagType());
        tag.setSortNo(param.getSortNo() == null ? 0 : param.getSortNo());
        tag.setStatus(status);
        try {
            reviewTagMapper.insert(tag);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "标签名称已存在");
        }
        return toTagVO(reviewTagMapper.selectById(tag.getId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReviewTagVO updateTag(Long tagId, ReviewTagSaveParam param) {
        ReviewTag tag = getExistingTag(tagId);
        if (param == null) {
            return toTagVO(tag);
        }
        if (param.getTagName() != null) {
            String tagName = requireText(param.getTagName(), "标签名称不能为空");
            if (tagName.length() > 20) {
                throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "标签名称不能超过20字");
            }
            Long count = reviewTagMapper.selectCount(Wrappers.<ReviewTag>lambdaQuery()
                    .eq(ReviewTag::getTagName, tagName)
                    .ne(ReviewTag::getId, tagId));
            if (count != null && count > 0) {
                throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "标签名称已存在");
            }
            tag.setTagName(tagName);
        }
        if (param.getTagType() != null) {
            validateTagType(param.getTagType());
            tag.setTagType(param.getTagType());
        }
        if (param.getSortNo() != null) {
            tag.setSortNo(param.getSortNo());
        }
        if (param.getStatus() != null) {
            validateTagStatus(param.getStatus());
            tag.setStatus(param.getStatus());
        }
        try {
            reviewTagMapper.updateById(tag);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "标签名称已存在");
        }
        return toTagVO(reviewTagMapper.selectById(tagId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReviewTagVO updateTagStatus(Long tagId, Integer status) {
        validateTagStatus(status);
        getExistingTag(tagId);
        LambdaUpdateWrapper<ReviewTag> update = Wrappers.lambdaUpdate();
        update.eq(ReviewTag::getId, tagId).set(ReviewTag::getStatus, status);
        reviewTagMapper.update(null, update);
        return toTagVO(reviewTagMapper.selectById(tagId));
    }

    // 标签辅助

    private List<ReviewTagVO> listEnabledTags() {
        return reviewTagMapper.selectList(Wrappers.<ReviewTag>lambdaQuery()
                        .eq(ReviewTag::getStatus, 1)
                        .orderByAsc(ReviewTag::getSortNo)
                        .orderByAsc(ReviewTag::getId))
                .stream()
                .map(this::toTagVO)
                .toList();
    }

    private Map<Long, List<ReviewTagVO>> mapByReviewIds(Collection<Long> reviewIds) {
        if (reviewIds == null || reviewIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Long> ids = reviewIds.stream().filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }

        List<ReviewTagRel> relations = reviewTagRelMapper.selectList(
                Wrappers.<ReviewTagRel>lambdaQuery().in(ReviewTagRel::getReviewId, ids));
        if (relations.isEmpty()) {
            return Collections.emptyMap();
        }

        Set<Long> tagIds = relations.stream()
                .map(ReviewTagRel::getTagId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (tagIds.isEmpty()) {
            return Collections.emptyMap();
        }

        Map<Long, ReviewTag> tagMap = reviewTagMapper.selectBatchIds(tagIds).stream()
                .collect(Collectors.toMap(ReviewTag::getId, Function.identity(), (left, right) -> left));

        Map<Long, List<ReviewTagVO>> result = new HashMap<>();
        for (ReviewTagRel relation : relations) {
            ReviewTag tag = tagMap.get(relation.getTagId());
            if (tag != null) {
                result.computeIfAbsent(relation.getReviewId(), key -> new ArrayList<>()).add(toTagVO(tag));
            }
        }
        result.values().forEach(list -> list.sort(Comparator
                .comparingInt((ReviewTagVO tag) -> tag.getSortNo() == null ? 0 : tag.getSortNo())
                .thenComparing(ReviewTagVO::getId, Comparator.nullsLast(Long::compareTo))));
        return result;
    }

    private List<ReviewTag> loadEnabledTagsByIds(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        Map<Long, ReviewTag> enabledMap = reviewTagMapper.selectBatchIds(ids).stream()
                .filter(tag -> tag.getStatus() != null && tag.getStatus() == 1)
                .collect(Collectors.toMap(ReviewTag::getId, Function.identity(), (left, right) -> left));
        return ids.stream()
                .map(enabledMap::get)
                .filter(Objects::nonNull)
                .toList();
    }

    private ReviewTagVO toTagVO(ReviewTag tag) {
        if (tag == null) {
            return null;
        }
        ReviewTagVO vo = new ReviewTagVO();
        vo.setId(tag.getId());
        vo.setTagName(tag.getTagName());
        vo.setTagType(tag.getTagType());
        vo.setTagTypeName(ReviewTagType.labelOf(tag.getTagType()));
        vo.setSortNo(tag.getSortNo());
        vo.setStatus(tag.getStatus());
        vo.setStatusName(tag.getStatus() != null && tag.getStatus() == 1 ? "启用" : "停用");
        return vo;
    }

    private ReviewTag getExistingTag(Long tagId) {
        if (tagId == null || tagId <= 0) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "标签ID不合法");
        }
        ReviewTag tag = reviewTagMapper.selectById(tagId);
        if (tag == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "标签不存在");
        }
        return tag;
    }

    private void validateTagType(Integer tagType) {
        if (tagType == null || (tagType != 1 && tagType != 2)) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR,
                    "标签类型只能是1（好评）或2（差评）");
        }
    }

    private void validateTagStatus(Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR,
                    "标签状态只能是0（停用）或1（启用）");
        }
    }

    private String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, message);
        }
        return value.trim();
    }

    /* ==================== 评价辅助 ==================== */

    private void applyPublicFilters(LambdaQueryWrapper<Review> wrapper, ReviewQueryParam query) {
        if (query.getScore() != null) {
            if (query.getScore() < 1 || query.getScore() > 5) {
                throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "评分只能是1-5星");
            }
            wrapper.eq(Review::getScore, query.getScore());
        }
        if (query.getTagId() != null) {
            if (query.getTagId() <= 0) {
                throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "标签ID不合法");
            }
            wrapper.apply("EXISTS (SELECT 1 FROM review_tag_rel rel "
                    + "WHERE rel.review_id = review.id AND rel.tag_id = {0})", query.getTagId());
        }
        String sortBy = StringUtils.hasText(query.getSortBy())
                ? query.getSortBy().toLowerCase()
                : "latest";
        switch (sortBy) {
            case "latest" -> wrapper.orderByDesc(Review::getCreatedAt);
            case "highest" -> wrapper.orderByDesc(Review::getScore)
                    .orderByDesc(Review::getCreatedAt);
            default -> throw new BusinessException(ReturnCodeEnum.PARAM_ERROR,
                    "排序方式只支持 latest/highest");
        }
    }

    private PageResult<ReviewVO> toPage(Page<Review> page,
                                        ReviewViewMode mode,
                                        Long viewerPatientId,
                                        OperatorContext.Operator operator) {
        Map<Long, List<ReviewTagVO>> tagMap = mapByReviewIds(
                page.getRecords().stream().map(Review::getId).toList());
        List<ReviewVO> records = page.getRecords().stream()
                .map(review -> assembler.toVO(
                        review,
                        tagMap.getOrDefault(review.getId(), List.of()),
                        mode,
                        viewerPatientId,
                        operator
                ))
                .toList();
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    private ReviewEligibility evaluate(ReviewAppointmentDTO appointment,
                                       Review existing,
                                       LocalDateTime deadline) {
        if (appointment.getStatus() == null
                || appointment.getStatus() != AppointmentStatus.VISITED.getCode()) {
            return ReviewEligibility.STATUS_NOT_ALLOWED;
        }
        if (existing != null) {
            return ReviewEligibility.ALREADY_REVIEWED;
        }
        if (deadline == null) {
            return ReviewEligibility.INFO_INCOMPLETE;
        }
        if (LocalDateTime.now().isAfter(deadline)) {
            return ReviewEligibility.EXPIRED;
        }
        return ReviewEligibility.OK;
    }

    /**
     * 调用预约服务，并对预约侧暂未返回的字段做兜底。
     */
    private ReviewAppointmentDTO loadAppointment(Long appointmentId) {
        validateId(appointmentId, "预约ID");
        ReviewAppointmentDTO appointment = ResultDataUtils.getData(
                reviewAppointmentClient.getById(appointmentId));
        if (appointment == null) {
            throw new BusinessException(ReturnCodeEnum.APPOINTMENT_NOT_FOUND);
        }
        if (appointment.getPatientId() == null) {
            appointment.setPatientId(appointment.getUserId());
        }
        if (appointment.getVisitDate() == null) {
            appointment.setVisitDate(appointment.getAppointmentDate());
        }
        if (appointment.getVisitPersonId() == null) {
            appointment.setVisitPersonId(0L);
        }
        if (appointment.getDeptId() == null) {
            appointment.setDeptId(0L);
        }
        if (appointment.getHospitalId() == null) {
            appointment.setHospitalId(0L);
        }
        if (appointment.getDoctorId() == null) {
            appointment.setDoctorId(0L);
        }
        return appointment;
    }

    private Review findByAppointment(Long appointmentId) {
        validateId(appointmentId, "预约ID");
        return reviewMapper.selectOne(Wrappers.<Review>lambdaQuery()
                .eq(Review::getAppointmentId, appointmentId)
                .last("LIMIT 1"));
    }

    private Review getExistingReview(Long reviewId) {
        validateId(reviewId, "评价ID");
        Review review = reviewMapper.selectById(reviewId);
        if (review == null) {
            throw new BusinessException(ReturnCodeEnum.REVIEW_NOT_FOUND);
        }
        return review;
    }

    private void checkOwner(ReviewAppointmentDTO appointment, ReviewPatientDTO patient) {
        Long ownerId = appointment.getPatientId() != null
                ? appointment.getPatientId()
                : appointment.getUserId();
        if (ownerId == null || !Objects.equals(ownerId, patient.getId())) {
            throw new BusinessException(ReturnCodeEnum.RC403, "只能评价自己的预约");
        }
    }

    private LocalDateTime resolveDeadline(ReviewAppointmentDTO appointment) {
        LocalDate baseDate = appointment.getVisitDate();
        if (baseDate == null) {
            baseDate = appointment.getAppointmentDate();
        }
        if (baseDate == null && appointment.getCreateTime() != null) {
            baseDate = appointment.getCreateTime().toLocalDate();
        }
        if (baseDate == null) {
            return null;
        }
        int days = Math.max(properties.getAllowDays(), 0);
        return baseDate.plusDays(days).atTime(23, 59, 59);
    }

    private ReviewAppointmentVO toAppointmentVO(ReviewAppointmentDTO appointment) {
        ReviewAppointmentVO vo = new ReviewAppointmentVO();
        vo.setId(appointment.getId());
        vo.setAppointmentNo(appointment.getAppointmentNo());
        vo.setHospitalId(appointment.getHospitalId());
        vo.setHospitalName(appointment.getHospitalName());
        vo.setDeptId(appointment.getDeptId());
        vo.setDeptName(appointment.getDeptName());
        vo.setDoctorId(appointment.getDoctorId());
        vo.setDoctorName(appointment.getDoctorName());
        vo.setVisitDate(appointment.getVisitDate());
        vo.setTimeSlot(appointment.getTimeSlot());
        vo.setStatus(appointment.getStatus());
        vo.setStatusName(AppointmentStatus.labelOf(appointment.getStatus()));
        return vo;
    }

    private List<String> normalizeImages(List<String> images) {
        if (images == null || images.isEmpty()) {
            return List.of();
        }
        List<String> result = images.stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .distinct()
                .collect(Collectors.toCollection(ArrayList::new));
        if (result.size() > properties.getMaxImages()) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR,
                    "最多上传" + properties.getMaxImages() + "张图片");
        }
        for (String url : result) {
            if (url.length() > 500) {
                throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "图片地址过长");
            }
            String lower = url.toLowerCase();
            if (!(lower.startsWith("http://")
                    || lower.startsWith("https://")
                    || lower.startsWith("/uploads/"))) {
                throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "图片地址不合法");
            }
            if (url.contains("..")) {
                throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "图片地址不合法");
            }
        }
        return result;
    }

    private List<Long> normalizeTagIds(List<Long> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return List.of();
        }
        List<Long> result = tagIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toCollection(ArrayList::new));
        if (result.size() > properties.getMaxTags()) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR,
                    "最多选择" + properties.getMaxTags() + "个标签");
        }
        return result;
    }

    private List<ReviewTag> loadValidTags(List<Long> tagIds) {
        if (tagIds.isEmpty()) {
            return List.of();
        }
        List<ReviewTag> tags = loadEnabledTagsByIds(tagIds);
        if (tags.size() != tagIds.size()) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "评价标签不存在或已停用");
        }
        return tags;
    }

    private List<ReviewTagVO> tagsOf(Long reviewId) {
        return mapByReviewIds(List.of(reviewId)).getOrDefault(reviewId, List.of());
    }

    private boolean canViewInternal(OperatorContext.Operator operator, Review review) {
        if (operator == null) {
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

    private boolean isStaff(OperatorContext.Operator operator) {
        return operator != null
                && (operator.hasRole("SUPER_ADMIN")
                || operator.hasRole("HOSPITAL_ADMIN")
                || operator.hasRole("DOCTOR"));
    }

    private boolean canReply(OperatorContext.Operator operator, Review review) {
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

    private ReviewVO adminVO(Long reviewId, OperatorContext.Operator operator) {
        Review review = getExistingReview(reviewId);
        return assembler.toVO(
                review,
                tagsOf(reviewId),
                ReviewViewMode.ADMIN,
                null,
                operator
        );
    }

    private ReviewTagStatVO toTagStatVO(ReviewTagStatRow row) {
        ReviewTagStatVO vo = new ReviewTagStatVO();
        vo.setTagId(row.getTagId());
        vo.setTagName(row.getTagName());
        vo.setTagType(row.getTagType());
        vo.setCount(nvl(row.getTagCount()));
        return vo;
    }

    private void validateScore(Integer score, String label) {
        if (score == null || score < 1 || score > 5) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, label + "只能是1-5星");
        }
    }

    private void validateId(Long id, String label) {
        if (id == null || id <= 0) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, label + "不合法");
        }
    }

    private long normalizePageNum(Long pageNum) {
        return pageNum == null || pageNum < 1 ? 1L : pageNum;
    }

    private long normalizePageSize(Long pageSize) {
        if (pageSize == null || pageSize < 1) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(pageSize, MAX_PAGE_SIZE);
    }

    private long nvl(Long value) {
        return value == null ? 0L : value;
    }

    private Long resolveDoctorId(OperatorContext.Operator operator) {
        if (operator.doctorId() != null && operator.doctorId() > 0) {
            return operator.doctorId();
        }
        try {
            DoctorDTO doctor = ResultDataUtils.getData(reviewDoctorClient.getByAccount(operator.accountId()));
            return doctor == null ? null : doctor.getId();
        } catch (Exception e) {
            return null;
        }
    }
}