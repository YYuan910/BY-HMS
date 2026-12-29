package com.bycd.platform.service.impl;

import com.bycd.apis.AppointmentPlatformFeignApi;
import com.bycd.apis.AuthPlatformFeignApi;
import com.bycd.apis.UserPlatformFeignApi;
import com.bycd.dto.AccountBriefDTO;
import com.bycd.dto.BlacklistCreateDTO;
import com.bycd.dto.BlacklistDTO;
import com.bycd.dto.PatientDTO;
import com.bycd.dto.ViolationRecordDTO;
import com.bycd.exception.BusinessException;
import com.bycd.platform.service.BlacklistAdminService;
import com.bycd.platform.service.PlatformLookupService;
import com.bycd.platform.vo.BlacklistAddParam;
import com.bycd.platform.vo.BlacklistRowVO;
import com.bycd.platform.vo.BlacklistStatsVO;
import com.bycd.platform.vo.ViolationRowVO;
import com.bycd.result.PageResult;
import com.bycd.result.ReturnCodeEnum;
import com.bycd.util.ResultDataUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BlacklistAdminServiceImpl implements BlacklistAdminService {

    private static final long MAX_PAGE_SIZE = 100;

    private final AppointmentPlatformFeignApi appointmentPlatformFeignApi;
    private final AuthPlatformFeignApi authPlatformFeignApi;
    private final UserPlatformFeignApi userPlatformFeignApi;
    private final PlatformLookupService lookupService;

    @Override
    public PageResult<BlacklistRowVO> page(String keyword, Integer status, long pageNum, long pageSize) {
        long current = Math.max(pageNum, 1);
        long size = pageSize < 1 ? 10 : Math.min(pageSize, MAX_PAGE_SIZE);
        List<BlacklistDTO> records = ResultDataUtils.getData(
                appointmentPlatformFeignApi.listBlacklists(status, null));
        if (records == null) {
            records = new ArrayList<>();
        }
        List<BlacklistRowVO> rows = toBlacklistRows(records);
        String kw = keyword == null ? "" : keyword.trim().toLowerCase();
        if (!kw.isEmpty()) {
            rows = rows.stream().filter(row -> contains(row.getPatientName(), kw)
                    || contains(row.getPhone(), kw)
                    || contains(row.getNickname(), kw)
                    || contains(row.getReason(), kw)).toList();
        }
        return slice(rows, current, size);
    }

    @Override
    public BlacklistStatsVO stats() {
        List<BlacklistDTO> records = ResultDataUtils.getData(
                appointmentPlatformFeignApi.listBlacklists(null, null));
        if (records == null) {
            records = new ArrayList<>();
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        BlacklistStatsVO stats = new BlacklistStatsVO();
        stats.setTotalCount(records.size());
        stats.setActiveCount(records.stream().filter(item -> isActive(item, now)).count());
        stats.setReleasedCount(records.stream().filter(item -> Objects.equals(item.getStatus(), 0)).count());
        stats.setMonthAddedCount(records.stream()
                .filter(item -> item.getCreatedAt() != null && !item.getCreatedAt().isBefore(monthStart))
                .count());
        return stats;
    }

    @Override
    public Long add(BlacklistAddParam param, Long operatorId) {
        if (param == null || !StringUtils.hasText(param.getPhone())) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "请输入用户手机号");
        }
        String phone = param.getPhone().trim();
        if (!phone.matches("^1\\d{10}$")) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "手机号格式不正确");
        }
        if (param.getDays() == null || param.getDays() < 1) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "请选择封禁天数");
        }
        AccountBriefDTO account = ResultDataUtils.getData(
                authPlatformFeignApi.getAccountByPhone(phone));
        if (account == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "该手机号尚未注册");
        }
        PatientDTO patient = ResultDataUtils.getData(
                userPlatformFeignApi.getPatientByAccount(account.getId()));
        if (patient == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "该账号尚未完成实名认证，无法加入黑名单");
        }
        BlacklistCreateDTO request = new BlacklistCreateDTO();
        request.setPatientId(patient.getId());
        request.setDays(param.getDays());
        request.setReason(param.getReason());
        request.setOperatorId(operatorId == null ? 0L : operatorId);
        return ResultDataUtils.getData(appointmentPlatformFeignApi.addBlacklist(request));
    }

    @Override
    public void release(Long id, String reason, Long operatorId) {
        if (id == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "黑名单记录ID不能为空");
        }
        String releaseReason = StringUtils.hasText(reason) ? reason.trim() : "平台管理员手动解除";
        ResultDataUtils.getData(appointmentPlatformFeignApi.releaseBlacklist(
                id, releaseReason, operatorId == null ? 0L : operatorId));
    }

    @Override
    public PageResult<ViolationRowVO> violationPage(String keyword, Integer status, long pageNum, long pageSize) {
        long current = Math.max(pageNum, 1);
        long size = pageSize < 1 ? 10 : Math.min(pageSize, MAX_PAGE_SIZE);
        List<ViolationRecordDTO> records = ResultDataUtils.getData(
                appointmentPlatformFeignApi.listViolations(null, status));
        if (records == null) {
            records = new ArrayList<>();
        }
        List<ViolationRowVO> rows = toViolationRows(records);
        String kw = keyword == null ? "" : keyword.trim().toLowerCase();
        if (!kw.isEmpty()) {
            rows = rows.stream().filter(row -> contains(row.getPatientName(), kw)
                    || contains(row.getPhone(), kw)
                    || contains(row.getNickname(), kw)
                    || contains(row.getAppointmentNo(), kw)
                    || contains(row.getHospitalName(), kw)).toList();
        }
        return slice(rows, current, size);
    }

    private List<BlacklistRowVO> toBlacklistRows(List<BlacklistDTO> records) {
        Set<Long> patientIds = records.stream().map(BlacklistDTO::getPatientId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, PatientDTO> patients = lookupService.patients(patientIds);
        Set<Long> accountIds = patients.values().stream().map(PatientDTO::getAccountId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, AccountBriefDTO> accounts = lookupService.accounts(accountIds);
        LocalDateTime now = LocalDateTime.now();
        List<BlacklistRowVO> rows = new ArrayList<>();
        for (BlacklistDTO item : records) {
            BlacklistRowVO row = new BlacklistRowVO();
            row.setId(item.getId());
            row.setPatientId(item.getPatientId());
            row.setViolationCount(item.getViolationCount());
            row.setReason(item.getReason());
            row.setStartAt(item.getStartAt());
            row.setEndAt(item.getEndAt());
            row.setStatus(item.getStatus());
            row.setOperatorId(item.getOperatorId());
            row.setReleaseAt(item.getReleaseAt());
            row.setReleaseReason(item.getReleaseReason());
            row.setCreatedAt(item.getCreatedAt());
            row.setActive(isActive(item, now));
            PatientDTO patient = patients.get(item.getPatientId());
            if (patient != null) {
                row.setPatientName(patient.getRealName());
                AccountBriefDTO account = accounts.get(patient.getAccountId());
                if (account != null) {
                    row.setPhone(account.getPhone());
                    row.setNickname(account.getNickname());
                }
            }
            rows.add(row);
        }
        return rows;
    }

    private List<ViolationRowVO> toViolationRows(List<ViolationRecordDTO> records) {
        Set<Long> patientIds = records.stream().map(ViolationRecordDTO::getPatientId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, PatientDTO> patients = lookupService.patients(patientIds);
        Set<Long> accountIds = patients.values().stream().map(PatientDTO::getAccountId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, AccountBriefDTO> accounts = lookupService.accounts(accountIds);
        Map<Long, String> hospitalNames = lookupService.hospitalNames(records.stream()
                .map(ViolationRecordDTO::getHospitalId).filter(Objects::nonNull)
                .collect(Collectors.toSet()));
        Map<Long, String> personNames = lookupService.visitPersonNames(records.stream()
                .map(ViolationRecordDTO::getVisitPersonId).filter(Objects::nonNull)
                .collect(Collectors.toSet()));
        List<ViolationRowVO> rows = new ArrayList<>();
        for (ViolationRecordDTO item : records) {
            ViolationRowVO row = new ViolationRowVO();
            row.setId(item.getId());
            row.setAppointmentId(item.getAppointmentId());
            row.setAppointmentNo(item.getAppointmentNo());
            row.setPatientId(item.getPatientId());
            row.setVisitPersonId(item.getVisitPersonId());
            row.setVisitPersonName(personNames.get(item.getVisitPersonId()));
            row.setHospitalId(item.getHospitalId());
            row.setHospitalName(hospitalNames.get(item.getHospitalId()));
            row.setViolationDate(item.getViolationDate());
            row.setStatus(item.getStatus());
            row.setRevokeReason(item.getRevokeReason());
            row.setRemark(item.getRemark());
            row.setCreatedAt(item.getCreatedAt());
            PatientDTO patient = patients.get(item.getPatientId());
            if (patient != null) {
                row.setPatientName(patient.getRealName());
                AccountBriefDTO account = accounts.get(patient.getAccountId());
                if (account != null) {
                    row.setPhone(account.getPhone());
                    row.setNickname(account.getNickname());
                }
            }
            rows.add(row);
        }
        return rows;
    }

    private boolean isActive(BlacklistDTO item, LocalDateTime now) {
        return Objects.equals(item.getStatus(), 1)
                && item.getEndAt() != null
                && item.getEndAt().isAfter(now)
                && (item.getStartAt() == null || !item.getStartAt().isAfter(now));
    }

    private boolean contains(String value, String keyword) {
        return value != null && value.toLowerCase().contains(keyword);
    }

    private <T> PageResult<T> slice(List<T> rows, long current, long size) {
        long total = rows.size();
        int from = (int) Math.min((current - 1) * size, total);
        int to = (int) Math.min(from + size, total);
        return PageResult.of(new ArrayList<>(rows.subList(from, to)), total, current, size);
    }
}
