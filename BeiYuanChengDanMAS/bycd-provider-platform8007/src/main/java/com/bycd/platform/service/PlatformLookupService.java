package com.bycd.platform.service;

import com.bycd.apis.AuthPlatformFeignApi;
import com.bycd.apis.HospitalQueryFeignApi;
import com.bycd.apis.UserInternalFeignApi;
import com.bycd.apis.UserPlatformFeignApi;
import com.bycd.dto.AccountBriefDTO;
import com.bycd.dto.HospitalDTO;
import com.bycd.dto.PatientDTO;
import com.bycd.dto.VisitPersonDTO;
import com.bycd.util.ResultDataUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Slf4j
@Component
@RequiredArgsConstructor
public class PlatformLookupService {

    private static final int BATCH_SIZE = 200;

    private final UserPlatformFeignApi userPlatformFeignApi;
    private final AuthPlatformFeignApi authPlatformFeignApi;
    private final UserInternalFeignApi userInternalFeignApi;
    private final HospitalQueryFeignApi hospitalQueryFeignApi;

    public Map<Long, PatientDTO> patients(Collection<Long> ids) {
        List<Long> validIds = normalize(ids);
        Map<Long, PatientDTO> result = new HashMap<>();
        for (List<Long> chunk : chunks(validIds)) {
            try {
                List<PatientDTO> list = ResultDataUtils.getData(
                        userPlatformFeignApi.listPatients(chunk));
                if (list != null) {
                    list.forEach(item -> result.put(item.getId(), item));
                }
            } catch (Exception e) {
                log.warn("批量查询实名信息失败：{}", e.getMessage());
            }
        }
        return result;
    }

    public Map<Long, AccountBriefDTO> accounts(Collection<Long> ids) {
        List<Long> validIds = normalize(ids);
        Map<Long, AccountBriefDTO> result = new HashMap<>();
        for (List<Long> chunk : chunks(validIds)) {
            try {
                List<AccountBriefDTO> list = ResultDataUtils.getData(
                        authPlatformFeignApi.listAccounts(chunk));
                if (list != null) {
                    list.forEach(item -> result.put(item.getId(), item));
                }
            } catch (Exception e) {
                log.warn("批量查询账号信息失败：{}", e.getMessage());
            }
        }
        return result;
    }

    public Map<Long, String> hospitalNames(Collection<Long> ids) {
        List<Long> validIds = normalize(ids);
        Map<Long, String> result = new HashMap<>();
        for (List<Long> chunk : chunks(validIds)) {
            try {
                List<HospitalDTO> list = ResultDataUtils.getData(
                        hospitalQueryFeignApi.listHospitals(chunk));
                if (list != null) {
                    list.forEach(item -> result.put(item.getId(), item.getName()));
                }
            } catch (Exception e) {
                log.warn("批量查询医院信息失败：{}", e.getMessage());
            }
        }
        return result;
    }

    public Map<Long, String> visitPersonNames(Collection<Long> ids) {
        List<Long> validIds = normalize(ids);
        Map<Long, String> result = new HashMap<>();
        for (List<Long> chunk : chunks(validIds)) {
            try {
                List<VisitPersonDTO> list = ResultDataUtils.getData(
                        userInternalFeignApi.listVisitPersons(chunk));
                if (list != null) {
                    list.forEach(item -> result.put(item.getId(), item.getPersonName()));
                }
            } catch (Exception e) {
                log.warn("批量查询就诊人信息失败：{}", e.getMessage());
            }
        }
        return result;
    }

    private List<Long> normalize(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyList();
        }
        return ids.stream().filter(Objects::nonNull).distinct().toList();
    }

    private List<List<Long>> chunks(List<Long> ids) {
        List<List<Long>> result = new ArrayList<>();
        for (int i = 0; i < ids.size(); i += BATCH_SIZE) {
            result.add(ids.subList(i, Math.min(i + BATCH_SIZE, ids.size())));
        }
        return result;
    }
}
