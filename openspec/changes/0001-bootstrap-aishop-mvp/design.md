# 技术设计决策：0001-bootstrap-aishop-mvp

## 1. 架构决策记录（ADR）

### ADR-001：单前端仓库双界面（路由分包）
- **决策**：采用单个 `frontend/` Vue 3 + Vite 工程，通过路由懒加载与 `manualChunks` 将 C 端商城（`src/views/store/*`，纯自定义轻量 CSS）与 B 端后台（`src/views/admin/*`，按需加载 Element Plus 与 ECharts）彻底拆包隔离。
- **理由**：共享 TypeScript 类型与构建部署流水线，同时保证 C 端首屏零后台组件库体积开销。

### ADR-002：双域 JWT 安全隔离
- **决策**：定义两条独立 Spring Security `SecurityFilterChain`：
  - `@Order(1)` 匹配 `/api/v1/admin/**`，仅接受 `ADMIN_JWT_SECRET` 签发且 `realm="admin"` 的 Token。
  - `@Order(2)` 匹配 `/api/v1/**`，接受 `MEMBER_JWT_SECRET` 签发且 `realm="member"` 的 Token（公开接口放行）。
- **理由**：从架构层杜绝前台会员 Token 伪造或越权访问管理后台接口。

### ADR-003：卡密库存并发锁与延迟回调兜底
- **决策**：使用 MySQL 8.0 的 `SELECT ... FOR UPDATE SKIP LOCKED` 在下单事务内锁定空闲卡密（`AVAILABLE → LOCKED`），配合 15 分钟 `expire_time`；定时任务每分钟释放超时锁定卡密；微信支付回调采用 `log_payment_callback` 唯一约束 + CAS 更新（`PENDING_PAY → PAID → DELIVERED`）。
- **理由**：无须引入重型 MQ 即可在单机/小集群 MySQL 8.0 环境下实现高并发零超卖与严格幂等；面对“关单后延迟支付回调”提供 `PAID_NEED_MANUAL` 兜底态防止丢单。

### ADR-004：手机号查单防枚举票据机制
- **决策**：匿名手机号查单需先通过图形验证码与 Redis 双维度限流，返回脱敏列表与绑定 `orderNos` 白名单的短时 `lookupToken`（Redis TTL 10 分钟）；单笔查看明文卡密必须携带有效 `lookupToken` 或登录会员归属证明，并记录 `view_count`。
- **理由**：兼顾原型“输入手机号查订单”的免登录便利性与防止全站订单被爬虫遍历泄露的安全性。

### ADR-005：同源媒体存储根治 `ERR_BLOCKED_BY_ORB`
- **决策**：所有商品主图、分类图标、QQ 群二维码统一由后台上传至本地持久化目录或 OSS，经 `/api/v1/public/assets/**` 同源响应并附带 `Cross-Origin-Resource-Policy: same-origin` 与 `X-Content-Type-Options: nosniff`；前端统一封装 `SafeImage` 组件（`@error` 回退 `/images/product-placeholder.svg`）。
- **理由**：直接消除参考原型中第三方图床（`bcebos.com`）被浏览器拦截导致裂图的问题。

### ADR-006：微信支付适配器抽象（生产 Native V3 + 开发 Mock）
- **决策**：定义 `PaymentGateway` 策略接口：
  - `prod` 环境装配 `WechatPayV3Gateway`（真实下单、平台证书验签）。
  - `dev`/`test` 环境在 `aishop.pay.mock-enabled=true` 时装配 `MockPaymentGateway`，支持在无公网回调域名时一键模拟签名回调验证全链路发卡。
- **理由**：既保证生产级支付安全，又支持本地开发和 CI 完整回归自动发货闭环。

## 2. 模块与包结构映射

```text
backend/src/main/java/com/aishop/
├── common/         # Result、PageResult、ErrorCode、全局异常、脱敏与加密工具
├── config/         # Security双域配置、Redis、MyBatis-Plus、OpenAPI、定时任务
├── module/
│   ├── auth/       # 会员注册登录、管理员登录、图形验证码
│   ├── catalog/    # 分类、商品、SKU、成交播报、站点配置
│   ├── inventory/  # 卡密AES-256-GCM加解密、批量导入去重、锁定释放
│   ├── order/      # 下单、查单、受控解密查看、微信支付回调、人工补发退款
│   ├── task/       # 任务大厅、截图上传校验、审核与返现登记
│   ├── media/      # 同源资源上传与读取
│   └── system/     # 最小化RBAC（sys_user/role/menu/oper_log）
└── AishopApplication.java
```

## 3. 关键数据流转（下单 → 支付 → 发货）

```mermaid
sequenceDiagram
    participant U as 桌面浏览器(C端)
    participant API as Spring Boot 后端
    participant DB as MySQL 8.0
    participant WX as 微信支付 V3

    U->>API: POST /api/v1/orders (phone, skuId, qty, consent=true)
    API->>DB: 事务锁卡 (FOR UPDATE SKIP LOCKED)
    DB-->>API: 锁定卡密 (status=LOCKED, 15min TTL)
    API->>WX: 申请 Native 支付二维码
    WX-->>API: code_url
    API-->>U: 18位订单号 + code_url + expireTime
    U->>WX: 用户扫码支付
    WX->>API: POST /api/v1/pay/wechat/notify (验签+幂等)
    API->>DB: CAS更新PAID -> 卡密SOLD -> 写order_delivery -> DELIVERED
    U->>API: 轮询 GET /api/v1/orders/{orderNo}/status
    API-->>U: DELIVERED + 发货结果入口
```
