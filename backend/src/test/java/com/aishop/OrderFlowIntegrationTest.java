package com.aishop;

import com.aishop.common.BusinessException;
import com.aishop.common.ErrorCode;
import com.aishop.module.inventory.CardInventoryService;
import com.aishop.module.inventory.entity.BizCardInventory;
import com.aishop.module.inventory.mapper.BizCardInventoryMapper;
import com.aishop.module.order.MockPaymentGateway;
import com.aishop.module.order.OrderService;
import com.aishop.module.order.entity.BizOrder;
import com.aishop.module.order.entity.BizOrderDelivery;
import com.aishop.module.order.mapper.BizOrderDeliveryMapper;
import com.aishop.module.order.mapper.BizOrderMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class OrderFlowIntegrationTest {
    @Autowired private OrderService orderService;
    @Autowired private CardInventoryService cardService;
    @Autowired private BizCardInventoryMapper cardMapper;
    @Autowired private BizOrderMapper orderMapper;
    @Autowired private BizOrderDeliveryMapper deliveryMapper;
    @Autowired private MockPaymentGateway mockGateway;

    private void resetSkuCards(Long skuId, int count) {
        cardMapper.delete(new LambdaQueryWrapper<BizCardInventory>().eq(BizCardInventory::getSkuId, skuId));
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= count; i++) {
            sb.append("TEST-SKU").append(skuId).append("-").append(System.nanoTime()).append("-").append(i).append("\n");
        }
        cardService.batchImport(skuId, sb.toString(), "test");
    }

    @Test
    @DisplayName("REQ-ORD-005: 20 线程并发抢 3 张卡密零超卖")
    void concurrentPurchaseZeroOversell() throws Exception {
        Long skuId = 18L;
        resetSkuCards(skuId, 3);

        ExecutorService pool = Executors.newFixedThreadPool(20);
        CountDownLatch ready = new CountDownLatch(20);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger ok = new AtomicInteger();
        AtomicInteger outOfStock = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < 20; i++) {
            final int idx = i;
            futures.add(pool.submit(() -> {
                ready.countDown();
                try {
                    go.await();
                    orderService.createOrder(skuId, 1, String.format("1390000%04d", idx), true, null, "10.0.0." + idx, null);
                    ok.incrementAndGet();
                } catch (BusinessException e) {
                    if (e.getCode() == ErrorCode.STOCK_INSUFFICIENT.getCode()) {
                        outOfStock.incrementAndGet();
                    }
                } catch (Exception ignored) {}
            }));
        }
        ready.await();
        go.countDown();
        for (Future<?> f : futures) f.get(15, TimeUnit.SECONDS);
        pool.shutdownNow();

        assertThat(ok.get()).isEqualTo(3);
        assertThat(outOfStock.get()).isEqualTo(17);

        List<BizCardInventory> locked = cardMapper.selectList(new LambdaQueryWrapper<BizCardInventory>()
                .eq(BizCardInventory::getSkuId, skuId).eq(BizCardInventory::getStatus, "LOCKED"));
        assertThat(locked).hasSize(3);
        Set<Long> distinctOrders = locked.stream().map(BizCardInventory::getLockedOrderId).collect(Collectors.toSet());
        assertThat(distinctOrders).hasSize(3);
    }

    @Test
    @DisplayName("REQ-ORD-007: 重复回调幂等发卡一次 & 金额不匹配拒发")
    void paymentCallbackIdempotencyAndAmountCheck() {
        Long skuId = 17L;
        resetSkuCards(skuId, 5);

        OrderService.CreateOrderVO order = orderService.createOrder(skuId, 1, "13811112222", true, null, "127.0.0.10", null);
        int expectedFen = order.totalAmount().movePointRight(2).intValueExact();
        String ts = String.valueOf(System.currentTimeMillis() / 1000);

        // Wrong amount
        String badSig = mockGateway.signMock(order.orderNo(), "BADTX001", 1, ts);
        assertThat(orderService.handlePaymentCallback("WECHAT_NATIVE", order.orderNo(), "BADTX001", 1, ts, badSig)).isFalse();
        assertThat(deliveryMapper.selectCount(new LambdaQueryWrapper<BizOrderDelivery>()
                .eq(BizOrderDelivery::getOrderNo, order.orderNo()))).isZero();

        // Duplicate valid callbacks
        String tx = "IDEMTX001";
        String goodSig = mockGateway.signMock(order.orderNo(), tx, expectedFen, ts);
        assertThat(orderService.handlePaymentCallback("WECHAT_NATIVE", order.orderNo(), tx, expectedFen, ts, goodSig)).isTrue();
        assertThat(orderService.handlePaymentCallback("WECHAT_NATIVE", order.orderNo(), tx, expectedFen, ts, goodSig)).isTrue();
        assertThat(orderService.handlePaymentCallback("WECHAT_NATIVE", order.orderNo(), tx, expectedFen, ts, goodSig)).isTrue();

        assertThat(deliveryMapper.selectCount(new LambdaQueryWrapper<BizOrderDelivery>()
                .eq(BizOrderDelivery::getOrderNo, order.orderNo()))).isEqualTo(1L);
    }

    @Test
    @DisplayName("REQ-ORD-008/009: 超时关单释放卡密 & 延迟支付库存为零转人工处理")
    void expireReleaseAndDelayedCallbackFallback() {
        Long skuId = 19L;
        resetSkuCards(skuId, 1);

        OrderService.CreateOrderVO vo = orderService.createOrder(skuId, 1, "13833334444", true, null, "127.0.0.11", null);
        BizOrder o = orderMapper.selectOne(new LambdaQueryWrapper<BizOrder>().eq(BizOrder::getOrderNo, vo.orderNo()));
        o.setExpireTime(LocalDateTime.now().minusMinutes(5));
        orderMapper.updateById(o);

        int closed = orderService.expireOverdueOrders();
        assertThat(closed).isGreaterThanOrEqualTo(1);
        assertThat(cardMapper.countAvailableBySku(skuId)).isEqualTo(1);

        // Drain the card so delayed callback hits zero stock
        cardMapper.delete(new LambdaQueryWrapper<BizCardInventory>().eq(BizCardInventory::getSkuId, skuId));

        int expectedFen = vo.totalAmount().movePointRight(2).intValueExact();
        String ts = String.valueOf(System.currentTimeMillis() / 1000);
        String tx = "DELAYTX001";
        String sig = mockGateway.signMock(vo.orderNo(), tx, expectedFen, ts);
        assertThat(orderService.handlePaymentCallback("WECHAT_NATIVE", vo.orderNo(), tx, expectedFen, ts, sig)).isTrue();

        BizOrder updated = orderMapper.selectOne(new LambdaQueryWrapper<BizOrder>().eq(BizOrder::getOrderNo, vo.orderNo()));
        assertThat(updated.getStatus()).isEqualTo("PAID_NEED_MANUAL");
    }

    @Test
    @DisplayName("REQ-ADM-002: 卡密批导去重 & 禁止作废已售卡密")
    void cardImportDedupAndInvalidateGuard() {
        Long skuId = 16L;
        resetSkuCards(skuId, 1);
        CardInventoryService.ImportResult r = cardService.batchImport(skuId, "DUP-CARD-1\n\nDUP-CARD-1\nNEW-CARD-2", "test");
        assertThat(r.importedCount()).isEqualTo(2);
        assertThat(r.skippedDuplicateCount()).isEqualTo(1);

        BizCardInventory one = cardMapper.selectList(new LambdaQueryWrapper<BizCardInventory>()
                .eq(BizCardInventory::getSkuId, skuId)).get(0);
        one.setStatus("SOLD");
        cardMapper.updateById(one);

        try {
            cardService.invalidateCard(one.getId());
            throw new AssertionError("Should reject invalidating SOLD card");
        } catch (BusinessException e) {
            assertThat(e.getCode()).isEqualTo(ErrorCode.CARD_NOT_INVALIDATABLE.getCode());
        }
    }
}
