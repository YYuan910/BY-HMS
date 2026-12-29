package com.bycd.hospital.support;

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
public class HospitalConfigResolver {

    private static final long CACHE_TTL_MS = 30_000L;

    private final PlatformConfigFeignApi platformConfigFeignApi;
    private final Map<String, CacheValue> cache = new ConcurrentHashMap<>();

    public int appointDays(int fallback) {
        String value = getValue("appointment.days");
        if (!StringUtils.hasText(value)) {
            return fallback;
        }
        try {
            int parsed = Integer.parseInt(value.trim());
            int maxDays = 30;
            if (parsed < 1) {
                return fallback;
            }
            return Math.min(parsed, maxDays);
        } catch (NumberFormatException e) {
            log.warn("系统参数 appointment.days 的值 {} 不是整数，使用默认值 {}", value, fallback);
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
