package com.aishop.module.order;

import com.aishop.common.BusinessException;
import com.aishop.common.ErrorCode;
import com.aishop.module.order.entity.BizOrder;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnExpression("'${aishop.pay.mock-enabled:false}' == 'false' && '${aishop.pay.provider:shujie}' == 'wechat'")
public class WechatPayV3Gateway implements PaymentGateway {
    @Override
    public NativeOrderResult createPaymentOrder(BizOrder order) {
        throw new BusinessException(ErrorCode.PAY_GATEWAY_ERROR, "生产微信支付 Native V3 商户证书尚未配置，请配置 WXPAY_* 环境变量", 500);
    }

    @Override
    public boolean isMock() {
        return false;
    }

    @Override
    public String channelCode() {
        return "WECHAT_NATIVE";
    }

    @Override
    public boolean verifySignature(String orderNo, String transactionId, int amountFen, String timestamp, String signature) {
        // Production implementation verifies Wechatpay-Signature header using WeChat Pay platform certificate.
        // Fail closed when platform certificates are not loaded.
        return false;
    }
}
