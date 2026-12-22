package com.aishop.module.order;

import com.aishop.module.order.entity.BizOrder;

import java.util.Map;
import java.util.Optional;

public interface PaymentGateway {
    record NativeOrderResult(String payType, String payInfo, String platformTradeNo) {}
    record QueryOrderResult(boolean paid, String transactionId, int amountFen, String rawStatus) {}

    NativeOrderResult createPaymentOrder(BizOrder order);

    default String createNativeOrder(BizOrder order) {
        return createPaymentOrder(order).payInfo();
    }

    boolean isMock();

    String channelCode();

    boolean verifySignature(String orderNo, String transactionId, int amountFen, String timestamp, String signature);

    default boolean verifyCallbackParams(Map<String, String> params) {
        return false;
    }

    default Optional<QueryOrderResult> queryOrder(BizOrder order) {
        return Optional.empty();
    }
}
