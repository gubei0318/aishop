package com.aishop.common;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Component
@ConditionalOnProperty(name = "aishop.cache.type", havingValue = "memory")
public class InMemoryCacheStore implements CacheStore {
    private record Entry(String value, long expiresAtMs) {
        boolean isExpired(long now) { return now >= expiresAtMs; }
    }

    private final Map<String, Entry> store = new ConcurrentHashMap<>();
    private final Map<String, AtomicLong> counters = new ConcurrentHashMap<>();
    private final Map<String, Long> counterExpiry = new ConcurrentHashMap<>();

    @Override
    public void set(String key, String value, Duration ttl) {
        store.put(key, new Entry(value, System.currentTimeMillis() + ttl.toMillis()));
    }

    @Override
    public String get(String key) {
        Entry e = store.get(key);
        if (e == null) return null;
        if (e.isExpired(System.currentTimeMillis())) {
            store.remove(key, e);
            return null;
        }
        return e.value();
    }

    @Override
    public String getAndDelete(String key) {
        Entry e = store.remove(key);
        if (e == null || e.isExpired(System.currentTimeMillis())) return null;
        return e.value();
    }

    @Override
    public void delete(String key) {
        store.remove(key);
        counters.remove(key);
        counterExpiry.remove(key);
    }

    @Override
    public synchronized long incrementWithExpire(String key, Duration ttl) {
        long now = System.currentTimeMillis();
        Long exp = counterExpiry.get(key);
        if (exp == null || now >= exp) {
            counterExpiry.put(key, now + ttl.toMillis());
            AtomicLong c = new AtomicLong(1);
            counters.put(key, c);
            return 1;
        }
        return counters.computeIfAbsent(key, k -> new AtomicLong(0)).incrementAndGet();
    }

    @Override
    public synchronized boolean setIfAbsent(String key, String value, Duration ttl) {
        if (get(key) != null) return false;
        set(key, value, ttl);
        return true;
    }
}
