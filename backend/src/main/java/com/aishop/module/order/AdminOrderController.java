package com.aishop.module.order;

import com.aishop.common.MaskUtils;
import com.aishop.common.PageResult;
import com.aishop.common.Result;
import com.aishop.module.order.entity.BizOrder;
import com.aishop.module.order.entity.BizOrderDelivery;
import com.aishop.module.order.mapper.BizOrderDeliveryMapper;
import com.aishop.module.order.mapper.BizOrderMapper;
import com.aishop.module.system.OperLog;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/orders")
public class AdminOrderController {
    private final BizOrderMapper orderMapper;
    private final BizOrderDeliveryMapper deliveryMapper;
    private final OrderService orderService;

    public AdminOrderController(BizOrderMapper orderMapper,
                                BizOrderDeliveryMapper deliveryMapper,
                                OrderService orderService) {
        this.orderMapper = orderMapper;
        this.deliveryMapper = deliveryMapper;
        this.orderService = orderService;
    }

    public record AdminOrderVO(Long id, String orderNo, String productTitle, String skuName, int quantity,
                               BigDecimal totalAmount, String maskedPhone, String status, String transactionId,
                               String refundReason, int deliveryCount, int totalViewCount,
                               LocalDateTime createTime, LocalDateTime payTime, LocalDateTime deliverTime) {}

    public record RefundRequest(@NotBlank(message = "请填写退款原因") String reason) {}

    @GetMapping
    @PreAuthorize("@ss.hasPermi('order:list')")
    public Result<PageResult<AdminOrderVO>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String orderNo,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        int safeSize = Math.min(Math.max(pageSize, 1), 100);
        LambdaQueryWrapper<BizOrder> qw = new LambdaQueryWrapper<BizOrder>()
                .eq(status != null && !status.isBlank(), BizOrder::getStatus, status)
                .eq(orderNo != null && !orderNo.isBlank(), BizOrder::getOrderNo, orderNo)
                .orderByDesc(BizOrder::getId);
        Page<BizOrder> page = orderMapper.selectPage(new Page<>(pageNum, safeSize), qw);
        List<AdminOrderVO> vos = page.getRecords().stream().map(o -> {
            List<BizOrderDelivery> ds = deliveryMapper.selectList(
                    new LambdaQueryWrapper<BizOrderDelivery>().eq(BizOrderDelivery::getOrderNo, o.getOrderNo()));
            int views = ds.stream().mapToInt(d -> d.getViewCount() == null ? 0 : d.getViewCount()).sum();
            return new AdminOrderVO(o.getId(), o.getOrderNo(), o.getProductTitle(), o.getSkuName(), o.getQuantity(),
                    o.getTotalAmount(), MaskUtils.maskPhone(o.getContactPhone()), o.getStatus(), o.getTransactionId(),
                    o.getRefundReason(), ds.size(), views, o.getCreateTime(), o.getPayTime(), o.getDeliverTime());
        }).toList();
        return Result.success(PageResult.of(vos, page.getTotal(), pageNum, safeSize));
    }

    @PostMapping("/{orderNo}/redeliver")
    @PreAuthorize("@ss.hasPermi('order:redeliver')")
    @OperLog(title = "人工补发订单", businessType = "REDELIVER")
    public Result<Void> redeliver(@PathVariable String orderNo) {
        orderService.manualRedeliver(orderNo);
        return Result.success();
    }

    @PostMapping("/{orderNo}/refund")
    @PreAuthorize("@ss.hasPermi('order:refund')")
    @OperLog(title = "人工退款登记", businessType = "REFUND")
    public Result<Void> refund(@PathVariable String orderNo, @Valid @RequestBody RefundRequest req) {
        orderService.manualRefund(orderNo, req.reason());
        return Result.success();
    }
}
