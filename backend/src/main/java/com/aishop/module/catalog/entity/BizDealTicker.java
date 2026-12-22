package com.aishop.module.catalog.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

@TableName("biz_deal_ticker")
public class BizDealTicker {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String maskedBuyer;
    private String actionText;
    private String productName;
    private String detailTag;
    private String sourceType;
    private Integer sortOrder;
    private Integer status;
    private LocalDateTime createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getMaskedBuyer() { return maskedBuyer; }
    public void setMaskedBuyer(String maskedBuyer) { this.maskedBuyer = maskedBuyer; }
    public String getActionText() { return actionText; }
    public void setActionText(String actionText) { this.actionText = actionText; }
    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }
    public String getDetailTag() { return detailTag; }
    public void setDetailTag(String detailTag) { this.detailTag = detailTag; }
    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
}
