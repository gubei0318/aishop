package com.aishop.module.task;

import com.aishop.common.BusinessException;
import com.aishop.common.ErrorCode;
import com.aishop.common.Result;
import com.aishop.config.AuthenticatedUser;
import com.aishop.module.system.OperLog;
import com.aishop.module.task.entity.BizTask;
import com.aishop.module.task.entity.BizTaskSubmission;
import com.aishop.module.task.mapper.BizTaskMapper;
import com.aishop.module.task.mapper.BizTaskSubmissionMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/tasks")
public class AdminTaskController {
    private final BizTaskMapper taskMapper;
    private final BizTaskSubmissionMapper subMapper;

    public AdminTaskController(BizTaskMapper taskMapper, BizTaskSubmissionMapper subMapper) {
        this.taskMapper = taskMapper;
        this.subMapper = subMapper;
    }

    public record AuditRequest(@NotBlank(message = "请选择审核结果") String auditStatus, String rejectReason) {}
    public record PayoutRequest(String remark) {}

    @GetMapping
    @PreAuthorize("@ss.hasPermi('task:manage')")
    public Result<List<BizTask>> listTasks() {
        return Result.success(taskMapper.selectList(new LambdaQueryWrapper<BizTask>()
                .orderByAsc(BizTask::getSortOrder).orderByDesc(BizTask::getId)));
    }

    @PostMapping
    @PreAuthorize("@ss.hasPermi('task:manage')")
    @OperLog(title = "创建任务", businessType = "INSERT")
    public Result<BizTask> create(@RequestBody BizTask task, @AuthenticationPrincipal AuthenticatedUser user) {
        task.setId(null);
        task.setApprovedCount(0);
        if (task.getStatus() == null || task.getStatus().isBlank()) task.setStatus("DRAFT");
        task.setCreateBy(user.username());
        taskMapper.insert(task);
        return Result.success(task);
    }

    @PutMapping
    @PreAuthorize("@ss.hasPermi('task:manage')")
    @OperLog(title = "修改任务", businessType = "UPDATE")
    public Result<BizTask> update(@RequestBody BizTask task) {
        taskMapper.updateById(task);
        return Result.success(task);
    }

    @GetMapping("/submissions")
    @PreAuthorize("@ss.hasPermi('task:audit')")
    public Result<List<BizTaskSubmission>> listSubmissions(@RequestParam(required = false) String auditStatus) {
        return Result.success(subMapper.selectList(new LambdaQueryWrapper<BizTaskSubmission>()
                .eq(auditStatus != null && !auditStatus.isBlank(), BizTaskSubmission::getAuditStatus, auditStatus)
                .orderByDesc(BizTaskSubmission::getCreateTime)));
    }

    @PutMapping("/submissions/{id}/audit")
    @PreAuthorize("@ss.hasPermi('task:audit')")
    @OperLog(title = "审核任务提交", businessType = "AUDIT")
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> audit(@PathVariable Long id,
                              @Valid @RequestBody AuditRequest req,
                              @AuthenticationPrincipal AuthenticatedUser user) {
        BizTaskSubmission sub = subMapper.selectById(id);
        if (sub == null) throw new BusinessException(ErrorCode.NOT_FOUND, "提交记录不存在", 404);
        if (!"PENDING".equals(sub.getAuditStatus())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "该记录已审核", 400);
        }
        String next = req.auditStatus().toUpperCase();
        if ("APPROVED".equals(next)) {
            int ok = taskMapper.tryIncrementApproved(sub.getTaskId());
            if (ok != 1) {
                throw new BusinessException(ErrorCode.TASK_UNAVAILABLE, "任务名额已满");
            }
            sub.setAuditStatus("APPROVED");
            sub.setRejectReason("");
        } else if ("REJECTED".equals(next)) {
            if (req.rejectReason() == null || req.rejectReason().isBlank()) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "驳回必须填写原因", 400);
            }
            sub.setAuditStatus("REJECTED");
            sub.setRejectReason(req.rejectReason().trim());
        } else {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "审核状态仅支持 APPROVED 或 REJECTED", 400);
        }
        sub.setAuditBy(user.username());
        sub.setAuditTime(LocalDateTime.now());
        subMapper.updateById(sub);
        return Result.success();
    }

    @PutMapping("/submissions/{id}/payout")
    @PreAuthorize("@ss.hasPermi('task:payout')")
    @OperLog(title = "登记任务返现", businessType = "UPDATE")
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> payout(@PathVariable Long id,
                               @RequestBody(required = false) PayoutRequest req,
                               @AuthenticationPrincipal AuthenticatedUser user) {
        BizTaskSubmission sub = subMapper.selectById(id);
        if (sub == null) throw new BusinessException(ErrorCode.NOT_FOUND, "提交记录不存在", 404);
        if (!"APPROVED".equals(sub.getAuditStatus())) {
            throw new BusinessException(ErrorCode.TASK_PAYOUT_NOT_ALLOWED);
        }
        if ("PAID".equals(sub.getPayoutStatus())) {
            return Result.success();
        }
        sub.setPayoutStatus("PAID");
        sub.setPayoutBy(user.username());
        sub.setPayoutTime(LocalDateTime.now());
        sub.setPayoutRemark(req == null || req.remark() == null ? "" : req.remark().trim());
        subMapper.updateById(sub);
        return Result.success();
    }
}
