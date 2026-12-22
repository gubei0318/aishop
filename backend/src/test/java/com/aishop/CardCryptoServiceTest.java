package com.aishop;

import com.aishop.common.MaskUtils;
import com.aishop.module.inventory.CardCryptoService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CardCryptoServiceTest {
    private static final String KEY1 = Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes());
    private static final String KEY2 = Base64.getEncoder().encodeToString("fedcba9876543210fedcba9876543210".getBytes());

    @Test
    @DisplayName("REQ-SEC-002: AES-256-GCM 往返加解密且随机 IV 保证密文不同")
    void encryptDecryptRoundTrip() {
        CardCryptoService svc = new CardCryptoService(KEY1, "v1");
        String plain = "USER:alice@example.com----PASS:Secret#2026";
        String c1 = svc.encrypt(plain);
        String c2 = svc.encrypt(plain);
        assertThat(c1).isNotEqualTo(c2).doesNotContain("Secret#2026");
        assertThat(svc.decrypt(c1)).isEqualTo(plain);
        assertThat(svc.decrypt(c2)).isEqualTo(plain);
        assertThat(MaskUtils.maskCard(plain)).doesNotContain("Secret#2026").contains("****");
    }

    @Test
    @DisplayName("REQ-SEC-002: 错误密钥解密必须失败")
    void wrongKeyFails() {
        CardCryptoService s1 = new CardCryptoService(KEY1, "v1");
        CardCryptoService s2 = new CardCryptoService(KEY2, "v2");
        String cipher = s1.encrypt("CARD-KEY-12345");
        assertThatThrownBy(() -> s2.decrypt(cipher)).isInstanceOf(IllegalStateException.class);
    }
}
