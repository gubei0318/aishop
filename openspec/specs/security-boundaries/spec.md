# 规格书：全局安全与合规边界（security-boundaries）

## 1. 概述（Overview）

本规格集中定义 **AI小铺** 全系统的横切安全基线、敏感数据加密、防刷限流、Webhook 安全、文件上传与媒体资源策略、日志脱敏以及虚拟商品合规要求，是所有其他领域规格必须满足的底线约束。

## 2. 范围与边界（Scope & Boundaries）

### In-Scope
- 环境变量密钥隔离与轮换原则。
- 卡密 AES-256-GCM 加密标准与掩码规则。
- 双域 JWT 隔离与 RBAC/IDOR 防护。
- 限流矩阵（登录、注册、验证码、下单、查单、回调）。
- 文件上传与同源媒体响应头策略。
- SQL 注入、XSS、CSRF 与日志脱敏规范。
- 虚拟商品免责与授权合规底线。

### Out-of-Scope
- 等保三级/SOC2 专项审计文档、WAF 云产品采购配置、硬件 HSM 托管部署。

## 3. 安全控制矩阵（Normative Security Requirements）

| 安全域 | 强制要求（MUST / SHALL） |
|--------|-------------------------|
| **密钥与凭据隔离** | **REQ-SEC-001**：`DB_PASSWORD`、`REDIS_PASSWORD`、`MEMBER_JWT_SECRET`、`ADMIN_JWT_SECRET`、`CARD_ENCRYPT_KEY`、`WXPAY_API_V3_KEY`、商户私钥等 **MUST** 仅通过环境变量或密钥管理服务注入；仓库仅允许提交占位符 `.env.example`。 |
| **卡密静态加密** | **REQ-SEC-002**：卡密原文 **MUST** 使用 AES-256-GCM（随机 12-byte IV + 16-byte Tag）加密并记录 `key_version` 字段以支持未来密钥轮换；解密仅发生在受权的单笔订单查看/发货逻辑内。 |
| **双域鉴权隔离** | **REQ-SEC-003**：C 端 `member` 与 B 端 `admin` **MUST** 使用独立 JWT 签名密钥（≥ 256-bit 随机熵）与显式 `realm` 声明；校验链严禁混用。 |
| **防注入与 XSS** | **REQ-SEC-004**：所有 SQL **MUST** 参数化（禁止 MyBatis `${}` 拼参）；所有富文本/用户备注输出 **MUST** 转义或通过白名单消毒；站点配置外链仅允许 `https://` 或同源相对路径。 |
| **防 IDOR 越权** | **REQ-SEC-005**：凡涉及会员订单、任务提交记录、卡密查看的接口 **MUST** 在后端显式校验归属权（`member_id` 或绑定的 `lookupToken`），禁止仅凭自增 ID 或订单号直接放行。 |
| **Webhook 防伪与重放** | **REQ-SEC-006**：微信支付回调 **MUST** 验证微信支付平台公钥签名、时间戳偏移（≤ 5 分钟）与金额一致性，并以唯一索引实现严格幂等。 |
| **上传安全** | **REQ-SEC-007**：上传文件 **MUST** 校验扩展名白名单、大小上限（截图 ≤ 5MB、图标/二维码 ≤ 2MB）与文件头魔数，重命名 UUID 后存于非可执行目录，响应头附加 `X-Content-Type-Options: nosniff`。 |
| **同源媒体防拦截** | **REQ-SEC-008**：前台展示的官方素材 **MUST** 经同源路径提供并设置 `Cross-Origin-Resource-Policy: same-origin`，禁止依赖不稳定第三方外链导致 `ERR_BLOCKED_BY_ORB`。 |
| **日志脱敏** | **REQ-SEC-009**：应用日志与 `sys_oper_log` **MUST** 屏蔽 `password`、`token`、`authorization`、`content`、`contentCipher`、`cardPlaintext`、`phone`（保留前 3 后 4 位）及支付私钥。 |
| **生产文档收敛** | **REQ-SEC-010**：生产环境（`prod`）**MUST** 关闭 Knife4j / Swagger UI 及 Mock 支付接口，仅暴露最小健康检查端点（不泄露内部组件密码或详情）。 |

## 4. 接口限流矩阵（Rate Limit Matrix）

| 接口路径 | 维度 | 阈值 | 超限响应 |
|----------|------|------|----------|
| `GET /api/v1/public/captcha` | IP | 20 次 / 分钟 | `429` |
| `POST /api/v1/auth/login` | IP / 用户名 | 10 次 / 分钟（连续错 5 次锁 15 分钟） | `429` / `1004` |
| `POST /api/v1/auth/register` | IP | 5 次 / 小时 | `429` |
| `POST /api/v1/orders` | IP / 手机号 | 5 笔 / 分钟 | `429` |
| `POST /api/v1/orders/lookup` | IP / 手机号 | IP 5 次 / 分钟；手机号 10 次 / 小时 | `429` |
| `POST /api/v1/orders/{orderNo}/reveal` | IP / 订单 | 10 次 / 分钟 | `429` |
| `POST /api/v1/admin/auth/login` | IP / 用户名 | 5 次 / 分钟（连续错 5 次锁 15 分钟） | `429` |
| `POST /api/v1/tasks/upload` | 会员 | 10 张 / 小时 | `429` |

## 5. 合规与责任边界

- **虚拟商品风险提示**：前台页脚与商品详情 `购买须知` **MUST** 明确告知数字虚拟商品性质、质保规则与售后渠道（QQ 群客服）。
- **手机号使用授权**：下单前 **MUST** 由用户主动勾选手机号用于发货与订单通知的授权项，默认不预勾选。
- **备份安全**：`CARD_ENCRYPT_KEY` 必须与数据库备份**分仓独立保管**；严禁将其明文写入数据库备份包或同一台服务器的明文脚本中。

## 6. 验收场景（Acceptance Scenarios）

- **Scenario 1：仓库密钥扫描零命中**
  - **Given** 代码与文档准备合入主分支
  - **When** 执行密钥特征与明文密码扫描
  - **Then** 未发现任何真实私钥、生产密码、`APIv3` 密钥或硬编码 `CARD_ENCRYPT_KEY`。

- **Scenario 2：日志无明文敏感字段**
  - **Given** 系统完成一次卡密导入、会员登录及支付回调发货
  - **When** 检查应用日志与 `sys_oper_log` 表
  - **Then** 不存在任何明文密码、明文卡密、完整 JWT 或完整未脱敏手机号。

- **Scenario 3：生产配置安全基线**
  - **Given** 后端以 `--spring.profiles.active=prod` 启动
  - **When** 外部请求访问 `/doc.html`、`/v3/api-docs` 或 Mock 支付接口
  - **Then** 均返回 `404` 或 `403`。

---

> 所属领域：`security-boundaries` | 状态：Active | 更新时间：2026-12-22
