package com.aishop.module.order;

import com.aishop.module.order.entity.BizOrder;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@Component
@Profile({"dev", "local", "test"})
@ConditionalOnProperty(name = "aishop.pay.mock-enabled", havingValue = "true")
public class MockPaymentGateway implements PaymentGateway {
    private static final String MOCK_KEY = "aishop-mock-only-signing-salt";

    @Override
    public NativeOrderResult createPaymentOrder(BizOrder order) {
        String url = "weixin://wxpay/bizpayurl?mock=1&orderNo=" + order.getOrderNo() + "&amt=" + order.getTotalAmount();
        return new NativeOrderResult("qrcode", url, null);
    }

    @Override
    public boolean isMock() {
        return true;
    }

    @Override
    public String channelCode() {
        return "WECHAT_NATIVE";
    }

    public String signMock(String orderNo, String transactionId, int amountFen, String timestamp) {
        try {
            String raw = orderNo + "|" + transactionId + "|" + amountFen + "|" + timestamp + "|" + MOCK_KEY;
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public boolean verifySignature(String orderNo, String transactionId, int amountFen, String timestamp, String signature) {
        if (signature == null || signature.isBlank()) return false;
        String expected = signMock(orderNo, transactionId, amountFen, timestamp);
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), signature.getBytes(StandardCharsets.UTF_8));
    }
}
