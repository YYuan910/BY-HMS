package com.bycd.auth.config;

import cn.dev33.satoken.dao.SaTokenDao;
import cn.dev33.satoken.dao.SaTokenDaoForRedisTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.util.concurrent.TimeUnit;

/**
 * 覆盖 SaTokenDao 的 update，避免续期时丢 TTL。
 *
 * <p>SaTokenDaoForRedisTemplate 默认 update 不带过期时间，
 * 续期后 token 会变成永不过期，导致 active-timeout 失效。</p>
 *
 * <p>升级 Sa-Token 后重新验证，官方修复后删除本类。</p>
 */
@Configuration
public class SaTokenConfig {

    @Bean
    @Primary
    public SaTokenDao saTokenDao() {
        return new SaTokenDaoForRedisTemplate() {
            @Override
            public void update(String key, String value) {
                String finalKey = wrapKey(key);
                Long expireMs = stringRedisTemplate.getExpire(finalKey, TimeUnit.MILLISECONDS);

                // -2 不存在；-1 无过期时间。两种情况都不更新，避免写成永不过期
                if (expireMs == null || expireMs < 0) {
                    return;
                }
                // 保留剩余 TTL 写回
                stringRedisTemplate.opsForValue()
                        .set(finalKey, value, expireMs, TimeUnit.MILLISECONDS);
            }
        };
    }
}