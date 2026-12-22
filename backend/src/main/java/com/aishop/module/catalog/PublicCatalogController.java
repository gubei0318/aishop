package com.aishop.module.catalog;

import com.aishop.common.*;
import com.aishop.module.auth.CaptchaService;
import com.aishop.module.catalog.entity.*;
import com.aishop.module.catalog.mapper.*;
import com.aishop.module.inventory.mapper.BizCardInventoryMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.*;

@RestController
@RequestMapping("/api/v1/public")
public class PublicCatalogController {
    private static final String SITE_CONFIG_CACHE_KEY = "cache:site_config:public";

    private final BizCategoryMapper categoryMapper;
    private final BizProductMapper productMapper;
    private final BizProductSkuMapper skuMapper;
    private final BizCardInventoryMapper cardMapper;
    private final BizSiteConfigMapper siteConfigMapper;
    private final BizDealTickerMapper tickerMapper;
    private final CaptchaService captchaService;
    private final CacheStore cacheStore;
    private final RateLimiterService rateLimiter;
    private final ObjectMapper objectMapper;

    public PublicCatalogController(BizCategoryMapper categoryMapper,
                                   BizProductMapper productMapper,
                                   BizProductSkuMapper skuMapper,
                                   BizCardInventoryMapper cardMapper,
                                   BizSiteConfigMapper siteConfigMapper,
                                   BizDealTickerMapper tickerMapper,
                                   CaptchaService captchaService,
                                   CacheStore cacheStore,
                                   RateLimiterService rateLimiter,
                                   ObjectMapper objectMapper) {
        this.categoryMapper = categoryMapper;
        this.productMapper = productMapper;
        this.skuMapper = skuMapper;
        this.cardMapper = cardMapper;
        this.siteConfigMapper = siteConfigMapper;
        this.tickerMapper = tickerMapper;
        this.captchaService = captchaService;
        this.cacheStore = cacheStore;
        this.rateLimiter = rateLimiter;
        this.objectMapper = objectMapper;
    }

    public record TagVO(String label, String color) {}
    public record TutorialStepVO(String step, String title, String desc) {}
    public record SkuVO(Long id, String skuName, String billingCycle, BigDecimal price,
                        int maxPerOrder, boolean isDefault, int availableStock) {}
    public record ProductCardVO(Long id, Long categoryId, String categoryCode, String categoryName,
                                String cardVariant, String title, String subtitle, String iconUrl,
                                String region, String badgeText, List<TagVO> tags, List<String> highlights,
                                int salesCount, Long defaultSkuId, BigDecimal price, int availableStock,
                                int maxPerOrder, String billingCycle) {}
    public record ProductDetailVO(Long id, String groupType, String categoryCode, String categoryName,
                                  String cardVariant, String title, String subtitle, String iconUrl,
                                  String region, String badgeText, List<TagVO> tags, List<String> highlights,
                                  String description, String notice, List<TutorialStepVO> tutorial,
                                  int salesCount, List<SkuVO> skus) {}

    @GetMapping("/site-config")
    public Result<Map<String, String>> siteConfig() {
        String cached = cacheStore.get(SITE_CONFIG_CACHE_KEY);
        if (cached != null) {
            try {
                Map<String, String> map = objectMapper.readValue(cached, new TypeReference<>() {});
                return Result.success(map);
            } catch (Exception ignored) {}
        }
        List<BizSiteConfig> rows = siteConfigMapper.selectList(new LambdaQueryWrapper<BizSiteConfig>()
                .eq(BizSiteConfig::getIsPublic, 1));
        Map<String, String> result = new LinkedHashMap<>();
        for (BizSiteConfig r : rows) {
            result.put(r.getConfigKey(), r.getConfigValue());
        }
        try {
            cacheStore.set(SITE_CONFIG_CACHE_KEY, objectMapper.writeValueAsString(result), Duration.ofMinutes(10));
        } catch (Exception ignored) {}
        return Result.success(result);
    }

    @GetMapping("/categories")
    public Result<List<BizCategory>> categories(@RequestParam(required = false) String groupType) {
        List<BizCategory> list = categoryMapper.selectList(new LambdaQueryWrapper<BizCategory>()
                .eq(BizCategory::getStatus, 1)
                .eq(groupType != null && !groupType.isBlank(), BizCategory::getGroupType, groupType)
                .orderByAsc(BizCategory::getSortOrder));
        return Result.success(list);
    }

