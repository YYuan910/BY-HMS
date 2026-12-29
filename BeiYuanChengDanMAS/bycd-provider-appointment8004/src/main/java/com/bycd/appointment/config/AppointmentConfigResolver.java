package com.bycd.appointment.config;

import com.bycd.apis.PlatformConfigFeignApi;
import com.bycd.result.ResultData;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class AppointmentConfigResolver {

    private static final long CACHE_TTL_MS = 30_000L;

    private final PlatformConfigFeignApi platformConfigFeignApi;
    private final AppointmentProperties properties;
    private final Map<String, CacheValue> cache = new ConcurrentHashMap<>();

    public int noShowThreshold() {
        return getInt("violation.threshold", properties.getNoShowThreshold());
    }

    public int violationWindowDays() {
        return properties.getViolationWindowDays();
    }

    public int blacklistDays() {
        int months = getInt("blacklist.months", -1);
        if (months > 0) {
            return months * 30;
        }
        return properties.getBlacklistDays();
    }

    public int cancelDeadlineHours() {
        return getInt("cancel.deadline_hours", properties.getCancelDeadlineHours());
    }

    public int sameHospitalLimit() {
        return getInt("appointment.same_hospital_limit", properties.getSameHospitalLimit());
    }

    private int getInt(String key, int fallback) {
        String value = getValue(key);
        if (!StringUtils.hasText(value)) {
            return fallback;
        }
        try {
            int parsed = Integer.parseInt(value.trim());
            return parsed > 0 ? parsed : fallback;
        } catch (NumberFormatException e) {
            log.warn("系统参数 {} 的值 {} 不是整数，使用默认值 {}", key, value, fallback);
            return fallback;
        }
    }

    private String getValue(String key) {
        long now = System.currentTimeMillis();
        CacheValue cached = cache.get(key);
        if (cached != null && cached.expireAt > now) {
            return cached.value;
        }
        String value = null;
        try {
            ResultData<String> result = platformConfigFeignApi.getValue(key);
            if (result != null && result.isSuccess()) {
                value = result.getData();
            }
        } catch (Exception e) {
            log.warn("读取平台系统参数 {} 失败，使用本地默认值：{}", key, e.getMessage());
        }
        cache.put(key, new CacheValue(value, now + CACHE_TTL_MS));
        return value;
    }

    private static class CacheValue {
        private final String value;
        private final long expireAt;

        private CacheValue(String value, long expireAt) {
            this.value = value;
            this.expireAt = expireAt;
        }
    }
}
