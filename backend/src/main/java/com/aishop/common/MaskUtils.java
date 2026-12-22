package com.aishop.common;

import java.util.regex.Pattern;

public final class MaskUtils {
    private static final Pattern SENSITIVE_KV = Pattern.compile(
            "(\"(?:password|passwordHash|token|accessToken|authorization|content|contentCipher|cardPlaintext|cards|rawText|secret|apiV3Key)\"\\s*:\\s*\")([^\"]*)(\")",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern PHONE_IN_JSON = Pattern.compile(
            "(\"(?:phone|contactPhone)\"\\s*:\\s*\")([1][3-9]\\d)(\\d{4})(\\d{4})(\")",
            Pattern.CASE_INSENSITIVE
    );

    private MaskUtils() {}

    public static String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) return "****";
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }

    public static String maskBuyer(String phoneOrName) {
        if (phoneOrName == null || phoneOrName.isBlank()) return "****";
        String s = phoneOrName.trim();
        if (s.length() >= 7) {
            return s.substring(0, 2) + "****" + s.substring(s.length() - 2);
        }
        return s.substring(0, 1) + "****";
    }

    public static String maskCard(String plaintext) {
        if (plaintext == null || plaintext.isBlank()) return "****";
        String s = plaintext.trim();
        if (s.length() <= 6) return "****";
        return s.substring(0, 3) + "****" + s.substring(s.length() - 3);
    }

    public static String redactJson(String json) {
        if (json == null || json.isBlank()) return "";
        String r = SENSITIVE_KV.matcher(json).replaceAll("$1[REDACTED]$3");
        return PHONE_IN_JSON.matcher(r).replaceAll("$1$2****$4$5");
    }
}
