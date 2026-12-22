package com.aishop;

import com.aishop.common.BusinessException;
import com.aishop.module.order.PaymentGateway;
import com.aishop.module.order.ShujiePayProperties;
import com.aishop.module.order.ShujiePayRsaSigner;
import com.aishop.module.order.ShujiePayV2Gateway;
import com.aishop.module.order.entity.BizOrder;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.*;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ShujiePayV2GatewayTest {
    private static KeyPair merchantKeys;
    private static KeyPair platformKeys;
    private static String merchantPrivateB64;
    private static String merchantPublicB64;
    private static String platformPrivateB64;
    private static String platformPublicB64;

    private HttpServer server;
    private ShujiePayProperties props;
    private ShujiePayV2Gateway gateway;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeAll
    static void generateEphemeralKeys() throws Exception {
        KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
        kpg.initialize(2048);
        merchantKeys = kpg.generateKeyPair();
        platformKeys = kpg.generateKeyPair();

        merchantPrivateB64 = Base64.getEncoder().encodeToString(merchantKeys.getPrivate().getEncoded());
        merchantPublicB64 = Base64.getEncoder().encodeToString(merchantKeys.getPublic().getEncoded());
        platformPrivateB64 = Base64.getEncoder().encodeToString(platformKeys.getPrivate().getEncoded());
        platformPublicB64 = Base64.getEncoder().encodeToString(platformKeys.getPublic().getEncoded());
    }

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
        int port = server.getAddress().getPort();

        props = new ShujiePayProperties();
        props.setGatewayUrl("http://127.0.0.1:" + port + "/");
        props.setPid("1001");
        props.setPrivateKey("-----BEGIN PRIVATE KEY-----\n" + merchantPrivateB64 + "\n-----END PRIVATE KEY-----");
        props.setPlatformPublicKey("-----BEGIN PUBLIC KEY-----\n" + platformPublicB64 + "\n-----END PUBLIC KEY-----");
        props.setNotifyUrl("https://example.com/api/v1/pay/shujie/notify");
        props.setPayType("alipay");
        props.setMethod("web");
        props.setDevice("pc");

        gateway = new ShujiePayV2Gateway(props, objectMapper);
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    @DisplayName("ShujiePAY V2 RSA 签名: ASCII 升序拼接、忽略空值与 sign/sign_type、防篡改")
    void rsaSignerCanonicalSortingAndTamperDetection() {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("pid", "1001");
        params.put("empty", "");
        params.put("alpha", "hello world");
        params.put("sign", "should-be-ignored");
        params.put("sign_type", "RSA");

        assertThat(ShujiePayRsaSigner.buildSignContent(params)).isEqualTo("alpha=hello world&pid=1001");

        String sig = ShujiePayRsaSigner.sign(params, merchantPrivateB64);
        assertThat(ShujiePayRsaSigner.verify(params, sig, merchantPublicB64)).isTrue();

        Map<String, String> tampered = new LinkedHashMap<>(params);
        tampered.put("pid", "9999");
        assertThat(ShujiePayRsaSigner.verify(tampered, sig, merchantPublicB64)).isFalse();
    }

    @Test
    @DisplayName("ShujiePAY V2 统一下单: 发送 alipay + RSA 签名并验证返回 qrcode/jump")
    void createPaymentOrderAndVerifyResponseSignature() {
        server.createContext("/api/pay/create", exchange -> {
            Map<String, String> reqParams = parseFormBody(exchange);
            assertThat(reqParams.get("pid")).isEqualTo("1001");
            assertThat(reqParams.get("type")).isEqualTo("alipay");
            assertThat(reqParams.get("method")).isEqualTo("web");
            assertThat(reqParams.get("sign_type")).isEqualTo("RSA");
            assertThat(ShujiePayRsaSigner.verify(reqParams, reqParams.get("sign"), merchantPublicB64)).isTrue();

            Map<String, Object> resp = new LinkedHashMap<>();
            resp.put("code", 0);
            resp.put("trade_no", "SJ202612220001");
            resp.put("pay_type", "jump");
            resp.put("pay_info", "https://www.shujiepay.com/pay/alipay/demo123/");
            resp.put("timestamp", String.valueOf(System.currentTimeMillis() / 1000));
            resp.put("sign", ShujiePayRsaSigner.sign(resp, platformPrivateB64));
            resp.put("sign_type", "RSA");
            sendJson(exchange, 200, objectMapper.writeValueAsString(resp));
        });

        BizOrder order = sampleOrder("261222000000000001", new BigDecimal("29.90"));
        assertThat(gateway.channelCode()).isEqualTo("SHUJIE_ALIPAY");
        PaymentGateway.NativeOrderResult result = gateway.createPaymentOrder(order);

        assertThat(result.payType()).isEqualTo("jump");
        assertThat(result.payInfo()).isEqualTo("https://www.shujiepay.com/pay/alipay/demo123/");
        assertThat(result.platformTradeNo()).isEqualTo("SJ202612220001");
    }

    @Test
    @DisplayName("ShujiePAY V2 统一下单: 响应签名被篡改时拒绝放行")
    void createPaymentOrderRejectsInvalidPlatformSignature() {
        server.createContext("/api/pay/create", exchange -> {
            Map<String, Object> resp = new LinkedHashMap<>();
            resp.put("code", 0);
            resp.put("trade_no", "SJBAD");
            resp.put("pay_type", "qrcode");
            resp.put("pay_info", "weixin://wxpay/bizpayurl?pr=fake");
            resp.put("timestamp", "1700000000");
            resp.put("sign", ShujiePayRsaSigner.sign(resp, merchantPrivateB64)); // wrong key!
            resp.put("sign_type", "RSA");
            sendJson(exchange, 200, objectMapper.writeValueAsString(resp));
        });

        BizOrder order = sampleOrder("261222000000000002", new BigDecimal("19.90"));
        assertThatThrownBy(() -> gateway.createPaymentOrder(order))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("验签不匹配");
    }

    @Test
    @DisplayName("ShujiePAY V2 兼容 PHP 布尔/空白值规则、引号包裹公钥与 GET 空格还原 +")
    void phpCompatibleRulesQuotedKeyAndDiagnostics() {
        Map<String, Object> phpParams = new LinkedHashMap<>();
        phpParams.put("pid", "1001");
        phpParams.put("blank", "   ");
        phpParams.put("flag_true", Boolean.TRUE);
        phpParams.put("flag_false", Boolean.FALSE);
        assertThat(ShujiePayRsaSigner.buildSignContent(phpParams)).isEqualTo("flag_true=1&pid=1001");

        String sig = ShujiePayRsaSigner.sign(phpParams, "\"" + merchantPrivateB64 + "\"");
        String spaceCorruptedSig = sig.replace('+', ' ');
        assertThat(ShujiePayRsaSigner.verify(phpParams, spaceCorruptedSig, "'" + merchantPublicB64 + "'")).isTrue();

        assertThat(ShujiePayRsaSigner.verifyDetailed(phpParams, "", platformPublicB64).status())
                .isEqualTo(ShujiePayRsaSigner.VerifyStatus.MISSING_SIGN);
        assertThat(ShujiePayRsaSigner.verifyDetailed(phpParams, sig, "-----BEGIN PUBLIC KEY-----").status())
                .isEqualTo(ShujiePayRsaSigner.VerifyStatus.INVALID_PUBLIC_KEY);
    }

    @Test
    @DisplayName("ShujiePAY V2: 出站下单响应缺少 sign 时按 HTTPS 放行，回调缺少 sign 仍严格拒绝")
    void createPaymentOrderAllowsUnsignedHttpsResponseWhileCallbackRequiresSign() {
        server.createContext("/api/pay/create", exchange -> {
            Map<String, Object> resp = new LinkedHashMap<>();
            resp.put("code", 0);
            resp.put("trade_no", "SJNOSIGN");
            resp.put("pay_type", "qrcode");
            resp.put("pay_info", "weixin://wxpay/bizpayurl?pr=nosign");
            sendJson(exchange, 200, objectMapper.writeValueAsString(resp));
        });

        BizOrder order = sampleOrder("261222000000000004", new BigDecimal("19.90"));
        PaymentGateway.NativeOrderResult res = gateway.createPaymentOrder(order);
        assertThat(res.payType()).isEqualTo("qrcode");
        assertThat(res.payInfo()).isEqualTo("weixin://wxpay/bizpayurl?pr=nosign");
        assertThat(res.platformTradeNo()).isEqualTo("SJNOSIGN");

        Map<String, String> unsignedCallback = new LinkedHashMap<>();
        unsignedCallback.put("pid", "1001");
        unsignedCallback.put("trade_no", "SJNOSIGN");
        unsignedCallback.put("out_trade_no", order.getOrderNo());
        unsignedCallback.put("trade_status", "TRADE_SUCCESS");
        unsignedCallback.put("money", "19.90");
        assertThat(gateway.verifyCallbackParams(unsignedCallback)).isFalse();

        server.removeContext("/api/pay/create");
        server.createContext("/api/pay/create", exchange -> {
            Map<String, Object> resp = new LinkedHashMap<>();
            resp.put("code", 0);
            resp.put("trade_no", "SJBADPKEY");
            resp.put("pay_type", "qrcode");
            resp.put("pay_info", "weixin://wxpay/bizpayurl?pr=bad");
            resp.put("timestamp", "1700000000");
            resp.put("sign", ShujiePayRsaSigner.sign(resp, platformPrivateB64));
            sendJson(exchange, 200, objectMapper.writeValueAsString(resp));
        });

        props.setPlatformPublicKey("-----BEGIN PUBLIC KEY-----");
        assertThatThrownBy(() -> gateway.createPaymentOrder(order))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("格式错误");
    }

    @Test
    @DisplayName("ShujiePAY V2 主动查单与动态扩展字段回调验签")
    void queryOrderAndCallbackDynamicParams() {
        server.createContext("/api/pay/query", exchange -> {
            Map<String, String> reqParams = parseFormBody(exchange);
            assertThat(ShujiePayRsaSigner.verify(reqParams, reqParams.get("sign"), merchantPublicB64)).isTrue();

            Map<String, Object> resp = new LinkedHashMap<>();
            resp.put("code", 0);
            resp.put("trade_no", "SJQUERY001");
            resp.put("out_trade_no", reqParams.get("out_trade_no"));
            resp.put("status", "1");
            resp.put("money", "98.00");
            resp.put("timestamp", "1700000001");
            resp.put("sign", ShujiePayRsaSigner.sign(resp, platformPrivateB64));
            resp.put("sign_type", "RSA");
            sendJson(exchange, 200, objectMapper.writeValueAsString(resp));
        });

        BizOrder order = sampleOrder("261222000000000003", new BigDecimal("98.00"));
        Optional<PaymentGateway.QueryOrderResult> queried = gateway.queryOrder(order);
        assertThat(queried).isPresent();
        assertThat(queried.get().paid()).isTrue();
        assertThat(queried.get().amountFen()).isEqualTo(9800);
        assertThat(queried.get().transactionId()).isEqualTo("SJQUERY001");

        Map<String, String> callback = new LinkedHashMap<>();
        callback.put("pid", "1001");
        callback.put("trade_no", "SJCB001");
        callback.put("out_trade_no", order.getOrderNo());
        callback.put("type", "wxpay");
        callback.put("trade_status", "TRADE_SUCCESS");
        callback.put("money", "98.00");
        callback.put("extra_field", "dynamic-ok");
        callback.put("timestamp", "1700000002");
        callback.put("sign", ShujiePayRsaSigner.sign(callback, platformPrivateB64));
        callback.put("sign_type", "RSA");

        assertThat(gateway.verifyCallbackParams(callback)).isTrue();

        callback.put("money", "0.01");
        assertThat(gateway.verifyCallbackParams(callback)).isFalse();
    }

    private static BizOrder sampleOrder(String orderNo, BigDecimal amount) {
        BizOrder o = new BizOrder();
        o.setOrderNo(orderNo);
        o.setProductTitle("ChatGPT Plus 月卡");
        o.setTotalAmount(amount);
        o.setClientIp("0:0:0:0:0:0:0:1");
        return o;
    }

    private static Map<String, String> parseFormBody(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> map = new LinkedHashMap<>();
        for (String pair : body.split("&")) {
            if (pair.isEmpty()) continue;
            int eq = pair.indexOf('=');
            if (eq < 0) continue;
            String k = URLDecoder.decode(pair.substring(0, eq), StandardCharsets.UTF_8);
            String v = URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8);
            map.put(k, v);
        }
        return map;
    }

    private static void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}
