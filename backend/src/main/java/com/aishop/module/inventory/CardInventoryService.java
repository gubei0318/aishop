package com.aishop.module.inventory;

import com.aishop.common.BusinessException;
import com.aishop.common.ErrorCode;
import com.aishop.common.MaskUtils;
import com.aishop.module.catalog.mapper.BizProductSkuMapper;
import com.aishop.module.inventory.entity.BizCardInventory;
import com.aishop.module.inventory.mapper.BizCardInventoryMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class CardInventoryService {
    private static final int MAX_BATCH_LINES = 2000;

    private final BizCardInventoryMapper cardMapper;
    private final BizProductSkuMapper skuMapper;
    private final CardCryptoService cryptoService;

    public CardInventoryService(BizCardInventoryMapper cardMapper,
                                BizProductSkuMapper skuMapper,
                                CardCryptoService cryptoService) {
        this.cardMapper = cardMapper;
        this.skuMapper = skuMapper;
        this.cryptoService = cryptoService;
    }

    public record ImportResult(int importedCount, int skippedDuplicateCount, int failedCount) {}

    @Transactional(rollbackFor = Exception.class)
    public ImportResult batchImport(Long skuId, String rawText, String operator) {
        if (skuMapper.selectById(skuId) == null) {
            throw new BusinessException(ErrorCode.SKU_UNAVAILABLE);
        }
        List<String> lines = Arrays.stream(rawText.split("\\r?\\n"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
        if (lines.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "导入内容不能为空", 400);
        }
        if (lines.size() > MAX_BATCH_LINES) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "单批最多导入 " + MAX_BATCH_LINES + " 条卡密", 400);
        }

        int imported = 0;
        int skipped = 0;
        int failed = 0;
        Set<String> seenInBatch = new HashSet<>();

        for (String line : lines) {
            String hash = cryptoService.sha256Hex(line);
            if (!seenInBatch.add(hash)) {
                skipped++;
                continue;
            }
            Long exists = cardMapper.selectCount(new LambdaQueryWrapper<BizCardInventory>()
                    .eq(BizCardInventory::getSkuId, skuId)
                    .eq(BizCardInventory::getContentHash, hash));
            if (exists != null && exists > 0) {
                skipped++;
                continue;
            }
            try {
                BizCardInventory card = new BizCardInventory();
                card.setSkuId(skuId);
                card.setContentCipher(cryptoService.encrypt(line));
                card.setContentMask(MaskUtils.maskCard(line));
                card.setContentHash(hash);
                card.setKeyVersion(cryptoService.keyVersion());
                card.setStatus("AVAILABLE");
                card.setCreateBy(operator);
                cardMapper.insert(card);
                imported++;
            } catch (Exception e) {
                failed++;
            }
        }
        return new ImportResult(imported, skipped, failed);
    }

    @Transactional(rollbackFor = Exception.class)
    public void invalidateCard(Long cardId) {
        BizCardInventory card = cardMapper.selectById(cardId);
        if (card == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "卡密不存在", 404);
        }
        if (!"AVAILABLE".equals(card.getStatus())) {
            throw new BusinessException(ErrorCode.CARD_NOT_INVALIDATABLE);
        }
        card.setStatus("INVALID");
        cardMapper.updateById(card);
    }
}