    @GetMapping("/products")
    public Result<PageResult<ProductCardVO>> products(
            @RequestParam(required = false) String categoryCode,
            @RequestParam(required = false) String groupType,
            @RequestParam(required = false) String billingCycle,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "9") int pageSize) {
        int safeSize = Math.min(Math.max(pageSize, 1), 50);
        int safePage = Math.max(pageNum, 1);

        List<BizCategory> allCats = categoryMapper.selectList(new LambdaQueryWrapper<BizCategory>()
                .eq(BizCategory::getStatus, 1));
        Map<Long, BizCategory> catById = new HashMap<>();
        Set<Long> matchedCatIds = new HashSet<>();
        for (BizCategory c : allCats) {
            catById.put(c.getId(), c);
            boolean matchCode = categoryCode == null || categoryCode.isBlank() || categoryCode.equalsIgnoreCase("all")
                    || c.getCode().equalsIgnoreCase(categoryCode);
            boolean matchGroup = groupType == null || groupType.isBlank()
                    || c.getGroupType().equalsIgnoreCase(groupType);
            if (matchCode && matchGroup) matchedCatIds.add(c.getId());
        }

        if (matchedCatIds.isEmpty()) {
            return Result.success(PageResult.of(List.of(), 0, safePage, safeSize));
        }

        List<BizProduct> prods = productMapper.selectList(new LambdaQueryWrapper<BizProduct>()
                .eq(BizProduct::getStatus, 1)
                .in(BizProduct::getCategoryId, matchedCatIds)
                .orderByAsc(BizProduct::getSortOrder)
                .orderByAsc(BizProduct::getId));

        List<ProductCardVO> cards = new ArrayList<>();
        for (BizProduct p : prods) {
            List<BizProductSku> skus = skuMapper.selectList(new LambdaQueryWrapper<BizProductSku>()
                    .eq(BizProductSku::getProductId, p.getId())
                    .eq(BizProductSku::getStatus, 1)
                    .orderByDesc(BizProductSku::getIsDefault)
                    .orderByAsc(BizProductSku::getSortOrder));
            if (skus.isEmpty()) continue;

            BizProductSku chosen;
            if (billingCycle != null && !billingCycle.isBlank() && !billingCycle.equalsIgnoreCase("all")) {
                Optional<BizProductSku> match = skus.stream()
                        .filter(s -> billingCycle.equalsIgnoreCase(s.getBillingCycle()))
                        .findFirst();
                if (match.isEmpty()) continue;
                chosen = match.get();
            } else {
                chosen = skus.get(0);
            }

            int stock = cardMapper.countAvailableBySku(chosen.getId());
            BizCategory cat = catById.get(p.getCategoryId());
            cards.add(new ProductCardVO(
                    p.getId(), p.getCategoryId(),
                    cat == null ? "" : cat.getCode(),
                    cat == null ? "" : cat.getName(),
                    p.getCardVariant(), p.getTitle(), p.getSubtitle(), p.getIconUrl(), p.getRegion(),
                    p.getBadgeText(), parseTags(p.getTagsJson()), parseStrings(p.getHighlightsJson()),
                    p.getSalesCount() == null ? 0 : p.getSalesCount(),
                    chosen.getId(), chosen.getPrice(), stock,
                    chosen.getMaxPerOrder() == null ? 10 : chosen.getMaxPerOrder(),
                    chosen.getBillingCycle()
            ));
        }

        int total = cards.size();
        int maxPage = Math.max(1, (int) Math.ceil((double) total / safeSize));
        int clampedPage = Math.min(safePage, maxPage);
        int from = (clampedPage - 1) * safeSize;
        int to = Math.min(from + safeSize, total);
        List<ProductCardVO> slice = from >= total ? List.of() : cards.subList(from, to);
        return Result.success(PageResult.of(slice, total, clampedPage, safeSize));
    }

    @GetMapping("/products/{id}")
    public Result<ProductDetailVO> productDetail(@PathVariable Long id) {
        BizProduct p = productMapper.selectById(id);
        if (p == null || p.getStatus() == null || p.getStatus() != 1) {
            throw new BusinessException(ErrorCode.PRODUCT_UNAVAILABLE);
        }
        BizCategory cat = categoryMapper.selectById(p.getCategoryId());
        List<BizProductSku> skus = skuMapper.selectList(new LambdaQueryWrapper<BizProductSku>()
                .eq(BizProductSku::getProductId, p.getId())
                .eq(BizProductSku::getStatus, 1)
                .orderByDesc(BizProductSku::getIsDefault)
                .orderByAsc(BizProductSku::getSortOrder));
        List<SkuVO> skuVos = skus.stream().map(s -> new SkuVO(
                s.getId(), s.getSkuName(), s.getBillingCycle(), s.getPrice(),
                s.getMaxPerOrder() == null ? 10 : s.getMaxPerOrder(),
                Integer.valueOf(1).equals(s.getIsDefault()),
                cardMapper.countAvailableBySku(s.getId())
        )).toList();

        return Result.success(new ProductDetailVO(
                p.getId(),
                cat == null ? "AI_TOOL" : cat.getGroupType(),
                cat == null ? "" : cat.getCode(),
                cat == null ? "" : cat.getName(),
                p.getCardVariant(), p.getTitle(), p.getSubtitle(), p.getIconUrl(), p.getRegion(),
                p.getBadgeText(), parseTags(p.getTagsJson()), parseStrings(p.getHighlightsJson()),
                HtmlSanitizer.sanitize(p.getDescription()),
                HtmlSanitizer.sanitize(p.getNotice()),
                parseTutorial(p.getTutorialJson()),
                p.getSalesCount() == null ? 0 : p.getSalesCount(),
                skuVos
        ));
    }

    @GetMapping("/ticker")
    public Result<List<BizDealTicker>> ticker() {
        List<BizDealTicker> list = tickerMapper.selectList(new LambdaQueryWrapper<BizDealTicker>()
                .eq(BizDealTicker::getStatus, 1)
                .orderByDesc(BizDealTicker::getId)
                .last("LIMIT 20"));
        return Result.success(list);
    }

    @GetMapping("/captcha")
    public Result<CaptchaService.CaptchaVO> captcha(HttpServletRequest req) {
        rateLimiter.checkLimit("captcha:ip:" + req.getRemoteAddr(), 20, Duration.ofMinutes(1));
        return Result.success(captchaService.generate());
    }

    private List<TagVO> parseTags(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    private List<String> parseStrings(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    private List<TutorialStepVO> parseTutorial(String json) {
        if (json != null && !json.isBlank()) {
            try {
                List<TutorialStepVO> steps = objectMapper.readValue(json, new TypeReference<>() {});
                if (!steps.isEmpty()) return steps;
            } catch (Exception ignored) {}
        }
        return List.of(
                new TutorialStepVO("01", "获取账号", "支付成功后自动发放账号或兑换码。"),
                new TutorialStepVO("02", "登录使用", "前往对应官网输入凭证并按说明完成登录。"),
                new TutorialStepVO("03", "开始使用", "确认权益生效即可开始使用。")
        );
    }
}
