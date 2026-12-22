package com.aishop.module.order;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OrderExpireScheduler {
    private static final Logger log = LoggerFactory.getLogger(OrderExpireScheduler.class);
    private final OrderService orderService;

    public OrderExpireScheduler(OrderService orderService) {
        this.orderService = orderService;
    }

    @Scheduled(fixedDelayString = "${aishop.order.expire-scan-delay-ms:60000}")
    public void scanAndExpire() {
        int count = orderService.expireOverdueOrders();
        if (count > 0) {
            log.info("定时关单已释放超时订单数={}", count);
        }
    }
}
