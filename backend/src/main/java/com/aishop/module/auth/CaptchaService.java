package com.aishop.module.auth;

import com.aishop.common.BusinessException;
import com.aishop.common.CacheStore;
import com.aishop.common.ErrorCode;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;

@Service
public class CaptchaService {
    private static final String CHARS = "23456789abcdefghjkmnpqrstuvwxyz";
    private static final int LENGTH = 4;
    private static final Duration TTL = Duration.ofSeconds(300);

    private final CacheStore cacheStore;
    private final SecureRandom random = new SecureRandom();

    public CaptchaService(CacheStore cacheStore) {
        this.cacheStore = cacheStore;
    }

    public record CaptchaVO(String captchaId, String imageBase64, long expiresIn) {}

    public CaptchaVO generate() {
        StringBuilder code = new StringBuilder(LENGTH);
        for (int i = 0; i < LENGTH; i++) {
            code.append(CHARS.charAt(random.nextInt(CHARS.length())));
        }
        String captchaId = UUID.randomUUID().toString().replace("-", "");
        cacheStore.set("captcha:" + captchaId, code.toString().toLowerCase(), TTL);
        String img = renderPngBase64(code.toString().toUpperCase());
        return new CaptchaVO(captchaId, "data:image/png;base64," + img, TTL.toSeconds());
    }

    public void verifyAndConsume(String captchaId, String inputCode) {
        if (captchaId == null || captchaId.isBlank() || inputCode == null || inputCode.isBlank()) {
            throw new BusinessException(ErrorCode.CAPTCHA_INVALID);
        }
        String expected = cacheStore.getAndDelete("captcha:" + captchaId.trim());
        if (expected == null || !expected.equalsIgnoreCase(inputCode.trim())) {
            throw new BusinessException(ErrorCode.CAPTCHA_INVALID);
        }
    }

    private String renderPngBase64(String text) {
        int w = 120, h = 42;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(255, 241, 242));
            g.fillRect(0, 0, w, h);

            // Noise lines
            for (int i = 0; i < 6; i++) {
                g.setColor(new Color(200 + random.nextInt(40), 150 + random.nextInt(60), 160 + random.nextInt(60)));
                g.drawLine(random.nextInt(w), random.nextInt(h), random.nextInt(w), random.nextInt(h));
            }

            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 24));
            for (int i = 0; i < text.length(); i++) {
                g.setColor(new Color(180 + random.nextInt(40), random.nextInt(40), 20 + random.nextInt(40)));
                int x = 16 + i * 24 + random.nextInt(4);
                int y = 28 + random.nextInt(6) - 2;
                g.drawString(String.valueOf(text.charAt(i)), x, y);
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(img, "png", out);
            return Base64.getEncoder().encodeToString(out.toByteArray());
        } catch (Exception e) {
            throw new IllegalStateException("Failed to render captcha", e);
        } finally {
            g.dispose();
        }
    }
}
