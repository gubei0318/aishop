# 规格书：会员认证与手机号查单（order-lookup-auth）

## 1. 概述（Overview）

本规格定义 C 端会员注册/登录（含图形验证码）、双域 JWT 认证隔离以及顶部 11 位手机号订单查询与受控凭证查看流程，防止订单与卡密被暴力枚举或越权访问。

## 2. 范围与边界（Scope & Boundaries）

### In-Scope
- `/login` 与 `/register` 50/50 分屏页面（左栏柔粉品牌视觉，右栏表单）。
- 图形验证码生成与单次消费校验（Redis TTL `300s`）。
- 会员账号注册（用户名 3–32 位、密码 6–32 位、BCrypt 哈希）与登录/登出/Token 刷新。
- 顶部 11 位手机号查单（支持游客免登录查单 + 登录会员查本人订单）。
- 查单结果脱敏列表与受控查看/复制发货卡密（记录查看次数 `view_count`）。

### Out-of-Scope
- 短信验证码登录/注册。
- 第三方 OAuth（微信扫码登录、QQ 登录、GitHub 登录）。
- 自助找回/重置密码（MVP 仅支持联系群内客服或后续新增变更提案）。
- 个人资料中心、头像上传、多收货地址。

## 3. 规范性要求（Normative Requirements）

- **REQ-AUTH-001**：`/api/v1/public/captcha` **MUST** 生成至少 4 位字符的图形验证码图片（Base64）与唯一 `captchaId`，答案转小写后存入 Redis（TTL `300s`）；校验时 **MUST** 先读后删（原子单次消费），防止验证码重放。
- **REQ-AUTH-002**：注册接口 `POST /api/v1/auth/register` **MUST** 校验：用户名正则 `^[a-zA-Z0-9_]{3,32}$` 且全局唯一、密码长度 `6–32` 位、图形验证码正确；密码 **MUST** 使用 BCrypt（强度 ≥ 10）加密落库。
- **REQ-AUTH-003**：登录接口 `POST /api/v1/auth/login` **MUST** 校验图形验证码与密码，连续失败 `5` 次后对同一 `username + IP` 施加 `15` 分钟临时锁定（Redis 计数）；签发包含 `realm: "member"` 声明的 JWT，签名密钥 `MEMBER_JWT_SECRET` **MUST** 与管理端密钥 `ADMIN_JWT_SECRET` 不同。
- **REQ-AUTH-004**：C 端 `member` Token **MUST NOT** 能通过 `/api/v1/admin/**` 任何接口的鉴权（稳定返回 `401` 或 `403`）；B 端 `admin` Token 亦不得用于伪造 C 端会员提交任务等操作。
- **REQ-AUTH-005**：顶部手机号查单 `POST /api/v1/orders/lookup` **MUST** 强制施加以下防枚举措施：
  1. 手机号严格匹配 `^1[3-9]\d{9}$`。
  2. Redis 滑动窗口限流：同一 IP ≤ `5` 次/分钟，同一手机号 ≤ `10` 次/小时；超限返回 HTTP `429` / 业务码 `4290`。
  3. 匿名游客查单 **MUST** 提交有效图形验证码 `captchaId` + `captchaCode`，**MAY** 叠加可选 `orderNo` 精确过滤；未提交或错误验证码返回 `1005`。
- **REQ-AUTH-006**：查单列表接口响应 **MUST** 默认脱敏展示订单信息（如手机号 `138****8000`、卡密掩码 `abc****xyz`），仅在用户点击“查看卡密”调用单笔详情接口 `POST /api/v1/orders/{orderNo}/reveal`（核验查单临时凭证 `lookupToken` 或所属 `memberId`）时才解密返回该订单的明文发货内容，并原子递增 `biz_order_delivery.view_count` 与更新 `last_view_time`。
- **REQ-AUTH-007**：已登录会员查询“我的订单”接口 `GET /api/v1/orders/my` **MUST** 仅返回 `member_id = 当前登录会员ID` 的订单（严格防 IDOR 越权）。

## 4. 约束与边界条件（Constraints & Edge Cases）

- **查单临时凭证**：`lookupToken` 为短时随机/HMAC 签名票据（Redis TTL `10` 分钟），绑定 `orderNos` 白名单，防止持 A 订单票据读取 B 订单卡密。
- **不存在手机号提示**：匿名查单查无记录时返回空列表 `records: []`，避免区分“存在未支付”以外的额外枚举信号。
- **验证码点击刷新**：前端每次提交失败后 **MUST** 自动刷新图形验证码并清空输入框。
- **登出失效**：调用 `POST /api/v1/auth/logout` 后，将当前 JWT JTI 写入 Redis 黑名单（TTL 等于剩余有效期），立即生效。

## 5. 验收场景（Acceptance Scenarios）

- **Scenario 1：图形验证码单次消费防重放**
  - **Given** 客户端已获取 `captchaId=c1` 且正确答案为 `ab12`
  - **When** 第 1 次使用 `c1 + ab12` 登录（故意输错密码），随后第 2 次再次使用 `c1 + ab12` 提交请求
  - **Then** 第 2 次请求因验证码已失效直接返回 `1005`（验证码错误或已过期）。

- **Scenario 2：注册校验与密码哈希**
  - **Given** 用户名 `dev_user01` 未被占用
  - **When** 用户以 `dev_user01` / `StrongPass123` + 正确验证码调用注册接口
  - **Then** 返回 `code=200`，数据库 `biz_member.password_hash` 以 `$2a$`/`$2b$` 开头且不等于明文。

- **Scenario 3：双域 Token 越权拦截**
  - **Given** 用户已获得合法 C 端会员 JWT（`realm="member"`）
  - **When** 携带该 Token 请求 `GET /api/v1/admin/orders`
  - **Then** 服务端拒绝请求并返回 HTTP `401` 或 `403`。

- **Scenario 4：匿名查单频控与二次校验**
  - **Given** 同一 IP 在 1 分钟内已调用 `POST /api/v1/orders/lookup` 达到 5 次
  - **When** 发起第 6 次请求
  - **Then** 返回 `429`（请求过于频繁），不查询数据库订单表。

- **Scenario 5：卡密受控解密与查看审计**
  - **Given** 游客通过验证码查单获得了绑定订单 `261222163000000001` 的 `lookupToken`
  - **When** 调用 `POST /api/v1/orders/261222163000000001/reveal`
  - **Then** 返回解密后的卡密内容且 `view_count` 由 `0` 增至 `1`；若用该票据尝试读取 `261222163000000002`，则被拒绝（`403`）。

---

> 所属领域：`order-lookup-auth` | 状态：Active | 更新时间：2026-12-22
