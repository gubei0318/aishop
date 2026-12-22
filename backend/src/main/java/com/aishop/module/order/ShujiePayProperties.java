package com.aishop.module.order;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "aishop.pay.shujie")
public class ShujiePayProperties {
    private String gatewayUrl = "https://www.shujiepay.com";
    private String pid = "";
    private String privateKey = "";
    private String platformPublicKey = "";
    private String notifyUrl = "http://localhost:8080/api/v1/pay/shujie/notify";
    private String returnUrl = "";
    private String payType = "alipay";
    private String method = "web";
    private String device = "pc";
    private int timeoutSeconds = 15;

    public String normalizedGatewayUrl() {
        if (gatewayUrl == null || gatewayUrl.isBlank()) {
            return "https://www.shujiepay.com";
        }
        String trimmed = gatewayUrl.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    public boolean isConfigured() {
        return pid != null && !pid.isBlank()
                && privateKey != null && !privateKey.isBlank()
                && platformPublicKey != null && !platformPublicKey.isBlank();
    }

    public String getGatewayUrl() { return gatewayUrl; }
    public void setGatewayUrl(String gatewayUrl) { this.gatewayUrl = gatewayUrl; }

    public String getPid() { return pid; }
    public void setPid(String pid) { this.pid = pid; }

    public String getPrivateKey() { return privateKey; }
    public void setPrivateKey(String privateKey) { this.privateKey = privateKey; }

    public String getPlatformPublicKey() { return platformPublicKey; }
    public void setPlatformPublicKey(String platformPublicKey) { this.platformPublicKey = platformPublicKey; }

    public String getNotifyUrl() { return notifyUrl; }
    public void setNotifyUrl(String notifyUrl) { this.notifyUrl = notifyUrl; }

    public String getReturnUrl() { return returnUrl; }
    public void setReturnUrl(String returnUrl) { this.returnUrl = returnUrl; }

    public String getPayType() { return payType; }
    public void setPayType(String payType) { this.payType = payType; }

    public String getMethod() { return method; }
    public void setMethod(String method) { this.method = method; }

    public String getDevice() { return device; }
    public void setDevice(String device) { this.device = device; }

    public int getTimeoutSeconds() { return timeoutSeconds; }
    public void setTimeoutSeconds(int timeoutSeconds) { this.timeoutSeconds = timeoutSeconds; }
}
