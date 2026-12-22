package com.aishop.module.system;

import com.aishop.common.Result;
import com.aishop.module.catalog.entity.BizCategory;
import com.aishop.module.catalog.entity.BizProduct;
import com.aishop.module.catalog.entity.BizProductSku;
import com.aishop.module.catalog.mapper.BizCategoryMapper;
import com.aishop.module.catalog.mapper.BizProductMapper;
import com.aishop.module.catalog.mapper.BizProductSkuMapper;
import com.aishop.module.inventory.mapper.BizCardInventoryMapper;
import com.aishop.module.order.entity.BizOrder;
import com.aishop.module.order.mapper.BizOrderMapper;
import com.aishop.module.task.entity.BizTaskSubmission;
import com.aishop.module.task.mapper.BizTaskSubmissionMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/v1/admin/dashboard")
public class AdminDashboardController {
    private static final Set<String> PAID_STATUSES = Set.of("DELIVERED", "PAID", "PAID_NEED_MANUAL");

    private final BizOrderMapper orderMapper;
    private final BizCategoryMapper categoryMapper;
    private final BizProductMapper productMapper;
    private final BizProductSkuMapper skuMapper;
    private final BizCardInventoryMapper cardMapper;
    private final BizTaskSubmissionMapper subMapper;

    public AdminDashboardController(BizOrderMapper orderMapper,
                                    BizCategoryMapper categoryMapper,
                                    BizProductMapper productMapper,
                                    BizProductSkuMapper skuMapper,
                                    BizCardInventoryMapper cardMapper,
                                    BizTaskSubmissionMapper subMapper) {
        this.orderMapper = orderMapper;
        this.categoryMapper = categoryMapper;
        this.productMapper = productMapper;
        this.skuMapper = skuMapper;
        this.cardMapper = cardMapper;
        this.subMapper = subMapper;
    }

