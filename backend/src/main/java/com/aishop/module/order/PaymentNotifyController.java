package com.aishop.module.order;

import com.aishop.common.Result;
import com.aishop.module.order.entity.BizOrder;
import com.aishop.module.order.mapper.BizOrderMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/pay")
public class PaymentNotifyController {
    private final OrderService orderService;

    public PaymentNotifyController(OrderService orderService) {
        this.orderService = orderService;
    }

    public record WechatNotifyPayload(String orderNo, String transactionId, int amountFen) {}

    @RequestMapping(value = "/shujie/notify", method = {RequestMethod.GET, RequestMethod.POST}, produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> shujieNotify(HttpServletRequest request) {
        Map<String, String> params = new LinkedHashMap<>();
        request.getParameterMap().forEach((k, v) -> {
            if (v != null && v.length > 0 && v[0] != null) {
                params.put(k, v[0]);
            }
        });
        boolean ok = orderService.handleShujieCallback(params);
        if (!ok) {
            return ResponseEntity.badRequest().contentType(MediaType.TEXT_PLAIN).body("fail");
        }
        return ResponseEntity.ok().contentType(MediaType.TEXT_PLAIN).body("success");
    }

    @PostMapping("/wechat/notify")
    public ResponseEntity<Map<String, String>> wechatNotify(
            @RequestBody WechatNotifyPayload payload,
            @RequestHeader(value = "Wechatpay-Timestamp", required = false) String timestamp,
            @RequestHeader(value = "Wechatpay-Signature", required = false) String signature) {
        boolean ok = orderService.handlePaymentCallback(
                "WECHAT_NATIVE", payload.orderNo(), payload.transactionId(), payload.amountFen(), timestamp, signature);
        if (!ok) {
            return ResponseEntity.badRequest().body(Map.of("code", "FAIL", "message", "验签或金额校验失败"));
        }
        return ResponseEntity.ok(Map.of("code", "SUCCESS", "message", "成功"));
    }

    @RestController
    @Profile({"dev", "local", "test"})
    @ConditionalOnProperty(name = "aishop.pay.mock-enabled", havingValue = "true")
    @RequestMapping("/api/v1/pay/mock")
    public static class MockPayController {
        private final OrderService orderService;
        private final BizOrderMapper orderMapper;
        private final MockPaymentGateway mockGateway;

        public MockPayController(OrderService orderService, BizOrderMapper orderMapper, MockPaymentGateway mockGateway) {
            this.orderService = orderService;
            this.orderMapper = orderMapper;
            this.mockGateway = mockGateway;
        }

        @PostMapping("/confirm/{orderNo}")
        public Result<Map<String, Object>> confirm(@PathVariable String orderNo) {
            BizOrder order = orderMapper.selectOne(new LambdaQueryWrapper<BizOrder>().eq(BizOrder::getOrderNo, orderNo));
            if (order == null) {
                return Result.fail(404, "订单不存在");
            }
            String txId = "MOCKTX" + UUID.randomUUID().toString().replace("-", "").substring(0, 18);
            int amountFen = order.getTotalAmount().movePointRight(2).intValueExact();
            String ts = String.valueOf(System.currentTimeMillis() / 1000);
            String sig = mockGateway.signMock(orderNo, txId, amountFen, ts);
            boolean ok = orderService.handlePaymentCallback("WECHAT_NATIVE", orderNo, txId, amountFen, ts, sig);
            return Result.success(Map.of("orderNo", orderNo, "transactionId", txId, "processed", ok));
        }
    }
}
