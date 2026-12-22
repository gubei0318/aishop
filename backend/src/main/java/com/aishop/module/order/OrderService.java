package com.aishop.module.order;

import com.aishop.common.*;
import com.aishop.module.auth.CaptchaService;
import com.aishop.module.catalog.entity.BizDealTicker;
import com.aishop.module.catalog.entity.BizProduct;
import com.aishop.module.catalog.entity.BizProductSku;
import com.aishop.module.catalog.mapper.BizDealTickerMapper;
import com.aishop.module.catalog.mapper.BizProductMapper;
import com.aishop.module.catalog.mapper.BizProductSkuMapper;
import com.aishop.module.inventory.CardCryptoService;
import com.aishop.module.inventory.entity.BizCardInventory;
import com.aishop.module.inventory.mapper.BizCardInventoryMapper;
import com.aishop.module.order.entity.BizOrder;
import com.aishop.module.order.entity.BizOrderDelivery;
import com.aishop.module.order.entity.LogPaymentCallback;
import com.aishop.module.order.mapper.BizOrderDeliveryMapper;
import com.aishop.module.order.mapper.BizOrderMapper;
import com.aishop.module.order.mapper.LogPaymentCallbackMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class OrderService {
    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final BizOrderMapper orderMapper;
    private final BizOrderDeliveryMapper deliveryMapper;
    private final LogPaymentCallbackMapper callbackMapper;
    private final BizProductMapper productMapper;
    private final BizProductSkuMapper skuMapper;
    private final BizCardInventoryMapper cardMapper;
    private final BizDealTickerMapper tickerMapper;
    private final CardCryptoService cryptoService;
    private final OrderNoGenerator orderNoGenerator;
    private final PaymentGateway paymentGateway;
    private final CaptchaService captchaService;
    private final CacheStore cacheStore;
    private final RateLimiterService rateLimiter;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transactionTemplate;
    private final int expireMinutes;

    public OrderService(BizOrderMapper orderMapper,
                        BizOrderDeliveryMapper deliveryMapper,
                        LogPaymentCallbackMapper callbackMapper,
                        BizProductMapper productMapper,
                        BizProductSkuMapper skuMapper,
                        BizCardInventoryMapper cardMapper,
                        BizDealTickerMapper tickerMapper,
                        CardCryptoService cryptoService,
                        OrderNoGenerator orderNoGenerator,
                        PaymentGateway paymentGateway,
                        CaptchaService captchaService,
                        CacheStore cacheStore,
                        RateLimiterService rateLimiter,
                        ObjectMapper objectMapper,
                        TransactionTemplate transactionTemplate,
                        @Value("${aishop.order.expire-minutes:15}") int expireMinutes) {
        this.orderMapper = orderMapper;
        this.deliveryMapper = deliveryMapper;
        this.callbackMapper = callbackMapper;
        this.productMapper = productMapper;
        this.skuMapper = skuMapper;
        this.cardMapper = cardMapper;
        this.tickerMapper = tickerMapper;
        this.cryptoService = cryptoService;
        this.orderNoGenerator = orderNoGenerator;
        this.paymentGateway = paymentGateway;
        this.captchaService = captchaService;
        this.cacheStore = cacheStore;
        this.rateLimiter = rateLimiter;
        this.objectMapper = objectMapper;
        this.transactionTemplate = transactionTemplate;
        this.expireMinutes = expireMinutes;
    }

    public record CreateOrderVO(String orderNo, BigDecimal totalAmount, String status, String payCodeUrl,
                                String payType, LocalDateTime expireTime, String pollToken, boolean mockPayEnabled) {}
    public record OrderStatusVO(String orderNo, String status, BigDecimal totalAmount, String productTitle,
                                String skuName, int quantity, LocalDateTime expireTime, List<String> maskedCards) {}
    public record OrderLookupItemVO(String orderNo, String productTitle, String skuName, int quantity,
                                    BigDecimal totalAmount, String status, String maskedPhone,
                                    List<String> maskedCards, LocalDateTime createTime) {}
    public record OrderLookupVO(String lookupToken, List<OrderLookupItemVO> records) {}
    public record RevealVO(String orderNo, String productTitle, String skuName, List<String> cards) {}

    @Transactional(rollbackFor = Exception.class)
    public CreateOrderVO createOrder(Long skuId, int quantity, String phone, boolean consentAccepted,
                                     Long memberId, String clientIp, String idempotencyKey) {
        if (!consentAccepted) {
            throw new BusinessException(ErrorCode.CONSENT_REQUIRED);
        }
        if (phone == null || !phone.matches("^1[3-9]\\d{9}$")) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请输入正确的 11 位手机号", 400);
        }
        rateLimiter.checkLimit("order:ip:" + clientIp, 5, Duration.ofMinutes(1));
        rateLimiter.checkLimit("order:phone:" + phone, 5, Duration.ofMinutes(1));

        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            String idemCacheKey = "idem:order:" + idempotencyKey.trim();
            String existingOrderNo = cacheStore.get(idemCacheKey);
            if (existingOrderNo != null) {
                BizOrder existing = orderMapper.selectOne(new LambdaQueryWrapper<BizOrder>()
                        .eq(BizOrder::getOrderNo, existingOrderNo));
                if (existing != null) {
                    String pollToken = issuePollToken(existing.getOrderNo());
                    return new CreateOrderVO(existing.getOrderNo(), existing.getTotalAmount(), existing.getStatus(),
                            existing.getPayCodeUrl(), inferPayType(existing.getPayCodeUrl()),
                            existing.getExpireTime(), pollToken, paymentGateway.isMock());
                }
            }
        }

        BizProductSku sku = skuMapper.selectById(skuId);
        if (sku == null || !Integer.valueOf(1).equals(sku.getStatus())) {
            throw new BusinessException(ErrorCode.SKU_UNAVAILABLE);
        }
        BizProduct product = productMapper.selectById(sku.getProductId());
        if (product == null || !Integer.valueOf(1).equals(product.getStatus())) {
            throw new BusinessException(ErrorCode.PRODUCT_UNAVAILABLE);
        }
        int maxPer = sku.getMaxPerOrder() == null ? 10 : sku.getMaxPerOrder();
        if (quantity < 1 || quantity > maxPer) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "购买数量需在 1-" + maxPer + " 之间", 400);
        }

        // Atomic server-side price calculation (never trusts client price)
        BigDecimal totalAmount = sku.getPrice().multiply(BigDecimal.valueOf(quantity));
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expireTime = now.plusMinutes(expireMinutes);

        // Lock available cards inside transaction
        List<BizCardInventory> locked = cardMapper.lockAvailableCards(skuId, quantity);
        if (locked.size() < quantity) {
            throw new BusinessException(ErrorCode.STOCK_INSUFFICIENT);
        }

        BizOrder order = new BizOrder();
        order.setOrderNo(orderNoGenerator.nextOrderNo());
        order.setMemberId(memberId);
        order.setProductId(product.getId());
        order.setSkuId(sku.getId());
        order.setProductTitle(product.getTitle());
        order.setSkuName(sku.getSkuName());
        order.setUnitPrice(sku.getPrice());
        order.setQuantity(quantity);
        order.setTotalAmount(totalAmount);
        order.setContactPhone(phone);
        order.setConsentAccepted(1);
        order.setConsentTime(now);
        order.setPayChannel(paymentGateway.channelCode());
        order.setStatus("PENDING_PAY");
        order.setExpireTime(expireTime);
        order.setClientIp(clientIp);
        orderMapper.insert(order);

        for (BizCardInventory card : locked) {
            int updated = cardMapper.lockCard(card.getId(), order.getId(), expireTime);
            if (updated != 1) {
                throw new BusinessException(ErrorCode.STOCK_INSUFFICIENT);
            }
        }

        PaymentGateway.NativeOrderResult payRes = paymentGateway.createPaymentOrder(order);
        order.setPayCodeUrl(payRes.payInfo());
        orderMapper.updateById(order);

        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            cacheStore.set("idem:order:" + idempotencyKey.trim(), order.getOrderNo(), Duration.ofMinutes(10));
        }

        String pollToken = issuePollToken(order.getOrderNo());
        log.info("创建订单成功 orderNo={} skuId={} qty={} channel={} phone={}",
                order.getOrderNo(), skuId, quantity, paymentGateway.channelCode(), MaskUtils.maskPhone(phone));
        return new CreateOrderVO(order.getOrderNo(), totalAmount, order.getStatus(), payRes.payInfo(),
                payRes.payType(), expireTime, pollToken, paymentGateway.isMock());
    }

    public OrderStatusVO getOrderStatus(String orderNo, String pollToken, Long memberId) {
        BizOrder order = orderMapper.selectOne(new LambdaQueryWrapper<BizOrder>().eq(BizOrder::getOrderNo, orderNo));
        if (order == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "订单不存在", 404);
        }
        boolean allowed = (memberId != null && memberId.equals(order.getMemberId()))
                || (pollToken != null && orderNo.equals(cacheStore.get("poll:" + pollToken)));
        if (!allowed) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权查看该订单状态", 403);
        }

        // Active order query fallback for local dev/debugging without public callback URL (throttled per order)
        if ("PENDING_PAY".equals(order.getStatus()) && !paymentGateway.isMock()) {
            String throttleKey = "pay:query:throttle:" + orderNo;
            if (cacheStore.get(throttleKey) == null) {
                cacheStore.set(throttleKey, "1", Duration.ofSeconds(3));
                Optional<PaymentGateway.QueryOrderResult> queried = paymentGateway.queryOrder(order);
                if (queried.isPresent() && queried.get().paid()) {
                    PaymentGateway.QueryOrderResult qr = queried.get();
                    Boolean settled = transactionTemplate.execute(
                            status -> settleVerifiedPayment(paymentGateway.channelCode(), orderNo, qr.transactionId(), qr.amountFen()));
                    if (Boolean.TRUE.equals(settled)) {
                        BizOrder refreshed = orderMapper.selectOne(new LambdaQueryWrapper<BizOrder>().eq(BizOrder::getOrderNo, orderNo));
                        if (refreshed != null) {
                            order = refreshed;
                        }
                    }
                }
            }
        }

        List<String> masked = deliveryMapper.selectList(new LambdaQueryWrapper<BizOrderDelivery>()
                .eq(BizOrderDelivery::getOrderNo, orderNo)).stream()
                .map(BizOrderDelivery::getContentMask).toList();
        return new OrderStatusVO(order.getOrderNo(), order.getStatus(), order.getTotalAmount(),
                order.getProductTitle(), order.getSkuName(), order.getQuantity(), order.getExpireTime(), masked);
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean handlePaymentCallback(String channel, String orderNo, String transactionId,
                                         int amountFen, String timestamp, String signature) {
        if (!paymentGateway.verifySignature(orderNo, transactionId, amountFen, timestamp, signature)) {
            recordCallbackLog(channel, transactionId, orderNo, amountFen, "SIGN_FAIL", "ERROR", "签名校验失败");
            return false;
        }
        return settleVerifiedPayment(channel, orderNo, transactionId, amountFen);
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean handleShujieCallback(Map<String, String> params) {
        String orderNo = params == null ? null : params.get("out_trade_no");
        String tradeNo = params == null ? null : params.get("trade_no");
        if (tradeNo == null || tradeNo.isBlank()) {
            tradeNo = params == null ? null : params.get("api_trade_no");
        }
        String moneyStr = params == null ? null : params.get("money");
        int amountFen = -1;
        String channel = paymentGateway.isMock() ? "SHUJIE_ALIPAY" : paymentGateway.channelCode();
        if (moneyStr != null && !moneyStr.isBlank()) {
            try {
                amountFen = new BigDecimal(moneyStr.trim()).movePointRight(2).intValueExact();
            } catch (Exception ignored) {
                recordCallbackLog(channel, tradeNo, orderNo, -1, "AMOUNT_MISMATCH", "ERROR", "回调金额格式非法");
                return false;
            }
        }
        if (!paymentGateway.verifyCallbackParams(params)) {
            recordCallbackLog(channel, tradeNo, orderNo, amountFen, "SIGN_FAIL", "ERROR", "数捷PAY回调验签或状态校验失败");
            return false;
        }
        if (orderNo == null || orderNo.isBlank() || tradeNo == null || tradeNo.isBlank() || amountFen <= 0) {
            recordCallbackLog(channel, tradeNo, orderNo, amountFen, "PARAM_ERROR", "ERROR", "数捷PAY回调缺少必要字段");
            return false;
        }
        return settleVerifiedPayment(channel, orderNo.trim(), tradeNo.trim(), amountFen);
    }

    private boolean settleVerifiedPayment(String channel, String orderNo, String transactionId, int amountFen) {
        BizOrder order = orderMapper.selectOne(new LambdaQueryWrapper<BizOrder>().eq(BizOrder::getOrderNo, orderNo));
        if (order == null) {
            recordCallbackLog(channel, transactionId, orderNo, amountFen, "PASS", "ERROR", "订单不存在");
            return false;
        }

        int expectedFen = order.getTotalAmount().movePointRight(2).intValueExact();
        if (amountFen != expectedFen) {
            log.warn("支付金额不匹配 orderNo={} expectedFen={} actualFen={}", orderNo, expectedFen, amountFen);
            recordCallbackLog(channel, transactionId, orderNo, amountFen, "AMOUNT_MISMATCH", "ERROR",
                    "金额不匹配 expected=" + expectedFen);
            return false;
        }

        // Strict idempotency via unique key on log_payment_callback
        LogPaymentCallback cbLog = new LogPaymentCallback();
        cbLog.setChannel(channel);
        cbLog.setTransactionId(transactionId);
        cbLog.setOrderNo(orderNo);
        cbLog.setAmountFen(amountFen);
        cbLog.setVerifyStatus("PASS");
        cbLog.setProcessStatus("PROCESSED");
        cbLog.setRawDigest(cryptoService.sha256Hex(channel + "|" + transactionId + "|" + orderNo + "|" + amountFen));
        try {
            callbackMapper.insert(cbLog);
        } catch (DuplicateKeyException dup) {
            log.info("忽略重复支付回调 orderNo={} txId={}", orderNo, transactionId);
            return true;
        }

        if ("DELIVERED".equals(order.getStatus()) || "REFUNDED".equals(order.getStatus())) {
            return true;
        }

        LocalDateTime now = LocalDateTime.now();
        int casRows = orderMapper.casMarkPaid(orderNo, transactionId, now);
        if (casRows == 1) {
            List<BizCardInventory> lockedCards = cardMapper.selectList(new LambdaQueryWrapper<BizCardInventory>()
                    .eq(BizCardInventory::getLockedOrderId, order.getId())
                    .eq(BizCardInventory::getStatus, "LOCKED"));
            if (lockedCards.size() >= order.getQuantity()) {
                deliverCards(order, lockedCards.subList(0, order.getQuantity()), "AUTO", now);
                return true;
            }
            // Fallback: try re-locking if locked set missing
            List<BizCardInventory> relocked = cardMapper.lockAvailableCards(order.getSkuId(), order.getQuantity());
            if (relocked.size() >= order.getQuantity()) {
                deliverCards(order, relocked, "AUTO", now);
                return true;
            }
            order.setStatus("PAID_NEED_MANUAL");
            orderMapper.updateById(order);
            return true;
        }

        // Edge case: callback arrived AFTER timeout expired the order
        if ("EXPIRED".equals(order.getStatus())) {
            order.setTransactionId(transactionId);
            order.setPayTime(now);
            List<BizCardInventory> relocked = cardMapper.lockAvailableCards(order.getSkuId(), order.getQuantity());
            if (relocked.size() >= order.getQuantity()) {
                order.setStatus("PAID");
                orderMapper.updateById(order);
                deliverCards(order, relocked, "AUTO", now);
            } else {
                order.setStatus("PAID_NEED_MANUAL");
                orderMapper.updateById(order);
                log.warn("延迟支付回调库存不足，已标记人工处理 orderNo={}", orderNo);
            }
            return true;
        }
        return true;
    }

    private void deliverCards(BizOrder order, List<BizCardInventory> cards, String deliveryType, LocalDateTime now) {
        for (BizCardInventory card : cards) {
            cardMapper.markSold(card.getId(), order.getId(), now);
            BizOrderDelivery d = new BizOrderDelivery();
            d.setOrderId(order.getId());
            d.setOrderNo(order.getOrderNo());
            d.setCardId(card.getId());
            d.setContentMask(card.getContentMask());
            d.setDeliveryType(deliveryType);
            d.setViewCount(0);
            deliveryMapper.insert(d);
        }
        order.setStatus("DELIVERED");
        order.setDeliverTime(now);
        orderMapper.updateById(order);
        productMapper.incrementSales(order.getProductId(), order.getQuantity());

        BizDealTicker ticker = new BizDealTicker();
        ticker.setMaskedBuyer(MaskUtils.maskBuyer(order.getContactPhone()));
        ticker.setActionText("拍下了");
        ticker.setProductName(order.getProductTitle());
        ticker.setDetailTag("自动发货");
        ticker.setSourceType("AUTO");
        ticker.setSortOrder(0);
        ticker.setStatus(1);
        tickerMapper.insert(ticker);
    }

    private void recordCallbackLog(String channel, String txId, String orderNo, int amountFen,
                                   String verifyStatus, String processStatus, String errorMsg) {
        try {
            LogPaymentCallback cb = new LogPaymentCallback();
            cb.setChannel(channel);
            cb.setTransactionId(txId == null ? "UNKNOWN-" + UUID.randomUUID() : txId);
            cb.setOrderNo(orderNo == null ? "000000000000000000" : orderNo);
            cb.setAmountFen(amountFen);
            cb.setVerifyStatus(verifyStatus);
            cb.setProcessStatus(processStatus);
            cb.setErrorMsg(errorMsg);
            callbackMapper.insert(cb);
        } catch (Exception ignored) {}
    }

    @Transactional(rollbackFor = Exception.class)
    public int expireOverdueOrders() {
        List<BizOrder> overdue = orderMapper.selectList(new LambdaQueryWrapper<BizOrder>()
                .eq(BizOrder::getStatus, "PENDING_PAY")
                .le(BizOrder::getExpireTime, LocalDateTime.now())
                .last("LIMIT 100"));
        int closed = 0;
        for (BizOrder order : overdue) {
            if (orderMapper.casMarkExpired(order.getId()) == 1) {
                cardMapper.releaseByOrderId(order.getId());
                closed++;
            }
        }
        return closed;
    }

    public OrderLookupVO lookupByPhone(String phone, String orderNo, String captchaId, String captchaCode, String clientIp) {
        if (phone == null || !phone.matches("^1[3-9]\\d{9}$")) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请输入正确的 11 位手机号", 400);
        }
        rateLimiter.checkLimit("lookup:ip:" + clientIp, 5, Duration.ofMinutes(1));
        rateLimiter.checkLimit("lookup:phone:" + phone, 10, Duration.ofHours(1));
        captchaService.verifyAndConsume(captchaId, captchaCode);

        LambdaQueryWrapper<BizOrder> qw = new LambdaQueryWrapper<BizOrder>()
                .eq(BizOrder::getContactPhone, phone)
                .eq(orderNo != null && !orderNo.isBlank(), BizOrder::getOrderNo, orderNo)
                .orderByDesc(BizOrder::getCreateTime)
                .last("LIMIT 20");
        List<BizOrder> orders = orderMapper.selectList(qw);

        List<String> allowedOrderNos = new ArrayList<>();
        List<OrderLookupItemVO> items = new ArrayList<>();
        for (BizOrder o : orders) {
            allowedOrderNos.add(o.getOrderNo());
            List<String> masks = deliveryMapper.selectList(new LambdaQueryWrapper<BizOrderDelivery>()
                    .eq(BizOrderDelivery::getOrderNo, o.getOrderNo())).stream()
                    .map(BizOrderDelivery::getContentMask).toList();
            items.add(new OrderLookupItemVO(o.getOrderNo(), o.getProductTitle(), o.getSkuName(),
                    o.getQuantity(), o.getTotalAmount(), o.getStatus(),
                    MaskUtils.maskPhone(o.getContactPhone()), masks, o.getCreateTime()));
        }

        String lookupToken = UUID.randomUUID().toString().replace("-", "");
        try {
            cacheStore.set("lookup:" + lookupToken, objectMapper.writeValueAsString(allowedOrderNos), Duration.ofMinutes(10));
        } catch (Exception ignored) {}
        return new OrderLookupVO(lookupToken, items);
    }

    @Transactional(rollbackFor = Exception.class)
    public RevealVO revealCards(String orderNo, String lookupToken, String pollToken, Long memberId) {
        BizOrder order = orderMapper.selectOne(new LambdaQueryWrapper<BizOrder>().eq(BizOrder::getOrderNo, orderNo));
        if (order == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "订单不存在", 404);
        }

        boolean authorized = (memberId != null && memberId.equals(order.getMemberId()))
                || (pollToken != null && orderNo.equals(cacheStore.get("poll:" + pollToken)));
        if (!authorized && lookupToken != null && !lookupToken.isBlank()) {
            String json = cacheStore.get("lookup:" + lookupToken);
            if (json != null) {
                try {
                    List<String> allowed = objectMapper.readValue(json, new TypeReference<>() {});
                    authorized = allowed.contains(orderNo);
                } catch (Exception ignored) {}
            }
        }
        if (!authorized) {
            throw new BusinessException(ErrorCode.LOOKUP_TOKEN_INVALID, ErrorCode.LOOKUP_TOKEN_INVALID.getMsg(), 403);
        }

        List<BizOrderDelivery> deliveries = deliveryMapper.selectList(new LambdaQueryWrapper<BizOrderDelivery>()
                .eq(BizOrderDelivery::getOrderNo, orderNo));
        List<String> plainCards = new ArrayList<>();
        for (BizOrderDelivery d : deliveries) {
            BizCardInventory card = cardMapper.selectById(d.getCardId());
            if (card != null) {
                plainCards.add(cryptoService.decrypt(card.getContentCipher()));
                deliveryMapper.incrementViewCount(d.getId());
            }
        }
        return new RevealVO(order.getOrderNo(), order.getProductTitle(), order.getSkuName(), plainCards);
    }

    @Transactional(rollbackFor = Exception.class)
    public void manualRedeliver(String orderNo) {
        BizOrder order = orderMapper.selectOne(new LambdaQueryWrapper<BizOrder>().eq(BizOrder::getOrderNo, orderNo));
        if (order == null) throw new BusinessException(ErrorCode.NOT_FOUND, "订单不存在", 404);
        if (!"PAID_NEED_MANUAL".equals(order.getStatus())) {
            throw new BusinessException(ErrorCode.ORDER_STATUS_INVALID, "仅 PAID_NEED_MANUAL 订单支持人工补发");
        }
        List<BizCardInventory> locked = cardMapper.lockAvailableCards(order.getSkuId(), order.getQuantity());
        if (locked.size() < order.getQuantity()) {
            throw new BusinessException(ErrorCode.STOCK_INSUFFICIENT);
        }
        deliverCards(order, locked, "MANUAL_REDELIVER", LocalDateTime.now());
    }

    @Transactional(rollbackFor = Exception.class)
    public void manualRefund(String orderNo, String reason) {
        BizOrder order = orderMapper.selectOne(new LambdaQueryWrapper<BizOrder>().eq(BizOrder::getOrderNo, orderNo));
        if (order == null) throw new BusinessException(ErrorCode.NOT_FOUND, "订单不存在", 404);
        if ("REFUNDED".equals(order.getStatus()) || "EXPIRED".equals(order.getStatus())) {
            throw new BusinessException(ErrorCode.ORDER_STATUS_INVALID);
        }
        order.setStatus("REFUNDED");
        order.setRefundReason(reason);
        orderMapper.updateById(order);
    }

    private String issuePollToken(String orderNo) {
        String token = UUID.randomUUID().toString().replace("-", "");
        cacheStore.set("poll:" + token, orderNo, Duration.ofMinutes(20));
        return token;
    }

    private static String inferPayType(String payCodeUrl) {
        if (payCodeUrl == null) return "qrcode";
        String trimmed = payCodeUrl.trim();
        if (trimmed.startsWith("<")) return "html";
        if (trimmed.regionMatches(true, 0, "http://", 0, 7)
                || trimmed.regionMatches(true, 0, "https://", 0, 8)) {
            return "jump";
        }
        return "qrcode";
    }
}
