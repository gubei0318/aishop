package com.aishop.module.order;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.*;

public final class ShujiePayRsaSigner {
    private static final String SIGN_ALGORITHM = "SHA256withRSA";
    private static final byte[] PKCS8_VERSION = {0x02, 0x01, 0x00};
    private static final byte[] RSA_ALG_ID = {
            0x30, 0x0d,
            0x06, 0x09, 0x2a, (byte) 0x86, 0x48, (byte) 0x86, (byte) 0xf7, 0x0d, 0x01, 0x01, 0x01,
            0x05, 0x00
    };

    public enum VerifyStatus {
        OK,
        MISSING_SIGN,
        MISSING_PUBLIC_KEY,
        INVALID_PUBLIC_KEY,
        SIGNATURE_MISMATCH
    }

    public record VerifyResult(VerifyStatus status, String detail) {
        public boolean isOk() {
            return status == VerifyStatus.OK;
        }
    }

    private ShujiePayRsaSigner() {}

    /**
     * Build canonical ShujiePAY V2 sign string (aligned with official EpayCore.class.php):
     * non-empty scalar params (excluding sign/sign_type), sorted by ASCII key order,
     * joined as k=v&... without URL encoding.
     * Matches PHP stringification for booleans (true -> "1", false -> skipped).
     */
    public static String buildSignContent(Map<String, ?> params) {
        if (params == null || params.isEmpty()) {
            return "";
        }
        TreeMap<String, String> sorted = new TreeMap<>();
        for (Map.Entry<String, ?> entry : params.entrySet()) {
            String key = entry.getKey();
            if (key == null || key.isEmpty() || "sign".equals(key) || "sign_type".equals(key)) {
                continue;
            }
            Object val = entry.getValue();
            if (val == null || val instanceof byte[] || val.getClass().isArray()
                    || val instanceof Collection<?> || val instanceof Map<?, ?>) {
                continue;
            }
            if (val instanceof Boolean boolVal) {
                if (boolVal) {
                    sorted.put(key, "1");
                }
                continue;
            }
            String str = String.valueOf(val);
            if (!str.trim().isEmpty()) {
                sorted.put(key, str);
            }
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : sorted.entrySet()) {
            if (!sb.isEmpty()) {
                sb.append('&');
            }
            sb.append(entry.getKey()).append('=').append(entry.getValue());
        }
        return sb.toString();
    }

