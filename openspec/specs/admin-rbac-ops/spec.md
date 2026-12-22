# 规格书：运营管理后台与最小化 RBAC（admin-rbac-ops）

## 1. 概述（Overview）

本规格定义 AI小铺 B 端管理后台（`/admin`）的独立鉴权体系、最小化 RBAC 权限模型、首页看板、商品与 SKU 管理、加密卡密库存池批量导入、订单履约售后、任务与返现人工审核、站点动态配置及实时成交播报管理。

## 2. 范围与边界（Scope & Boundaries）

### In-Scope
- 独立的 `/admin/login` 登录页与 `admin` JWT 认证域。
- 最小化 RBAC：管理员用户（`sys_user`）、角色（`sys_role`）、菜单与按钮权限（`sys_menu`）、操作日志（`sys_oper_log`）。
- 仪表盘看板（今日成交额、待支付/已发货订单数、低库存 SKU 预警、待审核任务数、近 7 天趋势图）。
- 分类、商品、SKU 的 CRUD、上下架、排序与角标配置。
- 卡密库存池批量导入（按行去重、AES-256-GCM 加密入库、作废、列表脱敏）。
- 订单列表与详情、人工补发卡密（针对 `PAID_NEED_MANUAL`）、人工登记退款。
- 任务大厅 CRUD、提交记录审核与返现状态登记。
- 站点配置（`qq_group_no`、`qq_group_qr_url`、`external_sms_url`、`mobile_checkout_enabled`、`disclaimer_text` 等）与 `实时成交` 播报管理。

### Out-of-Scope
- 复杂组织架构树/岗位层级管理。
- 数据库表逆向代码生成工具。
- 复杂服务器硬件监控大盘（容器/主机层面由运维监控平台承接）。

## 3. 规范性要求（Normative Requirements）

- **REQ-ADM-001**：管理后台所有接口（除 `/api/v1/admin/auth/login` 与验证码）**MUST** 位于 `/api/v1/admin/**` 前缀下，验证 `realm == "admin"` 的 JWT 且携带 `@PreAuthorize("@ss.hasPermi('...')")` 注解，采用最小权限原则。
- **REQ-ADM-002**：卡密批量导入 `POST /api/v1/admin/cards/import` **MUST** 执行：
  - 按行解析（跳过空行与首尾空白），单批上限 `2000` 条。
  - 计算 `content_hash = SHA-256(normalized_content)`，结合数据库唯一约束或 SKU 内查重自动跳过重复卡密。
  - 使用 `CARD_ENCRYPT_KEY` 经 AES-256-GCM 加密生成 `content_cipher`（含随机 IV），同时生成脱敏预览 `content_mask`。
  - 返回汇总统计：`importedCount`、`skippedDuplicateCount`、`failedCount`，且操作日志 **MUST NOT** 记录卡密原文。
- **REQ-ADM-003**：卡密列表接口 `GET /api/v1/admin/cards` **MUST NOT** 返回明文卡密，仅返回 `id`、`skuId`、`contentMask`、`status`、`lockedOrderId`、`createTime`。
- **REQ-ADM-004**：人工补发卡密接口 `POST /api/v1/admin/orders/{orderNo}/redeliver` **MUST** 仅允许拥有 `order:redeliver` 权限的管理员操作，限定对 `PAID_NEED_MANUAL` 状态订单原子锁定并绑定可用卡密、更新为 `DELIVERED`，同时写入 `sys_oper_log`。
- **REQ-ADM-005**：人工退款登记接口 `POST /api/v1/admin/orders/{orderNo}/refund` **MUST** 要求填写退款原因，更新订单状态为 `REFUNDED`，并记录操作审计；未发货的锁定卡密由管理员确认是否释放或置为 `INVALID`。
- **REQ-ADM-006**：站点配置修改接口 `PUT /api/v1/admin/site-config` **MUST** 校验外链 URL 仅允许 `https://` 或同源相对路径（防范 `javascript:` 注入），保存后 **MUST** 立即清除 Redis 中对应的前台配置缓存。
- **REQ-ADM-007**：超级管理员内置账号（`id=1`）**MUST** 禁止被删除或停用，且生产环境首次部署前必须修改默认口令。
- **REQ-ADM-008**：管理员执行商品/SKU 价格变更、卡密导入/作废、订单补发/退款、任务审核/打款、站点配置及角色授权时，切面 **MUST** 自动写入 `sys_oper_log`（对密码、卡密、密钥字段进行自动脱敏替换）。

## 4. 约束与边界条件（Constraints & Edge Cases）

- **前端按钮权限**：管理端 UI 按钮使用 `v-hasPermi` 控制显隐，但安全边界以服务端 `@PreAuthorize` 为准。
- **低库存预警**：启用 SKU 可用库存 `< 5` 时在仪表盘高亮提示，便于及时补卡。
- **批量作废保护**：仅允许将 `AVAILABLE` 状态的卡密置为 `INVALID`，禁止直接作废 `LOCKED` 或 `SOLD` 状态的卡密。
- **菜单删除约束**：存在子菜单的父级菜单禁止直接删除，返回错误码 `1008`。

## 5. 验收场景（Acceptance Scenarios）

- **Scenario 1：卡密批量加密导入与去重**
  - **Given** 管理员拥有 `card:import` 权限，SKU `10` 中已存在卡密 `CODE-AAA-111`
  - **When** 导入包含 `CODE-AAA-111`、`CODE-BBB-222`、`CODE-CCC-333` 及 1 个空行的批次
  - **Then** 返回 `importedCount=2`、`skippedDuplicateCount=1`；数据库 `content_cipher` 为密文且不包含明文 `CODE-BBB-222`，列表接口仅显示脱敏 `contentMask`。

- **Scenario 2：后台无权限访问拦截**
  - **Given** 运营人员角色仅拥有 `order:list` 权限，无 `card:import` 权限
  - **When** 其调用 `POST /api/v1/admin/cards/import`
  - **Then** 返回 HTTP `403` 且无任何数据写入。

- **Scenario 3：站点配置即时生效**
  - **Given** 管理员修改 `qq_group_no` 为新群号
  - **When** 保存配置后前台重新请求 `GET /api/v1/public/site-config`
  - **Then** Redis 缓存已刷新，前台顶部胶囊与加群弹窗立即显示新群号。

- **Scenario 4：禁止作废已售卡密**
  - **Given** 卡密 `id=50` 当前状态为 `SOLD`
  - **When** 管理员请求作废该卡密
  - **Then** 系统拒绝操作并返回业务错误码 `2005`（仅空闲卡密允许作废）。

---

> 所属领域：`admin-rbac-ops` | 状态：Active | 更新时间：2026-12-22
