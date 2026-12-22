# 规格书：下单、微信支付与卡密自动发货（checkout-payment-delivery）

## 1. 概述（Overview）

本规格定义 AI小铺的核心交易闭环：移动端购买提示拦截、桌面端双栏 `BuyPayModal` 授权弹窗、18 位订单号生成、卡密库存预占锁定、微信支付 Native V3 扫码与异步回调幂等验签、自动发货写入及超时自动释放机制。

## 2. 范围与边界（Scope & Boundaries）

### In-Scope
- 窄屏/移动端下单提示拦截（`useDesktopPurchaseHint`，由 `biz_site_config.mobile_checkout_enabled` 控制，默认 `false` 即拦截）。
- 桌面端双栏 `BuyPayModal`（左栏商品与手机号授权，右栏微信支付二维码解锁与轮询）。
- 18 位唯一订单号生成与数据库幂等下单。
- 卡密库存行级锁预占（15 分钟 TTL）与并发防超卖。
- 微信支付 Native V3 下单、异步通知验签、金额核验、幂等发卡（开发环境支持 Mock 支付适配器）。
- 订单超时未支付自动关单并释放锁定卡密。
- 支付成功后弹窗内切换至发货成功态，展示脱敏/可复制卡密结果并引导查单。

### Out-of-Scope
- 购物车多商品合并结算。
- 支付宝、USDT、银行卡或 Stripe 等其他支付方式。
- 优惠券、满减、积分或余额抵扣。
- 移动端 H5 / 微信内 JSAPI 支付下单。
- 自动化退款原路退回（MVP 仅支持后台人工登记退款状态）。

## 3. 规范性要求（Normative Requirements）

- **REQ-ORD-001**：当 `mobile_checkout_enabled=false` 且视口宽度 `< 768px`（或移动设备规则命中）时，点击 `立即购买` **MUST** 拦截打开下单弹窗，展示 `请前往网页端购买` 提示对话框（文案：`移动端暂不支持下单支付，请使用电脑浏览器打开本网站，前往网页端完成购买。` + `我知道了` 按钮）。
- **REQ-ORD-002**：桌面端 `BuyPayModal` **MUST** 采用双栏布局：
  - 左栏（`商品信息`）：缩略图、商品名、数量、最多 4 条亮点、后端核定 `应付金额`、11 位 `手机号` 输入框（`^1[3-9]\d{9}$`）、必选授权勾选框（`授权同意使用该手机号接收发货及订单通知`）、`授权同意` 主按钮。
  - 右栏（`微信支付`）：授权提交前 **MUST** 显示模糊/锁定二维码占位（`授权后查看收款码`）；授权并创建订单成功后 **MUST** 解锁清晰收款二维码、展示 18 位订单号与倒计时，并开始轮询订单状态（间隔 `3s`，超时或关闭弹窗时清理定时器）。
- **REQ-ORD-003**：创建订单接口 `POST /api/v1/orders` **MUST** 强制校验：`consentAccepted == true`、合法 11 位手机号、SKU 启用且商品上架、`quantity` 在 `[1, maxPerOrder]` 区间，并 **MUST** 完全以后端 `biz_product_sku.price * quantity` 计算 `total_amount`，忽略任何前端传入金额。
- **REQ-ORD-004**：订单号 **MUST** 为 18 位纯数字唯一标识（如 `yyMMddHHmmss` + 6 位并发安全序列/随机码，冲突重试或数据库唯一索引保障）。
- **REQ-ORD-005**：下单事务内 **MUST** 通过 `SELECT id FROM biz_card_inventory WHERE sku_id = ? AND status = 'AVAILABLE' AND deleted = 0 ORDER BY id ASC LIMIT ? FOR UPDATE SKIP LOCKED` 原子锁定足额卡密，更新为 `status='LOCKED'`、`locked_order_id`、`locked_until = NOW() + 15min`；若锁定数量不足 `quantity`，**MUST** 回滚事务并返回业务错误码 `2003`（库存不足）。
- **REQ-ORD-006**：每个订单 **MUST** 支持 `Idempotency-Key` 请求头（或在 Redis 针对 `user/phone + skuId + key` 短期防重），防止双击导致重复锁卡创建多笔未支付订单。
- **REQ-ORD-007**：微信支付异步回调 `POST /api/v1/pay/wechat/notify` **MUST** 严格执行以下步骤：
  1. 校验平台证书签名与时间戳防重放；验签失败直接返回 `401/400`。
  2. 以微信 `transaction_id` + `out_trade_no` 写入 `log_payment_callback`（唯一约束幂等去重）；若已成功处理，直接返回微信成功应答 `200 {"code":"SUCCESS"}`。
  3. 核验回调实付金额（分）等于订单 `total_amount * 100`（整数分比对），不一致时记录告警异常并拒绝发货。
  4. 在同一数据库事务中执行 CAS 状态迁移：`UPDATE biz_order SET status='PAID', pay_time=NOW(), transaction_id=? WHERE order_no=? AND status='PENDING_PAY'`。
  5. 若 CAS 影响行数为 `1`，将对应 `LOCKED` 卡密批量更新为 `SOLD` 并写入 `biz_order_delivery`（密文或关联 `card_id`），最后将订单状态流转为 `DELIVERED`。