    public static String sign(Map<String, ?> params, String privateKeyRaw) {
        try {
            String content = buildSignContent(params);
            PrivateKey privateKey = parsePrivateKey(privateKeyRaw);
            Signature signature = Signature.getInstance(SIGN_ALGORITHM);
            signature.initSign(privateKey);
            signature.update(content.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(signature.sign());
        } catch (Exception e) {
            throw new IllegalStateException("数捷PAY RSA 签名失败", e);
        }
    }

    public static boolean verify(Map<String, ?> params, String signBase64, String platformPublicKeyRaw) {
        return verifyDetailed(params, signBase64, platformPublicKeyRaw).isOk();
    }

    public static VerifyResult verifyDetailed(Map<String, ?> params, String signBase64, String platformPublicKeyRaw) {
        if (platformPublicKeyRaw == null || platformPublicKeyRaw.isBlank()) {
            return new VerifyResult(VerifyStatus.MISSING_PUBLIC_KEY, "未配置平台公钥");
        }
        if (params == null || signBase64 == null || signBase64.isBlank()) {
            return new VerifyResult(VerifyStatus.MISSING_SIGN, "响应或回调缺少 sign 字段");
        }

        PublicKey publicKey;
        try {
            publicKey = parsePublicKey(platformPublicKeyRaw);
        } catch (Exception e) {
            return new VerifyResult(VerifyStatus.INVALID_PUBLIC_KEY, e.getClass().getSimpleName());
        }

        byte[] sigBytes;
        try {
            // Normalize spaces back to '+' in case a GET query parameter decoded '+' as space.
            String normalizedSign = signBase64.trim().replace(' ', '+');
            sigBytes = Base64.getDecoder().decode(normalizedSign);
        } catch (IllegalArgumentException e) {
            return new VerifyResult(VerifyStatus.SIGNATURE_MISMATCH, "sign Base64 解码失败");
        }

        try {
            String content = buildSignContent(params);
            Signature signature = Signature.getInstance(SIGN_ALGORITHM);
            signature.initVerify(publicKey);
            signature.update(content.getBytes(StandardCharsets.UTF_8));
            boolean ok = signature.verify(sigBytes);
            return ok
                    ? new VerifyResult(VerifyStatus.OK, "ok")
                    : new VerifyResult(VerifyStatus.SIGNATURE_MISMATCH, "RSA 签名校验不通过");
        } catch (Exception e) {
            return new VerifyResult(VerifyStatus.SIGNATURE_MISMATCH, e.getClass().getSimpleName());
        }
    }

    public static PrivateKey parsePrivateKey(String rawKey) throws Exception {
        byte[] keyBytes = decodeKeyMaterial(rawKey);
        KeyFactory kf = KeyFactory.getInstance("RSA");
        try {
            return kf.generatePrivate(new PKCS8EncodedKeySpec(keyBytes));
        } catch (InvalidKeySpecException pkcs8Ex) {
            // Fallback: wrap PKCS#1 RSAPrivateKey DER inside PKCS#8 PrivateKeyInfo
            byte[] pkcs8Bytes = wrapPkcs1InPkcs8(keyBytes);
            return kf.generatePrivate(new PKCS8EncodedKeySpec(pkcs8Bytes));
        }
    }

    public static PublicKey parsePublicKey(String rawKey) throws Exception {
        byte[] keyBytes = decodeKeyMaterial(rawKey);
        KeyFactory kf = KeyFactory.getInstance("RSA");
        return kf.generatePublic(new X509EncodedKeySpec(keyBytes));
    }

    private static byte[] decodeKeyMaterial(String rawKey) {
        String trimmed = rawKey.trim();
        if (trimmed.length() >= 2
                && ((trimmed.startsWith("\"") && trimmed.endsWith("\""))
                || (trimmed.startsWith("'") && trimmed.endsWith("'")))) {
            trimmed = trimmed.substring(1, trimmed.length() - 1);
        }
        String cleaned = trimmed
                .replace("\\n", "\n")
                .replace("\\r", "")
                .replaceAll("-----BEGIN [^-]+-----", "")
                .replaceAll("-----END [^-]+-----", "")
                .replaceAll("\\s+", "");
        return Base64.getDecoder().decode(cleaned);
    }

    private static byte[] wrapPkcs1InPkcs8(byte[] pkcs1Bytes) {
        byte[] octetLen = derLength(pkcs1Bytes.length);
        int innerLen = PKCS8_VERSION.length + RSA_ALG_ID.length + 1 + octetLen.length + pkcs1Bytes.length;
        byte[] seqLen = derLength(innerLen);

        ByteArrayOutputStream out = new ByteArrayOutputStream(1 + seqLen.length + innerLen);
        out.write(0x30);
        out.write(seqLen, 0, seqLen.length);
        out.write(PKCS8_VERSION, 0, PKCS8_VERSION.length);
        out.write(RSA_ALG_ID, 0, RSA_ALG_ID.length);
        out.write(0x04);
        out.write(octetLen, 0, octetLen.length);
        out.write(pkcs1Bytes, 0, pkcs1Bytes.length);
        return out.toByteArray();
    }

    private static byte[] derLength(int len) {
        if (len < 128) {
            return new byte[]{(byte) len};
        }
        ByteArrayOutputStream tmp = new ByteArrayOutputStream();
        int n = len;
        while (n > 0) {
            tmp.write(n & 0xFF);
            n >>>= 8;
        }
        byte[] bigEndian = tmp.toByteArray();
        byte[] out = new byte[1 + bigEndian.length];
        out[0] = (byte) (0x80 | bigEndian.length);
        for (int i = 0; i < bigEndian.length; i++) {
            out[1 + i] = bigEndian[bigEndian.length - 1 - i];
        }
        return out;
    }
}
