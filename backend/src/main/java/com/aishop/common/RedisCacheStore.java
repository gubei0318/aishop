package com.aishop.common;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@ConditionalOnProperty(name = "aishop.cache.type", havingValue = "redis", matchIfMissing = true)
public class RedisCacheStore implements CacheStore {
    private final StringRedisTemplate redis;

    public RedisCacheStore(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public void set(String key, String value, Duration ttl) {
        redis.opsForValue().set(key, value, ttl);
    }

    @Override
    public String get(String key) {
        return redis.opsForValue().get(key);
    }

    @Override
    public String getAndDelete(String key) {
        return redis.opsForValue().getAndDelete(key);
    }

    @Override
    public void delete(String key) {
        redis.delete(key);
    }

    @Override
    public long incrementWithExpire(String key, Duration ttl) {
        Long val = redis.opsForValue().increment(key);
        if (val != null && val == 1L) {
            redis.expire(key, ttl);
        }
        return val == null ? 0L : val;
    }

    @Override
    public boolean setIfAbsent(String key, String value, Duration ttl) {
        Boolean ok = redis.opsForValue().setIfAbsent(key, value, ttl);
        return Boolean.TRUE.equals(ok);
    }
}
