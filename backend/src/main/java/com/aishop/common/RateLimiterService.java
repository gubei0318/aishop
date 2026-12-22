package com.aishop.common;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class RateLimiterService {
    private final CacheStore cacheStore;

    public RateLimiterService(CacheStore cacheStore) {
        this.cacheStore = cacheStore;
    }

    public void checkLimit(String key, long maxRequests, Duration window) {
        long count = cacheStore.incrementWithExpire("rl:" + key, window);
        if (count > maxRequests) {
            throw new BusinessException(ErrorCode.RATE_LIMITED, ErrorCode.RATE_LIMITED.getMsg(), HttpStatus.TOO_MANY_REQUESTS.value());
        }
    }
}
