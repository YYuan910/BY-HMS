package com.bycd.hospital.service.impl;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bycd.apis.AuthAdminApi;
import com.bycd.apis.PlatformAuditApi;
import com.bycd.dto.AdminProvisionDTO;
import com.bycd.dto.AuditRecordDTO;
import com.bycd.exception.BusinessException;
import com.bycd.hospital.dto.AuditParam;
import com.bycd.hospital.dto.HospitalApplyParam;
import com.bycd.hospital.dto.HospitalApplyQueryParam;
import com.bycd.hospital.entity.ApplyLog;
import com.bycd.hospital.entity.Hospital;
import com.bycd.hospital.mapper.ApplyLogMapper;
import com.bycd.hospital.mapper.HospitalMapper;
import com.bycd.hospital.service.HospitalApplyService;
import com.bycd.hospital.support.ApplyStatus;
import com.bycd.hospital.support.ApplyTimelineAssembler;
import com.bycd.hospital.support.QueryDict;
import com.bycd.hospital.vo.ApplyTimelineVO;
import com.bycd.hospital.vo.HospitalApplyVO;
import com.bycd.result.PageResult;
import com.bycd.result.ReturnCodeEnum;
import com.bycd.util.ResultDataUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * 医院入驻实现。
 *
 * <p>状态机：提交(0) → 通过(1) / 驳回(2)；驳回后重提回到 0。
 * 所有状态迁移都用条件更新（CAS），避免审核员与申请人并发操作把状态写乱。</p>
 *
 * @author 贝利亚大王
 * @date 2026/11/18
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HospitalApplyServiceImpl implements HospitalApplyService {

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 100;
    /** 与 sys_config.hospital.apply.max_reject 默认值保持一致 */
    private static final int MAX_REJECT = 3;

    private static final DateTimeFormatter CODE_TIME =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final HospitalMapper hospitalMapper;
    private final ApplyLogMapper applyLogMapper;
    private final AuthAdminApi authAdminApi;
    private final PlatformAuditApi platformAuditApi;
    private final ApplyTimelineAssembler timelineAssembler;

    @Override
    public HospitalApplyVO current(Long accountId) {
        Hospital hospital = latestByAccount(accountId);
        return hospital == null ? null : toVO(hospital);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public HospitalApplyVO submit(Long accountId, HospitalApplyParam param) {
        Hospital exist = latestByAccount(accountId);
        if (exist != null) {
            Integer status = exist.getAuditStatus();
            if (Objects.equals(status, ApplyStatus.PENDING)) {
                throw new BusinessException(ReturnCodeEnum.HOSPITAL_APPLY_AUDITING);
            }
            if (Objects.equals(status, ApplyStatus.APPROVED)) {
                throw new BusinessException(ReturnCodeEnum.HOSPITAL_APPLY_APPROVED);
            }
            throw new BusinessException(ReturnCodeEnum.HOSPITAL_APPLY_REJECTED);
        }

        Hospital hospital = new Hospital();
        fillHospital(hospital, param);
        hospital.setHospitalCode(generateHospitalCode());
        // 审核状态只能由服务端维护，前端无法直接置为通过
        hospital.setAuditStatus(ApplyStatus.PENDING);
        hospital.setStatus(1);
        hospital.setSortNo(0);
        hospital.setCreatedBy(accountId);
        hospital.setSubmitCount(1);
        hospital.setRejectCount(0);
        hospital.setLastSubmitAt(LocalDateTime.now());
        hospital.setVersion(0);
        try {
            hospitalMapper.insert(hospital);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "执业许可证编号已被其他机构使用");
        }

        saveLog(ApplyStatus.BIZ_HOSPITAL, hospital.getId(), accountId,
                ApplyStatus.ACTION_SUBMIT, param);
        return toVO(hospital);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public HospitalApplyVO resubmit(Long accountId, HospitalApplyParam param) {
        Hospital exist = latestByAccount(accountId);
        if (exist == null) {
            throw new BusinessException(ReturnCodeEnum.HOSPITAL_APPLY_NOT_FOUND);
        }
        if (!Objects.equals(exist.getAuditStatus(), ApplyStatus.REJECTED)) {
            throw new BusinessException(ReturnCodeEnum.HOSPITAL_APPLY_STATUS_ERROR,
                    "只有被驳回的申请才能修改重提");
        }
        if (exist.getRejectCount() != null && exist.getRejectCount() >= MAX_REJECT) {
            throw new BusinessException(ReturnCodeEnum.HOSPITAL_APPLY_STATUS_ERROR,
                    "驳回次数已达上限，请联系平台客服处理");
        }

        LambdaUpdateWrapper<Hospital> update = Wrappers.lambdaUpdate();
        update.eq(Hospital::getId, exist.getId())
                .eq(Hospital::getAuditStatus, ApplyStatus.REJECTED)
                .set(Hospital::getName, trim(param.getName()))
                .set(Hospital::getShortName, trimToNull(param.getShortName()))
                .set(Hospital::getLevelCode, param.getLevelCode())
                .set(Hospital::getCategoryCode, param.getCategoryCode())
                .set(Hospital::getAreaCode, param.getAreaCode())
                .set(Hospital::getAddress, trimToNull(param.getAddress()))
                .set(Hospital::getLongitude, param.getLongitude())
                .set(Hospital::getLatitude, param.getLatitude())
                .set(Hospital::getContactName, trim(param.getContactName()))
                .set(Hospital::getContactPhone, trim(param.getContactPhone()))
                .set(Hospital::getLicenseNo, trim(param.getLicenseNo()))
                .set(Hospital::getLicenseUrl, trim(param.getLicenseUrl()))
                .set(Hospital::getIntro, trimToNull(param.getIntro()))
                .set(Hospital::getAuditStatus, ApplyStatus.PENDING)
                .set(Hospital::getLastSubmitAt, LocalDateTime.now())
                .setSql("submit_count = submit_count + 1");

        int rows;
        try {
            rows = hospitalMapper.update(null, update);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "执业许可证编号已被其他机构使用");
        }
        if (rows == 0) {
            throw new BusinessException(ReturnCodeEnum.HOSPITAL_APPLY_STATUS_ERROR,
                    "申请状态已变化，请刷新后重试");
        }

        saveLog(ApplyStatus.BIZ_HOSPITAL, exist.getId(), accountId,
                ApplyStatus.ACTION_RESUBMIT, param);
        return toVO(hospitalMapper.selectById(exist.getId()));
    }

    @Override
    public List<ApplyTimelineVO> timeline(Long accountId) {
        Hospital hospital = latestByAccount(accountId);
        if (hospital == null) {
            return List.of();
        }
        return timelineByHospital(hospital.getId());
    }

    @Override
    public List<ApplyTimelineVO> timelineByHospital(Long hospitalId) {
        return timelineAssembler.build(ApplyStatus.BIZ_HOSPITAL, hospitalId, "申请人");
    }

    @Override
    public PageResult<HospitalApplyVO> page(HospitalApplyQueryParam param) {
        HospitalApplyQueryParam query = param == null ? new HospitalApplyQueryParam() : param;
        long current = query.getPageNum() == null || query.getPageNum() < 1 ? 1L : query.getPageNum();
        long size = query.getPageSize() == null || query.getPageSize() < 1
                ? DEFAULT_PAGE_SIZE : Math.min(query.getPageSize(), MAX_PAGE_SIZE);

        LambdaQueryWrapper<Hospital> wrapper = Wrappers.lambdaQuery();
        wrapper.eq(query.getAuditStatus() != null, Hospital::getAuditStatus, query.getAuditStatus());
        String keyword = trimToNull(query.getKeyword());
        if (keyword != null) {
            wrapper.and(w -> w.like(Hospital::getName, keyword)
                    .or()
                    .like(Hospital::getShortName, keyword)
                    .or()
                    .like(Hospital::getLicenseNo, keyword));
        }
        wrapper.orderByDesc(Hospital::getLastSubmitAt).orderByDesc(Hospital::getId);

        Page<Hospital> page = hospitalMapper.selectPage(new Page<>(current, size), wrapper);
        List<HospitalApplyVO> rows = page.getRecords().stream()
                .map(this::toVO)
                .collect(Collectors.toList());
        return PageResult.of(rows, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public HospitalApplyVO detail(Long hospitalId) {
        return toVO(requireHospital(hospitalId));
    }

    /**
     * 审核通过：CAS 改状态 → 开通医院管理员 → 写审核流水。
     *
     * <p>三步在同一个事务里：开通账号或写流水失败都会回滚状态，
     * 避免出现"审核通过但没有管理员/没有记录"的中间态。</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long hospitalId, AuditParam param, Long auditorId) {
        Hospital hospital = requireHospital(hospitalId);
        if (!Objects.equals(hospital.getAuditStatus(), ApplyStatus.PENDING)) {
            throw new BusinessException(ReturnCodeEnum.HOSPITAL_APPLY_STATUS_ERROR,
                    "该申请不是待审核状态，可能已被处理");
        }
        if (param == null || param.getAuditStatus() == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "审核结果不能为空");
        }
        String remark = trimToNull(param.getAuditRemark());
        if (param.getAuditStatus() == 2 && remark == null) {
            throw new BusinessException(ReturnCodeEnum.HOSPITAL_APPLY_REMARK_REQUIRED);
        }

        LambdaUpdateWrapper<Hospital> update = Wrappers.lambdaUpdate();
        update.eq(Hospital::getId, hospitalId)
                .eq(Hospital::getAuditStatus, ApplyStatus.PENDING)
                .set(Hospital::getAuditStatus, param.getAuditStatus())
                .set(Hospital::getAuditRemark, remark);
        if (param.getAuditStatus() == 2) {
            update.setSql("reject_count = reject_count + 1");
        }
        int rows = hospitalMapper.update(null, update);
        if (rows == 0) {
            throw new BusinessException(ReturnCodeEnum.HOSPITAL_APPLY_STATUS_ERROR,
                    "该申请已被其他审核员处理，请刷新列表");
        }

        // 通过时开通管理员账号；平台手工录入（created_by=0）的医院没有申请人账号，跳过
        if (param.getAuditStatus() == 1
                && hospital.getCreatedBy() != null && hospital.getCreatedBy() > 0) {
            AdminProvisionDTO provision = new AdminProvisionDTO();
            provision.setAccountId(hospital.getCreatedBy());
            provision.setHospitalId(hospitalId);
            provision.setRealName(hospital.getContactName());
            provision.setHospitalName(hospital.getName());
            ResultDataUtils.getData(authAdminApi.provisionHospitalAdmin(provision));
        }

        AuditRecordDTO record = new AuditRecordDTO();
        record.setBizType(ApplyStatus.BIZ_HOSPITAL);
        record.setBizId(hospitalId);
        record.setAuditStatus(param.getAuditStatus());
        record.setAuditRemark(remark);
        record.setAuditorId(auditorId == null ? 0L : auditorId);
        record.setAuditorName("平台审核员");
        ResultDataUtils.getData(platformAuditApi.record(record));
    }

    @Override
    public Map<String, Object> dict() {
        Map<String, Object> dict = new LinkedHashMap<>();
        dict.put("levels", List.of(
                item("1", "三级甲等"), item("2", "三级乙等"), item("3", "二级甲等"),
                item("4", "二级乙等"), item("5", "一级"), item("9", "未定级")));
        dict.put("categories", List.of(
                item("1", "综合医院"), item("2", "中医医院"), item("3", "专科医院"),
                item("4", "妇幼医院"), item("5", "社区医院")));
        dict.put("auditStatuses", List.of(
                item("0", "待审核"), item("1", "审核通过"), item("2", "审核驳回")));
        return dict;
    }

    // ==================== 内部方法 ====================

    private Hospital latestByAccount(Long accountId) {
        if (accountId == null) {
            throw new BusinessException(ReturnCodeEnum.RC401);
        }
        return hospitalMapper.selectOne(Wrappers.<Hospital>lambdaQuery()
                .eq(Hospital::getCreatedBy, accountId)
                .orderByDesc(Hospital::getId)
                .last("limit 1"));
    }

    private Hospital requireHospital(Long hospitalId) {
        if (hospitalId == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "医院ID不能为空");
        }
        Hospital hospital = hospitalMapper.selectById(hospitalId);
        if (hospital == null) {
            throw new BusinessException(ReturnCodeEnum.HOSPITAL_APPLY_NOT_FOUND);
        }
        return hospital;
    }

    private void fillHospital(Hospital hospital, HospitalApplyParam param) {
        hospital.setName(trim(param.getName()));
        hospital.setShortName(trimToNull(param.getShortName()));
        hospital.setLevelCode(param.getLevelCode());
        hospital.setCategoryCode(param.getCategoryCode());
        hospital.setAreaCode(param.getAreaCode());
        hospital.setAddress(trimToNull(param.getAddress()));
        hospital.setLongitude(param.getLongitude());
        hospital.setLatitude(param.getLatitude());
        hospital.setContactName(trim(param.getContactName()));
        hospital.setContactPhone(trim(param.getContactPhone()));
        hospital.setLicenseNo(trim(param.getLicenseNo()));
        hospital.setLicenseUrl(trim(param.getLicenseUrl()));
        hospital.setIntro(trimToNull(param.getIntro()));
    }

    private void saveLog(int bizType, Long bizId, Long accountId, int action, Object snapshot) {
        ApplyLog log = new ApplyLog();
        log.setBizType(bizType);
        log.setBizId(bizId);
        log.setAccountId(accountId);
        log.setAction(action);
        log.setSnapshot(JSONUtil.toJsonStr(snapshot));
        log.setCreatedAt(LocalDateTime.now());
        applyLogMapper.insert(log);
    }

    private HospitalApplyVO toVO(Hospital hospital) {
        HospitalApplyVO vo = new HospitalApplyVO();
        vo.setId(hospital.getId());
        vo.setHospitalCode(hospital.getHospitalCode());
        vo.setName(hospital.getName());
        vo.setShortName(hospital.getShortName());
        vo.setLevelCode(hospital.getLevelCode());
        vo.setLevelName(QueryDict.hospitalLevelName(hospital.getLevelCode()));
        vo.setCategoryCode(hospital.getCategoryCode());
        vo.setCategoryName(QueryDict.hospitalCategoryName(hospital.getCategoryCode()));
        vo.setAreaCode(hospital.getAreaCode());
        vo.setAddress(hospital.getAddress());
        vo.setLongitude(hospital.getLongitude());
        vo.setLatitude(hospital.getLatitude());
        vo.setContactName(hospital.getContactName());
        vo.setContactPhone(hospital.getContactPhone());
        vo.setLicenseNo(hospital.getLicenseNo());
        vo.setLicenseUrl(hospital.getLicenseUrl());
        vo.setIntro(hospital.getIntro());
        vo.setAuditStatus(hospital.getAuditStatus());
        vo.setAuditStatusName(ApplyStatus.hospitalLabel(hospital.getAuditStatus()));
        vo.setAuditRemark(hospital.getAuditRemark());
        vo.setStatus(hospital.getStatus());
        vo.setSubmitCount(hospital.getSubmitCount());
        vo.setRejectCount(hospital.getRejectCount());
        vo.setLastSubmitAt(hospital.getLastSubmitAt());
        vo.setCreatedAt(hospital.getCreatedAt());
        vo.setUpdatedAt(hospital.getUpdatedAt());

        boolean rejected = Objects.equals(hospital.getAuditStatus(), ApplyStatus.REJECTED);
        vo.setCanEdit(rejected);
        vo.setCanResubmit(rejected);
        if (Objects.equals(hospital.getAuditStatus(), ApplyStatus.PENDING)) {
            vo.setAuditHint("平台将在 48 小时内完成审核，请耐心等待");
        }
        return vo;
    }

    private Map<String, String> item(String value, String label) {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("value", value);
        map.put("label", label);
        return map;
    }

    private String generateHospitalCode() {
        return "H" + LocalDateTime.now().format(CODE_TIME)
                + String.format("%03d", ThreadLocalRandom.current().nextInt(1000));
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
