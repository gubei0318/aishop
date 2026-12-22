package com.aishop.module.task;

import com.aishop.common.BusinessException;
import com.aishop.common.ErrorCode;
import com.aishop.common.HtmlSanitizer;
import com.aishop.common.RateLimiterService;
import com.aishop.common.Result;
import com.aishop.config.AuthenticatedUser;
import com.aishop.module.media.MediaService;
import com.aishop.module.task.entity.BizTask;
import com.aishop.module.task.entity.BizTaskSubmission;
import com.aishop.module.task.mapper.BizTaskMapper;
import com.aishop.module.task.mapper.BizTaskSubmissionMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/v1/tasks")
public class TaskController {
    private static final long MAX_SCREENSHOT_BYTES = 5 * 1024 * 1024L;

    private final BizTaskMapper taskMapper;
    private final BizTaskSubmissionMapper subMapper;
    private final MediaService mediaService;
    private final RateLimiterService rateLimiter;

    public TaskController(BizTaskMapper taskMapper,
                          BizTaskSubmissionMapper subMapper,
                          MediaService mediaService,
                          RateLimiterService rateLimiter) {
        this.taskMapper = taskMapper;
        this.subMapper = subMapper;
        this.mediaService = mediaService;
        this.rateLimiter = rateLimiter;
    }

    public record SubmitTaskRequest(
            @NotBlank(message = "请先上传凭证截图") String screenshotUrl,
            String payoutNote) {}

    @GetMapping
    public Result<Map<String, Object>> list(@AuthenticationPrincipal AuthenticatedUser user) {
        LocalDateTime now = LocalDateTime.now();
        List<BizTask> active = taskMapper.selectList(new LambdaQueryWrapper<BizTask>()
                .eq(BizTask::getStatus, "ACTIVE")
                .orderByAsc(BizTask::getSortOrder)
                .orderByDesc(BizTask::getId)).stream()
                .filter(t -> (t.getStartTime() == null || !t.getStartTime().isAfter(now))
                        && (t.getEndTime() == null || !t.getEndTime().isBefore(now)))
                .toList();

        Map<Long, BizTaskSubmission> myMap = new HashMap<>();
        long completedOrPaid = 0;
        if (user != null) {
            List<BizTaskSubmission> mine = subMapper.selectList(new LambdaQueryWrapper<BizTaskSubmission>()
                    .eq(BizTaskSubmission::getMemberId, user.id()));
            for (BizTaskSubmission s : mine) {
                myMap.put(s.getTaskId(), s);
                if ("APPROVED".equals(s.getAuditStatus()) || "PAID".equals(s.getPayoutStatus())) {
                    completedOrPaid++;
                }
            }
        }

        List<Map<String, Object>> items = active.stream().map(t -> {
            BizTaskSubmission s = myMap.get(t.getId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", t.getId());
            m.put("title", t.getTitle());
            m.put("description", t.getDescription());
            m.put("rewardAmount", t.getRewardAmount());
            m.put("quota", t.getQuota());
            m.put("approvedCount", t.getApprovedCount());
            m.put("endTime", t.getEndTime());
            m.put("mySubmission", s == null ? null : Map.of(
                    "id", s.getId(),
                    "auditStatus", s.getAuditStatus(),
                    "rejectReason", s.getRejectReason() == null ? "" : s.getRejectReason(),
                    "payoutStatus", s.getPayoutStatus()
            ));
            return m;
        }).toList();

        return Result.success(Map.of(
                "activeCount", active.size(),
                "completedOrPaidCount", completedOrPaid,
                "records", items
        ));
    }

    @PostMapping("/upload")
    public Result<Map<String, String>> upload(@RequestParam("file") MultipartFile file,
                                              @AuthenticationPrincipal AuthenticatedUser user) {
        if (user == null) throw new BusinessException(ErrorCode.UNAUTHORIZED, ErrorCode.UNAUTHORIZED.getMsg(), 401);
        rateLimiter.checkLimit("task:upload:" + user.id(), 10, Duration.ofHours(1));
        String url = mediaService.saveImage(file, "tasks", MAX_SCREENSHOT_BYTES);
        return Result.success(Map.of("url", url));
    }

    @PostMapping("/{id}/submissions")
    public Result<BizTaskSubmission> submit(@PathVariable Long id,
                                            @Valid @RequestBody SubmitTaskRequest req,
                                            @AuthenticationPrincipal AuthenticatedUser user) {
        if (user == null) throw new BusinessException(ErrorCode.UNAUTHORIZED, ErrorCode.UNAUTHORIZED.getMsg(), 401);
        if (!HtmlSanitizer.isSafeUrl(req.screenshotUrl())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "截图路径不合法", 400);
        }
        BizTask task = taskMapper.selectById(id);
        LocalDateTime now = LocalDateTime.now();
        if (task == null || !"ACTIVE".equals(task.getStatus())
                || (task.getEndTime() != null && task.getEndTime().isBefore(now))
                || (task.getQuota() != null && task.getQuota() > 0 && task.getApprovedCount() >= task.getQuota())) {
            throw new BusinessException(ErrorCode.TASK_UNAVAILABLE);
        }
        Long dup = subMapper.selectCount(new LambdaQueryWrapper<BizTaskSubmission>()
                .eq(BizTaskSubmission::getTaskId, id)
                .eq(BizTaskSubmission::getMemberId, user.id()));
        if (dup != null && dup > 0) {
            throw new BusinessException(ErrorCode.TASK_DUPLICATE_SUBMIT);
        }
        BizTaskSubmission sub = new BizTaskSubmission();
        sub.setTaskId(id);
        sub.setMemberId(user.id());
        sub.setScreenshotUrl(req.screenshotUrl());
        sub.setPayoutNote(req.payoutNote() == null ? "" : req.payoutNote().trim());
        sub.setAuditStatus("PENDING");
        sub.setPayoutStatus("UNPAID");
        try {
            subMapper.insert(sub);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ErrorCode.TASK_DUPLICATE_SUBMIT);
        }
        return Result.success(sub);
    }

    @GetMapping("/my-submissions")
    public Result<List<BizTaskSubmission>> mySubmissions(@AuthenticationPrincipal AuthenticatedUser user) {
        if (user == null) throw new BusinessException(ErrorCode.UNAUTHORIZED, ErrorCode.UNAUTHORIZED.getMsg(), 401);
        return Result.success(subMapper.selectList(new LambdaQueryWrapper<BizTaskSubmission>()
                .eq(BizTaskSubmission::getMemberId, user.id())
                .orderByDesc(BizTaskSubmission::getCreateTime)));
    }
}
