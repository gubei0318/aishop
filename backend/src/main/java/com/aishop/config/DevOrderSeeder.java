package com.aishop.config;

import com.aishop.module.catalog.entity.BizProduct;
import com.aishop.module.catalog.entity.BizProductSku;
import com.aishop.module.catalog.mapper.BizProductMapper;
import com.aishop.module.catalog.mapper.BizProductSkuMapper;
import com.aishop.module.order.entity.BizOrder;
import com.aishop.module.order.mapper.BizOrderMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Component
@Profile({"dev", "local"})
@Order(20)
public class DevOrderSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DevOrderSeeder.class);

    private final BizOrderMapper orderMapper;
    private final BizProductMapper productMapper;
    private final BizProductSkuMapper skuMapper;

    public DevOrderSeeder(BizOrderMapper orderMapper, BizProductMapper productMapper, BizProductSkuMapper skuMapper) {
        this.orderMapper = orderMapper;
        this.productMapper = productMapper;
        this.skuMapper = skuMapper;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (orderMapper.selectCount(null) > 0) return;

        // {productId, skuId, qty, daysAgo, hour, phone, status}
        List<Object[]> seeds = List.of(
                new Object[]{1L, 1L, 3, 6, 10, "13800101001", "DELIVERED"},
                new Object[]{8L, 9L, 2, 6, 15, "13800101002", "DELIVERED"},
                new Object[]{4L, 4L, 5, 5, 11, "13800101003", "DELIVERED"},
                new Object[]{15L, 16L, 4, 5, 19, "13800101004", "DELIVERED"},
                new Object[]{6L, 6L, 1, 4, 9, "13800101005", "DELIVERED"},
                new Object[]{7L, 8L, 6, 4, 14, "13800101006", "DELIVERED"},
                new Object[]{18L, 19L, 4, 4, 20, "13800101007", "DELIVERED"},
                new Object[]{2L, 2L, 2, 3, 10, "13800101008", "DELIVERED"},
                new Object[]{11L, 12L, 2, 3, 16, "13800101009", "DELIVERED"},
                new Object[]{9L, 10L, 3, 3, 21, "13800101010", "DELIVERED"},
                new Object[]{5L, 5L, 1, 2, 11, "13800101011", "DELIVERED"},
                new Object[]{10L, 11L, 2, 2, 17, "13800101012", "DELIVERED"},
                new Object[]{17L, 18L, 3, 2, 22, "13800101013", "PENDING_PAY"},
                new Object[]{3L, 3L, 1, 1, 10, "13800101014", "DELIVERED"},
                new Object[]{8L, 9L, 3, 1, 14, "13800101015", "DELIVERED"},
                new Object[]{15L, 16L, 5, 1, 18, "13800101016", "DELIVERED"},
                new Object[]{13L, 14L, 2, 0, 9, "13800101017", "DELIVERED"},
                new Object[]{6L, 6L, 2, 0, 11, "13800101018", "DELIVERED"},
                new Object[]{1L, 1L, 2, 0, 13, "13800101019", "DELIVERED"},
                new Object[]{16L, 17L, 3, 0, 15, "13800101020", "DELIVERED"},
                new Object[]{12L, 13L, 1, 0, 16, "13800101021", "EXPIRED"}
        );

        int idx = 1;
        for (Object[] row : seeds) {
            Long pid = (Long) row[0];
            Long sid = (Long) row[1];
            int qty = (int) row[2];
            int daysAgo = (int) row[3];
            int hour = (int) row[4];
            String phone = (String) row[5];
            String status = (String) row[6];

            BizProduct p = productMapper.selectById(pid);
            BizProductSku s = skuMapper.selectById(sid);
            if (p == null || s == null) continue;

            LocalDateTime ts = LocalDateTime.now().minusDays(daysAgo).withHour(Math.min(hour, 22)).withMinute(idx * 2 % 55).withSecond(10);
            if (ts.isAfter(LocalDateTime.now())) ts = LocalDateTime.now().minusMinutes(5 + idx);

            BizOrder o = new BizOrder();
            o.setOrderNo(String.format("261222000000%06d", idx++));
            o.setProductId(pid);
            o.setSkuId(sid);
            o.setProductTitle(p.getTitle());
            o.setSkuName(s.getSkuName());
            o.setUnitPrice(s.getPrice());
            o.setQuantity(qty);
            o.setTotalAmount(s.getPrice().multiply(BigDecimal.valueOf(qty)));
            o.setContactPhone(phone);
            o.setConsentAccepted(1);
            o.setConsentTime(ts);
            o.setPayChannel("WECHAT_NATIVE");
            o.setStatus(status);
            o.setExpireTime(ts.plusMinutes(15));
            o.setCreateTime(ts);
            o.setUpdateTime(ts);
            if ("DELIVERED".equals(status)) {
                o.setTransactionId("DEMO_TX_" + o.getOrderNo());
                o.setPayTime(ts.plusSeconds(30));
                o.setDeliverTime(ts.plusSeconds(32));
            }
            orderMapper.insert(o);
        }
        log.info("已初始化 {} 条演示订单用于管理后台销售数据可视化", idx - 1);
    }
}
