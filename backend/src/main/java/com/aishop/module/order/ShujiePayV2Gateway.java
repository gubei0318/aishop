package com.aishop.module.order;

import com.aishop.common.BusinessException;
import com.aishop.common.ErrorCode;
import com.aishop.module.order.entity.BizOrder;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;

@Component
@ConditionalOnExpression("'${aishop.pay.mock-enabled:false}' == 'false' && '${aishop.pay.provider:shujie}' == 'shujie'")
public class ShujiePayV2Gateway implements PaymentGateway {
    private static final Logger log = LoggerFactory.getLogger(ShujiePayV2Gateway.class);
    private static final String SIGN_TYPE_RSA = "RSA";
    private static final int MAX_NAME_BYTES = 120;

    private final ShujiePayProperties props;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    @Autowired
    public ShujiePayV2Gateway(ShujiePayProperties props, ObjectMapper objectMapper) {
        this(props, objectMapper, HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(Math.max(3, props.getTimeoutSeconds())))
                .build());
    }

    ShujiePayV2Gateway(ShujiePayProperties props, ObjectMapper objectMapper, HttpClient httpClient) {
        this.props = props;
        this.objectMapper = objectMapper;
        this.httpClient = httpClient;
    }

    @Override
    public String channelCode() {
        return "SHUJIE_" + blankToDefault(props.getPayType(), "alipay").toUpperCase(Locale.ROOT);
    }

    @Override
    public boolean isMock() {
        return false;
    }

    @Override
    public NativeOrderResult createPaymentOrder(BizOrder order) {
        if (!props.isConfigured()) {
            throw new BusinessException(
                    ErrorCode.PAY_GATEWAY_ERROR,
                    "数捷PAY V2 配置缺失，请设置 SHUJIEPAY_PID、SHUJIEPAY_PRIVATE_KEY、SHUJIEPAY_PLATFORM_PUBLIC_KEY 环境变量",
                    500
            );
        }

        Map<String, String> params = new LinkedHashMap<>();
        params.put("pid", props.getPid().trim());
        String method = blankToDefault(props.getMethod(), "web");
        params.put("method", method);
        if ("web".equalsIgnoreCase(method)) {
            params.put("device", blankToDefault(props.getDevice(), "pc"));
        }
        // Configured payment type (default alipay)
        params.put("type", blankToDefault(props.getPayType(), "alipay"));
        params.put("out_trade_no", order.getOrderNo());
        params.put("notify_url", props.getNotifyUrl().trim());
        if (props.getReturnUrl() != null && !props.getReturnUrl().isBlank()) {
            params.put("return_url", props.getReturnUrl().trim());
        }
        params.put("name", truncateUtf8Bytes(order.getProductTitle(), MAX_NAME_BYTES));
        params.put("money", order.getTotalAmount().setScale(2, RoundingMode.HALF_UP).toPlainString());
        params.put("clientip", normalizeClientIp(order.getClientIp()));
        params.put("timestamp", String.valueOf(System.currentTimeMillis() / 1000));
        params.put("sign", ShujiePayRsaSigner.sign(params, props.getPrivateKey()));
        params.put("sign_type", SIGN_TYPE_RSA);

        String url = props.normalizedGatewayUrl() + "/api/pay/create";
        Map<String, String> resp = postFormAndVerify(url, params, true);

        String payInfo = resp.getOrDefault("pay_info", "").trim();
        if (payInfo.isEmpty()) {
            throw new BusinessException(ErrorCode.PAY_GATEWAY_ERROR, "数捷PAY下单成功但未返回支付链接 (pay_info)", 502);
        }
        String payType = blankToDefault(resp.get("pay_type"), "qrcode");
        String tradeNo = resp.getOrDefault("trade_no", "");
        log.info("数捷PAY下单成功 orderNo={} tradeNo={} payType={}", order.getOrderNo(), tradeNo, payType);
        return new NativeOrderResult(payType, payInfo, tradeNo);
    }

    @Override
    public boolean verifySignature(String orderNo, String transactionId, int amountFen, String timestamp, String signature) {
        // ShujiePAY V2 verifies dynamically over all callback query params via verifyCallbackParams().
        return false;
    }

    @Override
    public boolean verifyCallbackParams(Map<String, String> params) {
        if (!props.isConfigured() || params == null || params.isEmpty()) {
            return false;
        }
        String pid = params.get("pid");
        if (pid == null || !props.getPid().trim().equals(pid.trim())) {
            return false;
        }
        if (!"TRADE_SUCCESS".equals(params.get("trade_status"))) {
            return false;
        }
        String sign = params.get("sign");
        if (sign == null || sign.isBlank()) {
            return false;
        }
        return ShujiePayRsaSigner.verify(params, sign, props.getPlatformPublicKey());
    }

    @Override
    public Optional<QueryOrderResult> queryOrder(BizOrder order) {
        if (!props.isConfigured() || order == null || order.getOrderNo() == null || order.getOrderNo().isBlank()) {
            return Optional.empty();
        }
        try {
            Map<String, String> params = new LinkedHashMap<>();
            params.put("pid", props.getPid().trim());
            params.put("out_trade_no", order.getOrderNo());
            params.put("timestamp", String.valueOf(System.currentTimeMillis() / 1000));
            params.put("sign", ShujiePayRsaSigner.sign(params, props.getPrivateKey()));
            params.put("sign_type", SIGN_TYPE_RSA);

            String url = props.normalizedGatewayUrl() + "/api/pay/query";
            Map<String, String> resp = postFormAndVerify(url, params, false);
            if (resp == null) {
                return Optional.empty();
            }
            String respPid = resp.get("pid");
            if (respPid != null && !respPid.isBlank() && !props.getPid().trim().equals(respPid.trim())) {
                log.warn("数捷PAY查单响应 pid 不匹配 orderNo={}", order.getOrderNo());
                return Optional.empty();
            }
            String respOrderNo = resp.get("out_trade_no");
            if (respOrderNo != null && !respOrderNo.isBlank() && !order.getOrderNo().equals(respOrderNo.trim())) {
                log.warn("数捷PAY查单响应 out_trade_no 不匹配 orderNo={}", order.getOrderNo());
                return Optional.empty();
            }
            String statusStr = resp.getOrDefault("status", "0").trim();
            boolean paid = "1".equals(statusStr);
            String moneyStr = resp.getOrDefault("money", "0");
            int amountFen = new BigDecimal(moneyStr).movePointRight(2).intValueExact();
            String txId = blankToDefault(resp.get("trade_no"), resp.getOrDefault("api_trade_no", ""));
            return Optional.of(new QueryOrderResult(paid, txId, amountFen, statusStr));
        } catch (Exception e) {
            log.warn("数捷PAY主动查单失败 orderNo={} err={}", order.getOrderNo(), e.getMessage());
            return Optional.empty();
        }
    }

    private Map<String, String> postFormAndVerify(String url, Map<String, String> params, boolean throwOnError) {
        try {
            String formBody = encodeForm(params);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(Math.max(3, props.getTimeoutSeconds())))
                    .header("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                    .header("Accept", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(formBody, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                String msg = "数捷PAY网关 HTTP 异常：" + response.statusCode();
                if (throwOnError) throw new BusinessException(ErrorCode.PAY_GATEWAY_ERROR, msg, 502);
                log.warn("{} url={}", msg, url);
                return null;
            }

            JsonNode root = objectMapper.readTree(response.body());
            Map<String, String> flat = flattenScalarFields(root);
            String codeStr = flat.getOrDefault("code", "-1");
            if (!"0".equals(codeStr)) {
                String errMsg = flat.getOrDefault("msg", "未知错误");
                if (throwOnError) {
                    throw new BusinessException(ErrorCode.PAY_GATEWAY_ERROR, "数捷PAY接口返回失败：" + errMsg, 502);
                }
                log.warn("数捷PAY查单返回非成功 code={} msg={}", codeStr, errMsg);
                return null;
            }

            String sign = flat.get("sign");
            if (sign == null || sign.isBlank()) {
                log.info("数捷PAY出站响应未携带 sign 字段，按 HTTPS 响应放行 url={} responseKeys={}",
                        url, describeResponseSchema(root));
                return flat;
            }
            ShujiePayRsaSigner.VerifyResult vr = ShujiePayRsaSigner.verifyDetailed(flat, sign, props.getPlatformPublicKey());
            if (!vr.isOk()) {
                String responseKeys = describeResponseSchema(root);
                log.warn("数捷PAY响应验签失败 url={} status={} detail={} responseKeys={}",
                        url, vr.status(), vr.detail(), responseKeys);
                if (throwOnError) {
                    String userMsg = switch (vr.status()) {
                        case INVALID_PUBLIC_KEY -> "数捷PAY平台公钥格式错误（请确认 .env.local 中 SHUJIEPAY_PLATFORM_PUBLIC_KEY 为单行无换行 Base64，且未截断）";
                        case MISSING_PUBLIC_KEY -> "未配置数捷PAY平台公钥 SHUJIEPAY_PLATFORM_PUBLIC_KEY";
                        default -> "数捷PAY响应 RSA 验签不匹配，请核对 SHUJIEPAY_PLATFORM_PUBLIC_KEY 是否误填为「商户公钥」而非「平台公钥」";
                    };
                    throw new BusinessException(ErrorCode.PAY_GATEWAY_ERROR, userMsg, 502);
                }
                return null;
            }
            return flat;
        } catch (BusinessException be) {
            throw be;
        } catch (Exception e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            if (throwOnError) {
                throw new BusinessException(ErrorCode.PAY_GATEWAY_ERROR, "调用数捷PAY接口异常：" + e.getMessage(), 502);
            }
            log.warn("调用数捷PAY接口异常 url={} err={}", url, e.getMessage());
            return null;
        }
    }

    private static Map<String, String> flattenScalarFields(JsonNode root) {
        Map<String, String> out = new LinkedHashMap<>();
        if (root == null || !root.isObject()) {
            return out;
        }
        Iterator<Map.Entry<String, JsonNode>> fields = root.fields();
        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> entry = fields.next();
            JsonNode value = entry.getValue();
            if (value == null || !value.isValueNode() || value.isNull()) {
                continue;
            }
            if (value.isBoolean()) {
                if (value.booleanValue()) {
                    out.put(entry.getKey(), "1");
                }
                continue;
            }
            out.put(entry.getKey(), value.asText());
        }
        return out;
    }

    private static String describeResponseSchema(JsonNode root) {
        if (root == null || !root.isObject()) {
            return "non-object";
        }
        StringBuilder sb = new StringBuilder();
        Iterator<Map.Entry<String, JsonNode>> fields = root.fields();
        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> entry = fields.next();
            if (!sb.isEmpty()) sb.append(',');
            sb.append(entry.getKey()).append(':').append(entry.getValue().getNodeType().name());
        }
        return sb.toString();
    }

    private static String encodeForm(Map<String, String> params) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : params.entrySet()) {
            if (entry.getValue() == null) continue;
            if (!sb.isEmpty()) sb.append('&');
            sb.append(URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8))
              .append('=')
              .append(URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8));
        }
        return sb.toString();
    }

    private static String normalizeClientIp(String ip) {
        if (ip == null || ip.isBlank() || "0:0:0:0:0:0:0:1".equals(ip) || "::1".equals(ip)) {
            return "127.0.0.1";
        }
        int comma = ip.indexOf(',');
        String first = (comma >= 0 ? ip.substring(0, comma) : ip).trim();
        return first.isEmpty() ? "127.0.0.1" : first;
    }

    private static String truncateUtf8Bytes(String input, int maxBytes) {
        if (input == null || input.isBlank()) {
            return "AI小铺商品";
        }
        byte[] bytes = input.getBytes(StandardCharsets.UTF_8);
        if (bytes.length <= maxBytes) {
            return input;
        }
        StringBuilder sb = new StringBuilder();
        int used = 0;
        for (int i = 0; i < input.length(); ) {
            int cp = input.codePointAt(i);
            String ch = new String(Character.toChars(cp));
            int chLen = ch.getBytes(StandardCharsets.UTF_8).length;
            if (used + chLen > maxBytes) {
                break;
            }
            sb.append(ch);
            used += chLen;
            i += Character.charCount(cp);
        }
        return sb.toString();
    }

    private static String blankToDefault(String val, String fallback) {
        return (val == null || val.isBlank()) ? fallback : val.trim();
    }
}