- **REQ-ORD-008**：若订单在极少数边界场景下已超时关单释放卡密但随后收到延迟支付回调（`status='EXPIRED'` 且卡密已被释放），系统 **MUST** 尝试重新锁定可用卡密发货；若库存已售罄，则将订单标记为 `PAID_NEED_MANUAL` 并记录告警日志等待后台人工补发或退款，**MUST NOT** 丢单或超卖。
- **REQ-ORD-009**：定时任务（每分钟执行）**MUST** 扫描 `status='PENDING_PAY' AND expire_time <= NOW()` 的订单，在事务内将其状态置为 `EXPIRED` 并将关联 `LOCKED` 卡密批量恢复为 `AVAILABLE`（清空 `locked_order_id`、`locked_until`）。
- **REQ-ORD-010**：开发与测试环境的 Mock 支付端点 **MUST** 仅在 `spring.profiles.active` 为 `dev` 或 `test` 且 `aishop.pay.mock-enabled=true` 时注册生效，生产环境（`prod`）**MUST** 禁止加载。

## 4. 约束与边界条件（Constraints & Edge Cases）

- **单笔数量上限**：防止恶意大数量锁库，默认 `maxPerOrder=10`，且同一 IP 每分钟创建待支付订单不超过 `5` 笔。
- **订单状态机**：`PENDING_PAY → PAID → DELIVERED`；`PENDING_PAY → EXPIRED`；`PAID → PAID_NEED_MANUAL → DELIVERED / REFUNDED`；`DELIVERED → REFUNDED`（仅人工登记）。禁止逆向流转（如 `EXPIRED → PENDING_PAY`）。
- **网络抖动重试**：微信支付会重复推送回调通知，系统 **MUST** 对已 `DELIVERED` 的订单幂等返回成功应答，不得重复写入 `biz_order_delivery`。
- **价格篡改防御**：前端传参 DTO 中不应接受 `amount` 字段，若传递也必须忽略。

## 5. 验收场景（Acceptance Scenarios）

- **Scenario 1：未勾选授权不能解锁收款码**
  - **Given** 桌面端用户已打开 `BuyPayModal` 并输入合法手机号 `13800138000`
  - **When** 未勾选 `授权同意使用该手机号接收发货及订单通知`
  - **Then** `授权同意` 按钮禁用或提示先勾选授权，右侧微信支付二维码保持锁定模糊态且未调用下单接口。

- **Scenario 2：高并发抢购零超卖**
  - **Given** 某 SKU 卡密库存池仅有 `3` 张 `AVAILABLE` 卡密
  - **When** `20` 个并发线程同时调用 `POST /api/v1/orders`（各买 `1` 张）
  - **Then** 恰好 `3` 个请求成功创建订单并锁定各自不同的 `card_id`，其余 `17` 个请求返回 `code=2003`（库存不足），数据库无重复锁定。

- **Scenario 3：重复支付回调幂等处理**
  - **Given** 订单 `261222163000000001` 处于 `PENDING_PAY` 且已锁定 `1` 张卡密
  - **When** 同一笔合法签名支付回调被连续推送 `3` 次
  - **Then** 第 1 次将订单流转为 `DELIVERED` 并生成 `1` 条 `biz_order_delivery`；后 2 次均返回 `SUCCESS`，`biz_order_delivery` 仍为 `1` 条。

- **Scenario 4：支付回调金额不匹配拒绝发货**
  - **Given** 订单应付金额为 `820.00` 元
  - **When** 收到实付金额为 `0.01` 元的回调报文
  - **Then** 系统记录异常至 `log_payment_callback`，订单保持 `PENDING_PAY`，不执行卡密发货。

- **Scenario 5：超时未支付自动释放卡密**
  - **Given** 订单已创建且 `expire_time` 早于当前时间，关联卡密为 `LOCKED`
  - **When** 定时清理任务触发执行
  - **Then** 订单状态更新为 `EXPIRED`，关联卡密恢复为 `AVAILABLE` 且可被新订单锁定。

- **Scenario 6：移动端下单拦截**
  - **Given** `mobile_checkout_enabled=false` 且视口宽度为 `390px`
  - **When** 用户点击任意商品卡片或详情页的 `立即购买`
  - **Then** 弹出 `请前往网页端购买` 提示框，不打开支付弹窗且不产生订单记录。

---

> 所属领域：`checkout-payment-delivery` | 状态：Active | 更新时间：2026-12-22
