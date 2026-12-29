package com.bycd.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.script.DefaultRedisScript;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/11 15:10
 * @Description: Redis 限流 Lua 脚本。
 */
@Configuration
public class RateLimitConfig {

    // 固定窗口计数：第一次写入时设置过期时间，返回当前窗口计数。
    @Bean
    public DefaultRedisScript<Long> rateLimitScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptText("""
                local current = redis.call('INCR', KEYS[1])
                if current == 1 then
                    redis.call('EXPIRE', KEYS[1], ARGV[1])
                end
                return current
                """);
        script.setResultType(Long.class);
        return script;
    }
}
