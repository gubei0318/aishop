package com.aishop.module.order;

import com.aishop.common.BusinessException;
import com.aishop.common.ErrorCode;
import com.aishop.common.MaskUtils;
import com.aishop.common.Result;
import com.aishop.config.AuthenticatedUser;
import com.aishop.module.order.entity.BizOrder;
import com.aishop.module.order.mapper.BizOrderMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {
    private final OrderService orderService;
    private final BizOrderMapper orderMapper;

    public OrderController(OrderService orderService, BizOrderMapper orderMapper) {
        this.orderService = orderService;
        this.orderMapper = orderMapper;
    }

    public record CreateOrderRequest(
            @NotNull(message = "请选择商品规格") Long skuId,
            @Min(value = 1, message = "数量至少为 1") int quantity,
            @NotBlank(message = "请输入手机号") String contactPhone,
            boolean consentAccepted) {}

    public record LookupRequest(
            @NotBlank(message = "请输入手机号") String phone,
            String orderNo,
            @NotBlank(message = "请获取验证码") String captchaId,
            @NotBlank(message = "请输入验证码") String captchaCode) {}

    public record RevealRequest(String lookupToken, String pollToken) {}

    @PostMapping
    public Result<OrderService.CreateOrderVO> create(
            @Valid @RequestBody CreateOrderRequest req,
            @RequestHeader(value = "Idempotency-Key", required = false) String idemKey,
            @AuthenticationPrincipal AuthenticatedUser user,
            HttpServletRequest http) {
        Long memberId = user != null ? user.id() : null;
        return Result.success(orderService.createOrder(
                req.skuId(), req.quantity(), req.contactPhone(), req.consentAccepted(),
                memberId, http.getRemoteAddr(), idemKey));
    }

    @GetMapping("/{orderNo}/status")
    public Result<OrderService.OrderStatusVO> status(
            @PathVariable String orderNo,
            @RequestParam(required = false) String pollToken,
            @AuthenticationPrincipal AuthenticatedUser user) {
        Long memberId = user != null ? user.id() : null;
        return Result.success(orderService.getOrderStatus(orderNo, pollToken, memberId));
    }

    @PostMapping("/lookup")
    public Result<OrderService.OrderLookupVO> lookup(@Valid @RequestBody LookupRequest req, HttpServletRequest http) {
        return Result.success(orderService.lookupByPhone(
                req.phone(), req.orderNo(), req.captchaId(), req.captchaCode(), http.getRemoteAddr()));
    }

    @PostMapping("/{orderNo}/reveal")
    public Result<OrderService.RevealVO> reveal(
            @PathVariable String orderNo,
            @RequestBody(required = false) RevealRequest req,
            @AuthenticationPrincipal AuthenticatedUser user) {
        Long memberId = user != null ? user.id() : null;
        String lookup = req == null ? null : req.lookupToken();
        String poll = req == null ? null : req.pollToken();
        return Result.success(orderService.revealCards(orderNo, lookup, poll, memberId));
    }

    @GetMapping("/my")
    public Result<List<Map<String, Object>>> myOrders(@AuthenticationPrincipal AuthenticatedUser user) {
        if (user == null) throw new BusinessException(ErrorCode.UNAUTHORIZED, ErrorCode.UNAUTHORIZED.getMsg(), 401);
        List<BizOrder> list = orderMapper.selectList(new LambdaQueryWrapper<BizOrder>()
                .eq(BizOrder::getMemberId, user.id())
                .orderByDesc(BizOrder::getCreateTime));
        return Result.success(list.stream().map(o -> Map.<String, Object>of(
                "orderNo", o.getOrderNo(),
                "productTitle", o.getProductTitle(),
                "skuName", o.getSkuName(),
                "quantity", o.getQuantity(),
                "totalAmount", o.getTotalAmount(),
                "status", o.getStatus(),
                "maskedPhone", MaskUtils.maskPhone(o.getContactPhone()),
                "createTime", o.getCreateTime()
        )).toList());
    }
}
