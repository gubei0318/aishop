package com.aishop.module.catalog;

import com.aishop.common.*;
import com.aishop.config.AuthenticatedUser;
import com.aishop.module.catalog.entity.*;
import com.aishop.module.catalog.mapper.*;
import com.aishop.module.inventory.mapper.BizCardInventoryMapper;
import com.aishop.module.system.OperLog;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminCatalogController {
    private static final String SITE_CONFIG_CACHE_KEY = "cache:site_config:public";

    private final BizCategoryMapper categoryMapper;
    private final BizProductMapper productMapper;
    private final BizProductSkuMapper skuMapper;
    private final BizCardInventoryMapper cardMapper;
    private final BizSiteConfigMapper siteConfigMapper;
    private final BizDealTickerMapper tickerMapper;
    private final CacheStore cacheStore;

    public AdminCatalogController(BizCategoryMapper categoryMapper,
                                  BizProductMapper productMapper,
                                  BizProductSkuMapper skuMapper,
                                  BizCardInventoryMapper cardMapper,
                                  BizSiteConfigMapper siteConfigMapper,
                                  BizDealTickerMapper tickerMapper,
                                  CacheStore cacheStore) {
        this.categoryMapper = categoryMapper;
        this.productMapper = productMapper;
        this.skuMapper = skuMapper;
        this.cardMapper = cardMapper;
        this.siteConfigMapper = siteConfigMapper;
        this.tickerMapper = tickerMapper;
        this.cacheStore = cacheStore;
    }

    // === 分类 ===
    @GetMapping("/categories")
    @PreAuthorize("@ss.hasPermi('product:list')")
    public Result<List<BizCategory>> listCategories() {
        return Result.success(categoryMapper.selectList(new LambdaQueryWrapper<BizCategory>()
                .orderByAsc(BizCategory::getSortOrder)));
    }

    @PostMapping("/categories")
    @PreAuthorize("@ss.hasPermi('category:edit')")
    @OperLog(title = "新增分类", businessType = "INSERT")
    public Result<BizCategory> createCategory(@RequestBody BizCategory cat) {
        if (!HtmlSanitizer.isSafeUrl(cat.getIconUrl())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "图标 URL 不合法", 400);
        }
        cat.setId(null);
        categoryMapper.insert(cat);
        return Result.success(cat);
    }

    @PutMapping("/categories")
    @PreAuthorize("@ss.hasPermi('category:edit')")
    @OperLog(title = "修改分类", businessType = "UPDATE")
    public Result<BizCategory> updateCategory(@RequestBody BizCategory cat) {
        if (!HtmlSanitizer.isSafeUrl(cat.getIconUrl())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "图标 URL 不合法", 400);
        }
        categoryMapper.updateById(cat);
        return Result.success(cat);
    }

    @DeleteMapping("/categories/{id}")
    @PreAuthorize("@ss.hasPermi('category:edit')")
    @OperLog(title = "删除分类", businessType = "DELETE")
    public Result<Void> deleteCategory(@PathVariable Long id) {
        categoryMapper.deleteById(id);
        return Result.success();
    }

    // === 商品 ===
    @GetMapping("/products")
    @PreAuthorize("@ss.hasPermi('product:list')")
    public Result<List<Map<String, Object>>> listProducts() {
        List<BizProduct> products = productMapper.selectList(new LambdaQueryWrapper<BizProduct>()
                .orderByAsc(BizProduct::getSortOrder).orderByAsc(BizProduct::getId));
        List<Map<String, Object>> out = new ArrayList<>();
        for (BizProduct p : products) {
            List<BizProductSku> skus = skuMapper.selectList(new LambdaQueryWrapper<BizProductSku>()
                    .eq(BizProductSku::getProductId, p.getId())
                    .orderByAsc(BizProductSku::getSortOrder));
            List<Map<String, Object>> skuMaps = new ArrayList<>();
            for (BizProductSku s : skus) {
                Map<String, Object> sm = new LinkedHashMap<>();
                sm.put("id", s.getId());
                sm.put("productId", s.getProductId());
                sm.put("skuName", s.getSkuName());
                sm.put("billingCycle", s.getBillingCycle());
                sm.put("price", s.getPrice());
                sm.put("maxPerOrder", s.getMaxPerOrder());
                sm.put("isDefault", s.getIsDefault());
                sm.put("status", s.getStatus());
                sm.put("availableStock", cardMapper.countAvailableBySku(s.getId()));
                skuMaps.add(sm);
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", p.getId());
            m.put("categoryId", p.getCategoryId());
            m.put("cardVariant", p.getCardVariant());
            m.put("title", p.getTitle());
            m.put("subtitle", p.getSubtitle());
            m.put("iconUrl", p.getIconUrl());
            m.put("region", p.getRegion());
            m.put("badgeText", p.getBadgeText());
            m.put("tagsJson", p.getTagsJson());
            m.put("highlightsJson", p.getHighlightsJson());
            m.put("description", p.getDescription());
            m.put("notice", p.getNotice());
            m.put("salesCount", p.getSalesCount());
            m.put("sortOrder", p.getSortOrder());
            m.put("status", p.getStatus());
            m.put("skus", skuMaps);
            out.add(m);
        }
        return Result.success(out);
    }

    @PostMapping("/products")
    @PreAuthorize("@ss.hasPermi('product:edit')")
    @OperLog(title = "新增商品", businessType = "INSERT")
    public Result<BizProduct> createProduct(@RequestBody BizProduct p, @AuthenticationPrincipal AuthenticatedUser user) {
        if (!HtmlSanitizer.isSafeUrl(p.getIconUrl())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "图标 URL 不合法", 400);
        }
        p.setId(null);
        p.setDescription(HtmlSanitizer.sanitize(p.getDescription()));
        p.setNotice(HtmlSanitizer.sanitize(p.getNotice()));
        p.setCreateBy(user.username());
        productMapper.insert(p);
        return Result.success(p);
    }

    @PutMapping("/products")
    @PreAuthorize("@ss.hasPermi('product:edit')")
    @OperLog(title = "修改商品", businessType = "UPDATE")
    public Result<BizProduct> updateProduct(@RequestBody BizProduct p, @AuthenticationPrincipal AuthenticatedUser user) {
        if (!HtmlSanitizer.isSafeUrl(p.getIconUrl())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "图标 URL 不合法", 400);
        }
        p.setDescription(HtmlSanitizer.sanitize(p.getDescription()));
        p.setNotice(HtmlSanitizer.sanitize(p.getNotice()));
        p.setUpdateBy(user.username());
        productMapper.updateById(p);
        return Result.success(p);
    }

    @DeleteMapping("/products/{id}")
    @PreAuthorize("@ss.hasPermi('product:edit')")
    @OperLog(title = "删除商品", businessType = "DELETE")
    public Result<Void> deleteProduct(@PathVariable Long id) {
        productMapper.deleteById(id);
        return Result.success();
    }

    // === SKU ===
    @PostMapping("/skus")
    @PreAuthorize("@ss.hasPermi('product:edit')")
    @OperLog(title = "新增SKU", businessType = "INSERT")
    public Result<BizProductSku> createSku(@RequestBody BizProductSku sku) {
        sku.setId(null);
        skuMapper.insert(sku);
        return Result.success(sku);
    }

    @PutMapping("/skus")
    @PreAuthorize("@ss.hasPermi('product:edit')")
    @OperLog(title = "修改SKU", businessType = "UPDATE")
    public Result<BizProductSku> updateSku(@RequestBody BizProductSku sku) {
        skuMapper.updateById(sku);
        return Result.success(sku);
    }

    // === 站点配置 ===
    @GetMapping("/site-config")
    @PreAuthorize("@ss.hasPermi('config:edit')")
    public Result<List<BizSiteConfig>> listSiteConfig() {
        return Result.success(siteConfigMapper.selectList(new LambdaQueryWrapper<BizSiteConfig>()
                .orderByAsc(BizSiteConfig::getId)));
    }

    @PutMapping("/site-config")
    @PreAuthorize("@ss.hasPermi('config:edit')")
    @OperLog(title = "更新站点配置", businessType = "UPDATE")
    public Result<Void> updateSiteConfig(@Valid @RequestBody List<BizSiteConfig> configs,
                                         @AuthenticationPrincipal AuthenticatedUser user) {
        for (BizSiteConfig c : configs) {
            if ((c.getConfigKey().endsWith("_url") || c.getConfigKey().contains("url"))
                    && !HtmlSanitizer.isSafeUrl(c.getConfigValue())) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "仅允许 https:// 或同源相对路径 URL: " + c.getConfigKey(), 400);
            }
            BizSiteConfig existing = siteConfigMapper.selectOne(new LambdaQueryWrapper<BizSiteConfig>()
                    .eq(BizSiteConfig::getConfigKey, c.getConfigKey()));
            if (existing != null) {
                existing.setConfigValue(c.getConfigValue());
                existing.setUpdateBy(user.username());
                siteConfigMapper.updateById(existing);
            } else {
                c.setId(null);
                c.setUpdateBy(user.username());
                siteConfigMapper.insert(c);
            }
        }
        cacheStore.delete(SITE_CONFIG_CACHE_KEY);
        return Result.success();
    }

    // === 实时成交播报 ===
    @GetMapping("/ticker")
    @PreAuthorize("@ss.hasPermi('config:edit')")
    public Result<List<BizDealTicker>> listTicker() {
        return Result.success(tickerMapper.selectList(new LambdaQueryWrapper<BizDealTicker>()
                .orderByDesc(BizDealTicker::getId)));
    }

    @PostMapping("/ticker")
    @PreAuthorize("@ss.hasPermi('config:edit')")
    @OperLog(title = "新增播报", businessType = "INSERT")
    public Result<BizDealTicker> createTicker(@RequestBody BizDealTicker t) {
        t.setId(null);
        t.setSourceType("CURATED");
        tickerMapper.insert(t);
        return Result.success(t);
    }

    @DeleteMapping("/ticker/{id}")
    @PreAuthorize("@ss.hasPermi('config:edit')")
    @OperLog(title = "删除播报", businessType = "DELETE")
    public Result<Void> deleteTicker(@PathVariable Long id) {
        tickerMapper.deleteById(id);
        return Result.success();
    }
}