    @GetMapping({"/summary", "/sales-stats"})
    @PreAuthorize("@ss.hasPermi('dashboard:view')")
    public Result<Map<String, Object>> summary(@RequestParam(defaultValue = "7") int days) {
        int windowDays = (days == 30 || days == 0) ? days : 7;
        int chartDays = windowDays == 0 ? 14 : windowDays;
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime windowStart = windowDays == 0 ? null : LocalDate.now().minusDays(windowDays - 1L).atStartOfDay();

        List<BizCategory> categories = categoryMapper.selectList(new LambdaQueryWrapper<BizCategory>()
                .orderByAsc(BizCategory::getSortOrder));
        Map<Long, BizCategory> catMap = new HashMap<>();
        for (BizCategory c : categories) catMap.put(c.getId(), c);

        List<BizProduct> products = productMapper.selectList(new LambdaQueryWrapper<BizProduct>()
                .orderByAsc(BizProduct::getSortOrder).orderByAsc(BizProduct::getId));
        Map<Long, BizProduct> prodMap = new HashMap<>();
        for (BizProduct p : products) prodMap.put(p.getId(), p);

        List<BizProductSku> skus = skuMapper.selectList(new LambdaQueryWrapper<BizProductSku>()
                .eq(BizProductSku::getStatus, 1));
        Map<Long, Integer> prodStockMap = new HashMap<>();
        Map<Long, BigDecimal> prodPriceMap = new HashMap<>();
        List<Map<String, Object>> lowStockSkus = new ArrayList<>();
        int totalAvailableCards = 0;

        for (BizProductSku s : skus) {
            int stock = cardMapper.countAvailableBySku(s.getId());
            totalAvailableCards += stock;
            prodStockMap.merge(s.getProductId(), stock, Integer::sum);
            if (!prodPriceMap.containsKey(s.getProductId()) || Integer.valueOf(1).equals(s.getIsDefault())) {
                prodPriceMap.put(s.getProductId(), s.getPrice());
            }
            if (stock < 5) {
                BizProduct p = prodMap.get(s.getProductId());
                lowStockSkus.add(Map.of(
                        "skuId", s.getId(),
                        "productId", s.getProductId(),
                        "productTitle", p == null ? "" : p.getTitle(),
                        "skuName", s.getSkuName(),
                        "stock", stock
                ));
            }
        }

        List<BizOrder> allOrders = orderMapper.selectList(null);

        BigDecimal todayGmv = BigDecimal.ZERO;
        BigDecimal totalGmv = BigDecimal.ZERO;
        int totalSalesQuantity = 0;
        int todaySalesQuantity = 0;
        long deliveredCount = 0;
        long pendingPayCount = 0;
        long manualCount = 0;
        long refundedCount = 0;
        long expiredCount = 0;
        long paidOrdersCount = 0;

        Map<LocalDate, int[]> trendQtyOrders = new LinkedHashMap<>();
        Map<LocalDate, BigDecimal> trendAmount = new LinkedHashMap<>();
        for (int i = chartDays - 1; i >= 0; i--) {
            LocalDate d = LocalDate.now().minusDays(i);
            trendQtyOrders.put(d, new int[]{0, 0});
            trendAmount.put(d, BigDecimal.ZERO);
        }

        Map<Long, Integer> prodOrderQty = new HashMap<>();
        Map<Long, BigDecimal> prodRevenue = new HashMap<>();
        Map<Long, Integer> catQty = new HashMap<>();
        Map<Long, BigDecimal> catAmount = new HashMap<>();

        for (BizOrder o : allOrders) {
            String st = o.getStatus() == null ? "" : o.getStatus();
            if ("DELIVERED".equals(st)) deliveredCount++;
            else if ("PENDING_PAY".equals(st)) pendingPayCount++;
            else if ("PAID_NEED_MANUAL".equals(st)) manualCount++;
            else if ("REFUNDED".equals(st)) refundedCount++;
            else if ("EXPIRED".equals(st)) expiredCount++;

            if (!PAID_STATUSES.contains(st)) continue;

            LocalDateTime ts = o.getPayTime() != null ? o.getPayTime() : o.getCreateTime();
            int qty = o.getQuantity() == null ? 0 : o.getQuantity();
            BigDecimal amt = o.getTotalAmount() == null ? BigDecimal.ZERO : o.getTotalAmount();

            if (ts != null && !ts.isBefore(todayStart)) {
                todayGmv = todayGmv.add(amt);
                todaySalesQuantity += qty;
            }
            if (windowStart != null && ts != null && ts.isBefore(windowStart)) {
                continue;
            }

            paidOrdersCount++;
            totalGmv = totalGmv.add(amt);
            totalSalesQuantity += qty;
            prodOrderQty.merge(o.getProductId(), qty, Integer::sum);
            prodRevenue.merge(o.getProductId(), amt, BigDecimal::add);

            BizProduct p = prodMap.get(o.getProductId());
            if (p != null) {
                catQty.merge(p.getCategoryId(), qty, Integer::sum);
                catAmount.merge(p.getCategoryId(), amt, BigDecimal::add);
            }

            if (ts != null) {
                LocalDate d = ts.toLocalDate();
                if (trendQtyOrders.containsKey(d)) {
                    int[] qo = trendQtyOrders.get(d);
                    qo[0] += qty;
                    qo[1] += 1;
                    trendAmount.put(d, trendAmount.get(d).add(amt));
                }
            }
        }

        double deliveryRate = paidOrdersCount == 0 ? 100.0 :
                BigDecimal.valueOf(deliveredCount * 100.0 / paidOrdersCount)
                        .setScale(1, RoundingMode.HALF_UP).doubleValue();

        int catalogDisplaySales = products.stream()
                .mapToInt(p -> p.getSalesCount() == null ? 0 : p.getSalesCount())
                .sum();

        List<Map<String, Object>> trend = new ArrayList<>();
        for (Map.Entry<LocalDate, int[]> e : trendQtyOrders.entrySet()) {
            LocalDate d = e.getKey();
            trend.add(Map.of(
                    "date", d.toString().substring(5),
                    "quantity", e.getValue()[0],
                    "orders", e.getValue()[1],
                    "amount", trendAmount.get(d)
            ));
        }

        Map<Long, Integer> catProductCount = new HashMap<>();
        for (BizProduct p : products) {
            catProductCount.merge(p.getCategoryId(), 1, Integer::sum);
        }
        List<Map<String, Object>> categoryStats = new ArrayList<>();
        for (BizCategory c : categories) {
            int q = catQty.getOrDefault(c.getId(), 0);
            BigDecimal a = catAmount.getOrDefault(c.getId(), BigDecimal.ZERO);
            if (q > 0 || catProductCount.getOrDefault(c.getId(), 0) > 0) {
                categoryStats.add(Map.of(
                        "categoryId", c.getId(),
                        "categoryName", c.getName(),
                        "quantity", q,
                        "amount", a,
                        "productCount", catProductCount.getOrDefault(c.getId(), 0)
                ));
            }
        }
        categoryStats.sort((a, b) -> Integer.compare((int) b.get("quantity"), (int) a.get("quantity")));

        List<Map<String, Object>> productSalesTable = new ArrayList<>();
        for (BizProduct p : products) {
            BizCategory c = catMap.get(p.getCategoryId());
            int oq = prodOrderQty.getOrDefault(p.getId(), 0);
            BigDecimal rev = prodRevenue.getOrDefault(p.getId(), BigDecimal.ZERO);
            int ds = p.getSalesCount() == null ? 0 : p.getSalesCount();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("productId", p.getId());
            row.put("title", p.getTitle());
            row.put("iconUrl", p.getIconUrl() == null ? "" : p.getIconUrl());
            row.put("categoryId", p.getCategoryId());
            row.put("categoryName", c == null ? "" : c.getName());
            row.put("unitPrice", prodPriceMap.getOrDefault(p.getId(), BigDecimal.ZERO));
            row.put("orderQuantity", oq);
            row.put("displaySales", ds);
            row.put("availableStock", prodStockMap.getOrDefault(p.getId(), 0));
            row.put("revenue", rev);
            row.put("status", p.getStatus());
            productSalesTable.add(row);
        }
        productSalesTable.sort((a, b) -> {
            int cmp = Integer.compare((int) b.get("orderQuantity"), (int) a.get("orderQuantity"));
            return cmp != 0 ? cmp : Integer.compare((int) b.get("displaySales"), (int) a.get("displaySales"));
        });

        List<Map<String, Object>> topProducts = productSalesTable.stream().limit(10).toList();

        List<Map<String, Object>> orderStatusStats = List.of(
                Map.of("status", "DELIVERED", "label", "已自动发货", "count", deliveredCount),
                Map.of("status", "PENDING_PAY", "label", "待支付", "count", pendingPayCount),
                Map.of("status", "PAID_NEED_MANUAL", "label", "待人工补发", "count", manualCount),
                Map.of("status", "REFUNDED", "label", "已退款", "count", refundedCount),
                Map.of("status", "EXPIRED", "label", "已超时关闭", "count", expiredCount)
        );

        long pendingTasks = subMapper.selectCount(new LambdaQueryWrapper<BizTaskSubmission>()
                .eq(BizTaskSubmission::getAuditStatus, "PENDING"));

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("days", windowDays);
        resp.put("totalSalesQuantity", totalSalesQuantity);
        resp.put("todaySalesQuantity", todaySalesQuantity);
        resp.put("catalogDisplaySales", catalogDisplaySales);
        resp.put("todayGmv", todayGmv);
        resp.put("totalGmv", totalGmv);
        resp.put("totalOrders", allOrders.size());
        resp.put("paidOrdersCount", paidOrdersCount);
        resp.put("deliveredCount", deliveredCount);
        resp.put("pendingPayCount", pendingPayCount);
        resp.put("manualCount", manualCount);
        resp.put("refundedCount", refundedCount);
        resp.put("expiredCount", expiredCount);
        resp.put("pendingTaskCount", pendingTasks);
        resp.put("totalAvailableCards", totalAvailableCards);
        resp.put("deliveryRate", deliveryRate);
        resp.put("lowStockSkus", lowStockSkus);
        resp.put("trend", trend);
        resp.put("categoryStats", categoryStats);
        resp.put("topProducts", topProducts);
        resp.put("orderStatusStats", orderStatusStats);
        resp.put("productSalesTable", productSalesTable);
        return Result.success(resp);
    }
}
