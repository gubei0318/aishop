# 规格书：任务大厅与返现审核（task-hall）

## 1. 概述（Overview）

本规格定义 `/task-hall` 任务大厅页面的统计卡片、任务列表、空状态引导、登录态截图提交以及后台人工审核与返现状态登记闭环，基线参考 `https://aishopx.cn/task-hall`。

## 2. 范围与边界（Scope & Boundaries）

### In-Scope
- 页面顶部暖米色主题与 2 张统计卡片（`进行中任务`、`已完成/已返现`）。
- 无启用任务时的空状态展示（靶心图标、`暂无进行中的任务`、`新任务上线后将在此展示，敬请期待`、CTA `先去逛逛 AI 工具账号` → `/ai-tools`）。
- 任务卡片展示（标题、描述、返现金额、名额/剩余、截止时间、提交状态）。
- 登录会员提交任务凭证截图与联系收款备注。
- 后台人工审核（`PENDING → APPROVED / REJECTED`）与返现状态登记（`UNPAID → PAID`）。

### Out-of-Scope
- 自动转账/微信企业付款到零钱/支付宝自动打款。
- 多级分销裂变、邀请排行榜或积分商城。
- 自动化 OCR / AI 图片真伪审核（MVP 采用人工审核）。

## 3. 规范性要求（Normative Requirements）

- **REQ-TASK-001**：公开接口 `GET /api/v1/tasks` **MUST** 返回进行中任务列表与统计数据（`activeCount`、`completedOrPaidCount`）；若用户已登录，**SHALL** 附加每条任务的个人提交状态；若未登录，`completedOrPaidCount` 展示全站累计或 `0`（不暴露其他会员隐私明细）。
- **REQ-TASK-002**：当无进行中任务时，前端 **MUST** 展示标准空状态及跳转 `/ai-tools` 的引导按钮。
- **REQ-TASK-003**：提交任务接口 `POST /api/v1/tasks/{id}/submissions` **MUST** 校验：用户已持有合法 `member` Token、任务处于进行中且未过期、名额未满、该会员尚未对该任务提交有效记录（由数据库唯一索引 `uk_task_member (task_id, member_id)` 防并发重复提交）。
- **REQ-TASK-004**：截图上传 **MUST** 仅允许 `JPG`、`PNG`、`WebP` 格式，单文件大小 ≤ `5MB`，后端 **MUST** 同时校验扩展名与文件头魔数（Magic Bytes），重命名为 UUID 存储至同源隔离目录并返回受控访问 URL，禁止执行脚本。
- **REQ-TASK-005**：提交记录状态机 **MUST** 严格受控：
  - 审核状态：`PENDING` → `APPROVED` 或 `REJECTED`（`REJECTED` 必须填写驳回原因；若允许重提则仅限 `REJECTED` 状态在原记录或新版本留痕更新）。
  - 返现状态：初始为 `UNPAID`，仅当审核状态为 `APPROVED` 时，管理员方可将其标记为 `PAID`（记录打款时间、操作人与备注）。
- **REQ-TASK-006**：管理员每次审核与标记返现 **MUST** 记录 `sys_oper_log` 审计日志，且返现凭证/收款账号备注在列表中应适当脱敏。

## 4. 约束与边界条件（Constraints & Edge Cases）

- **名额并发控制**：若任务设置了总名额上限 `quota > 0`，审核通过时 **MUST** 使用乐观锁或行锁校验已通过人数不超过 `quota`。
- **上传安全隔离**：用户上传的截图不得与后端执行目录混放；预览响应头应附带 `X-Content-Type-Options: nosniff`。
- **未登录点击提交**：弹出提示并跳转 `/login?redirect=/task-hall`。
- **已驳回查看**：会员可在任务大厅看到自己的驳回原因，避免重复无效咨询客服。

## 5. 验收场景（Acceptance Scenarios）

- **Scenario 1：任务大厅空状态**
  - **Given** 数据库不存在进行中的任务
  - **When** 访客访问 `/task-hall`
  - **Then** 顶部显示 `0 进行中任务`，主体区域展示 `暂无进行中的任务` 与可点击的 `先去逛逛 AI 工具账号` 链接（指向 `/ai-tools`）。

- **Scenario 2：未登录禁止提交任务**
  - **Given** 访客未登录且存在进行中任务 `1`
  - **When** 直接调用 `POST /api/v1/tasks/1/submissions`
  - **Then** 返回 HTTP `401`。

- **Scenario 3：防重复提交**
  - **Given** 会员 `10` 已对任务 `1` 提交过 `PENDING` 状态的记录
  - **When** 并发再次调用 `POST /api/v1/tasks/1/submissions`
  - **Then** 唯一约束生效，返回业务错误码 `3002`（请勿重复提交该任务）。

- **Scenario 4：恶意伪造文件扩展名拦截**
  - **Given** 登录会员将一段 HTML/可执行脚本重命名为 `fake.png` 上传
  - **When** 调用截图上传接口
  - **Then** 后端魔数校验失败，拒绝保存并返回 `400`（不支持的图片文件内容）。

- **Scenario 5：审核与返现状态机约束**
  - **Given** 任务提交记录状态为 `PENDING` / `UNPAID`
  - **When** 管理员未通过审核直接尝试将其标记为 `PAID`
  - **Then** 系统拒绝操作并返回业务错误码 `3003`（仅审核通过的记录可标记已返现）。

---

> 所属领域：`task-hall` | 状态：Active | 更新时间：2026-12-22
