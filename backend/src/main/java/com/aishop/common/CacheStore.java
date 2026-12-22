package com.aishop.common;

import java.time.Duration;

public interface CacheStore {
    void set(String key, String value, Duration ttl);
    String get(String key);
    String getAndDelete(String key);
    void delete(String key);
    long incrementWithExpire(String key, Duration ttl);
    boolean setIfAbsent(String key, String value, Duration ttl);
}
