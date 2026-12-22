package com.aishop.module.order;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class OrderNoGenerator {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyMMddHHmmss");
    private final AtomicInteger seq = new AtomicInteger(0);
    private final SecureRandom random = new SecureRandom();

    public String nextOrderNo() {
        String ts = LocalDateTime.now().format(FMT);
        int s = Math.floorMod(seq.getAndIncrement(), 1000);
        int r = random.nextInt(1000);
        return ts + String.format("%03d%03d", s, r);
    }
}
