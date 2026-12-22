package com.aishop.module.task.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

@TableName("biz_task_submission")
public class BizTaskSubmission {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long taskId;
    private Long memberId;
    private String screenshotUrl;
    private String payoutNote;
    private String auditStatus;
    private String rejectReason;
    private String auditBy;
    private LocalDateTime auditTime;
    private String payoutStatus;
    private String payoutBy;
    private LocalDateTime payoutTime;
    private String payoutRemark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }
    public Long getMemberId() { return memberId; }
    public void setMemberId(Long memberId) { this.memberId = memberId; }
    public String getScreenshotUrl() { return screenshotUrl; }
    public void setScreenshotUrl(String screenshotUrl) { this.screenshotUrl = screenshotUrl; }
    public String getPayoutNote() { return payoutNote; }
    public void setPayoutNote(String payoutNote) { this.payoutNote = payoutNote; }
    public String getAuditStatus() { return auditStatus; }
    public void setAuditStatus(String auditStatus) { this.auditStatus = auditStatus; }
    public String getRejectReason() { return rejectReason; }
    public void setRejectReason(String rejectReason) { this.rejectReason = rejectReason; }
    public String getAuditBy() { return auditBy; }
    public void setAuditBy(String auditBy) { this.auditBy = auditBy; }
    public LocalDateTime getAuditTime() { return auditTime; }
    public void setAuditTime(LocalDateTime auditTime) { this.auditTime = auditTime; }
    public String getPayoutStatus() { return payoutStatus; }
    public void setPayoutStatus(String payoutStatus) { this.payoutStatus = payoutStatus; }
    public String getPayoutBy() { return payoutBy; }
    public void setPayoutBy(String payoutBy) { this.payoutBy = payoutBy; }
    public LocalDateTime getPayoutTime() { return payoutTime; }
    public void setPayoutTime(LocalDateTime payoutTime) { this.payoutTime = payoutTime; }
    public String getPayoutRemark() { return payoutRemark; }
    public void setPayoutRemark(String payoutRemark) { this.payoutRemark = payoutRemark; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
    public LocalDateTime getUpdateTime() { return updateTime; }
    public void setUpdateTime(LocalDateTime updateTime) { this.updateTime = updateTime; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }
}
