package com.aishop;

import com.aishop.common.CacheStore;
import com.aishop.config.JwtTokenProvider;
import com.aishop.module.auth.CaptchaService;
import com.aishop.module.inventory.CardInventoryService;
import com.aishop.module.order.OrderService;
import com.aishop.module.order.entity.BizOrderDelivery;
import com.aishop.module.order.mapper.BizOrderDeliveryMapper;
import com.aishop.module.task.entity.BizTask;
import com.aishop.module.task.entity.BizTaskSubmission;
import com.aishop.module.task.mapper.BizTaskMapper;
import com.aishop.module.task.mapper.BizTaskSubmissionMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityAndTaskIntegrationTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private JwtTokenProvider jwtProvider;
    @Autowired private CacheStore cacheStore;
    @Autowired private OrderService orderService;
    @Autowired private CardInventoryService cardService;
    @Autowired private BizOrderDeliveryMapper deliveryMapper;
    @Autowired private BizTaskMapper taskMapper;
    @Autowired private BizTaskSubmissionMapper subMapper;
    @Autowired private CaptchaService captchaService;

    @Test
    @DisplayName("REQ-AUTH-004: C端 member Token 访问管理后台被拦截 & operator 无权限导卡返回 403")
    void dualRealmAndRbacIsolation() throws Exception {
        String memberToken = jwtProvider.createMemberToken(1L, "demo_user");
        mockMvc.perform(get("/api/v1/admin/orders")
                        .header("Authorization", "Bearer " + memberToken))
                .andExpect(status().isUnauthorized());

        String opsToken = jwtProvider.createAdminToken(2L, "operator", Set.of("dashboard:view", "order:list"));
        mockMvc.perform(post("/api/v1/admin/cards/import")
                        .header("Authorization", "Bearer " + opsToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skuId\":1,\"rawText\":\"ABC-123\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("REQ-AUTH-005/006: 验证码单次消费、查单频控 429 & reveal 越权拦截/审计计数")
    void lookupRateLimitCaptchaAndRevealAudit() throws Exception {
        String captchaId = "cap-test-01";
        cacheStore.set("captcha:" + captchaId, "ab12", Duration.ofMinutes(5));

        // 1st valid lookup works
        mockMvc.perform(post("/api/v1/orders/lookup")
                        .with(req -> { req.setRemoteAddr("10.10.10.1"); return req; })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"13899990000\",\"captchaId\":\"cap-test-01\",\"captchaCode\":\"ab12\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        // Replay same captcha fails with 1005
        mockMvc.perform(post("/api/v1/orders/lookup")
                        .with(req -> { req.setRemoteAddr("10.10.10.1"); return req; })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"13899990000\",\"captchaId\":\"cap-test-01\",\"captchaCode\":\"ab12\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1005));

        // Exhaust IP rate limit (5/min)
        for (int i = 0; i < 4; i++) {
            cacheStore.set("captcha:cap-rl-" + i, "xy99", Duration.ofMinutes(5));
            mockMvc.perform(post("/api/v1/orders/lookup")
                    .with(req -> { req.setRemoteAddr("10.10.10.1"); return req; })
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"phone\":\"13899990000\",\"captchaId\":\"cap-rl-" + i + "\",\"captchaCode\":\"xy99\"}"));
        }
        mockMvc.perform(post("/api/v1/orders/lookup")
                        .with(req -> { req.setRemoteAddr("10.10.10.1"); return req; })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"13899990000\",\"captchaId\":\"cap-x\",\"captchaCode\":\"xy99\"}"))
                .andExpect(status().isTooManyRequests());

        // Cross-order reveal rejected
        mockMvc.perform(post("/api/v1/orders/999999999999999999/reveal")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lookupToken\":\"invalid-token\"}"))
                .andExpect(status().isNotFound());

        // Authorized reveal increments view_count
        cardService.batchImport(1L, "REVEAL-TEST-KEY-777", "test");
        OrderService.CreateOrderVO vo = orderService.createOrder(1L, 1, "13877776666", true, null, "10.10.10.99", null);
        mockMvc.perform(post("/api/v1/pay/mock/confirm/" + vo.orderNo())).andExpect(status().isOk());
        OrderService.RevealVO rev = orderService.revealCards(vo.orderNo(), null, vo.pollToken(), null);
        assertThat(rev.cards()).hasSize(1);
        BizOrderDelivery d = deliveryMapper.selectOne(new LambdaQueryWrapper<BizOrderDelivery>()
                .eq(BizOrderDelivery::getOrderNo, vo.orderNo()));
        assertThat(d.getViewCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("REQ-TASK-003/004/005: 伪造 PNG 魔数拦截、防重复提交 & 仅通过审核可返现")
    void taskUploadAndStateMachine() throws Exception {
        String memberToken = jwtProvider.createMemberToken(100L, "task_tester");
        MockMultipartFile fakePng = new MockMultipartFile(
                "file", "fake.png", "image/png", "<html><script>alert(1)</script></html>".getBytes());
        mockMvc.perform(multipart("/api/v1/tasks/upload").file(fakePng)
                        .header("Authorization", "Bearer " + memberToken))
                .andExpect(status().isBadRequest());

        BizTask task = new BizTask();
        task.setTitle("Test Cashback Task");
        task.setDescription("desc");
        task.setRewardAmount(new BigDecimal("10.00"));
        task.setQuota(5);
        task.setApprovedCount(0);
        task.setStatus("ACTIVE");
        taskMapper.insert(task);

        mockMvc.perform(post("/api/v1/tasks/" + task.getId() + "/submissions")
                        .header("Authorization", "Bearer " + memberToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"screenshotUrl\":\"/api/v1/public/assets/logo-brand.svg\",\"payoutNote\":\"wx\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        // Duplicate submit
        mockMvc.perform(post("/api/v1/tasks/" + task.getId() + "/submissions")
                        .header("Authorization", "Bearer " + memberToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"screenshotUrl\":\"/api/v1/public/assets/logo-brand.svg\",\"payoutNote\":\"wx\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(3002));

        // Payout before approve denied
        BizTaskSubmission sub = subMapper.selectOne(new LambdaQueryWrapper<BizTaskSubmission>()
                .eq(BizTaskSubmission::getTaskId, task.getId()).eq(BizTaskSubmission::getMemberId, 100L));
        String adminToken = jwtProvider.createAdminToken(1L, "admin", Set.of("*:*:*"));
        mockMvc.perform(put("/api/v1/admin/tasks/submissions/" + sub.getId() + "/payout")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(3003));
    }

    @Test
    @DisplayName("REQ-PROD-007: 下架/不存在商品返回 2001 & 同源资源含 CORP 头")
    void productNotFoundAndSameOriginAssetHeaders() throws Exception {
        mockMvc.perform(get("/api/v1/public/products/99999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(2001));

        mockMvc.perform(get("/api/v1/public/assets/logo-brand.svg"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cross-Origin-Resource-Policy", "same-origin"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));

        assertThat(captchaService.generate().imageBase64()).startsWith("data:image/png;base64,");
    }

    @Test
    @DisplayName("管理后台销售统计接口鉴权与完整聚合字段校验")
    void dashboardSalesStatsAuthorizationAndShape() throws Exception {
        String memberToken = jwtProvider.createMemberToken(1L, "demo_user");
        mockMvc.perform(get("/api/v1/admin/dashboard/summary?days=7")
                        .header("Authorization", "Bearer " + memberToken))
                .andExpect(status().isUnauthorized());

        String adminToken = jwtProvider.createAdminToken(1L, "admin", Set.of("*:*:*"));
        mockMvc.perform(get("/api/v1/admin/dashboard/summary?days=7")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.totalSalesQuantity").isNumber())
                .andExpect(jsonPath("$.data.trend").isArray())
                .andExpect(jsonPath("$.data.categoryStats").isArray())
                .andExpect(jsonPath("$.data.topProducts").isArray())
                .andExpect(jsonPath("$.data.productSalesTable").isArray())
                .andExpect(jsonPath("$.data.orderStatusStats").isArray());
    }

    @Test
    @DisplayName("数捷PAY异步回调端点免鉴权可访问且拒绝伪造签名")
    void shujieNotifyEndpointRejectsInvalidSignature() throws Exception {
        mockMvc.perform(get("/api/v1/pay/shujie/notify")
                        .param("pid", "1001")
                        .param("out_trade_no", "261222000000000001")
                        .param("trade_no", "SJFAKE001")
                        .param("trade_status", "TRADE_SUCCESS")
                        .param("money", "10.00")
                        .param("sign", "invalid-signature")
                        .param("sign_type", "RSA"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN))
                .andExpect(content().string("fail"));
    }
}
