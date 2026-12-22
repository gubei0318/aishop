package com.aishop.module.inventory;

import com.aishop.common.PageResult;
import com.aishop.common.Result;
import com.aishop.config.AuthenticatedUser;
import com.aishop.module.inventory.entity.BizCardInventory;
import com.aishop.module.inventory.mapper.BizCardInventoryMapper;
import com.aishop.module.system.OperLog;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/cards")
public class AdminCardController {
    private final BizCardInventoryMapper cardMapper;
    private final CardInventoryService cardService;

    public AdminCardController(BizCardInventoryMapper cardMapper, CardInventoryService cardService) {
        this.cardMapper = cardMapper;
        this.cardService = cardService;
    }

    public record CardListVO(Long id, Long skuId, String contentMask, String keyVersion, String status,
                             Long lockedOrderId, Long soldOrderId, LocalDateTime createTime) {}

    public record ImportCardRequest(
            @NotNull(message = "请选择 SKU") Long skuId,
            @NotBlank(message = "请填写卡密内容") String rawText) {}

    @GetMapping
    @PreAuthorize("@ss.hasPermi('card:list')")
    public Result<PageResult<CardListVO>> list(
            @RequestParam(required = false) Long skuId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        int safeSize = Math.min(Math.max(pageSize, 1), 100);
        LambdaQueryWrapper<BizCardInventory> qw = new LambdaQueryWrapper<BizCardInventory>()
                .eq(skuId != null, BizCardInventory::getSkuId, skuId)
                .eq(status != null && !status.isBlank(), BizCardInventory::getStatus, status)
                .orderByDesc(BizCardInventory::getId);
        Page<BizCardInventory> page = cardMapper.selectPage(new Page<>(pageNum, safeSize), qw);
        List<CardListVO> vos = page.getRecords().stream()
                .map(c -> new CardListVO(c.getId(), c.getSkuId(), c.getContentMask(), c.getKeyVersion(),
                        c.getStatus(), c.getLockedOrderId(), c.getSoldOrderId(), c.getCreateTime()))
                .toList();
        return Result.success(PageResult.of(vos, page.getTotal(), pageNum, safeSize));
    }

    @PostMapping("/import")
    @PreAuthorize("@ss.hasPermi('card:import')")
    @OperLog(title = "卡密批量导入", businessType = "IMPORT")
    public Result<CardInventoryService.ImportResult> importCards(
            @Valid @RequestBody ImportCardRequest req,
            @AuthenticationPrincipal AuthenticatedUser user) {
        return Result.success(cardService.batchImport(req.skuId(), req.rawText(), user.username()));
    }

    @PutMapping("/{id}/invalid")
    @PreAuthorize("@ss.hasPermi('card:invalid')")
    @OperLog(title = "作废卡密", businessType = "UPDATE")
    public Result<Void> invalidate(@PathVariable Long id) {
        cardService.invalidateCard(id);
        return Result.success();
    }
}
