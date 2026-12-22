package com.aishop.module.inventory.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

@TableName("biz_card_inventory")
public class BizCardInventory {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long skuId;
    private String contentCipher;
    private String contentMask;
    private String contentHash;
    private String keyVersion;
    private String status;
    private Long lockedOrderId;
    private LocalDateTime lockedUntil;
    private Long soldOrderId;
    private LocalDateTime soldTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private String createBy;
    @TableLogic
    private Integer deleted;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getSkuId() { return skuId; }
    public void setSkuId(Long skuId) { this.skuId = skuId; }
    public String getContentCipher() { return contentCipher; }
    public void setContentCipher(String contentCipher) { this.contentCipher = contentCipher; }
    public String getContentMask() { return contentMask; }
    public void setContentMask(String contentMask) { this.contentMask = contentMask; }
    public String getContentHash() { return contentHash; }
    public void setContentHash(String contentHash) { this.contentHash = contentHash; }
    public String getKeyVersion() { return keyVersion; }
    public void setKeyVersion(String keyVersion) { this.keyVersion = keyVersion; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getLockedOrderId() { return lockedOrderId; }
    public void setLockedOrderId(Long lockedOrderId) { this.lockedOrderId = lockedOrderId; }
    public LocalDateTime getLockedUntil() { return lockedUntil; }
    public void setLockedUntil(LocalDateTime lockedUntil) { this.lockedUntil = lockedUntil; }
    public Long getSoldOrderId() { return soldOrderId; }
    public void setSoldOrderId(Long soldOrderId) { this.soldOrderId = soldOrderId; }
    public LocalDateTime getSoldTime() { return soldTime; }
    public void setSoldTime(LocalDateTime soldTime) { this.soldTime = soldTime; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
    public LocalDateTime getUpdateTime() { return updateTime; }
    public void setUpdateTime(LocalDateTime updateTime) { this.updateTime = updateTime; }
    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }
}
