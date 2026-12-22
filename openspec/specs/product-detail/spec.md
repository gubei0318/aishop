# 规格书：商品详情页（product-detail）

## 1. 概述（Overview）

本规格定义 `/products/:id` 商品详情页的展示结构、规格（SKU）选择、实时库存与购买数量控制、三大详情标签页以及异常商品状态处理，基线参考 `https://aishopx.cn/products/6`（`Codex Pro 5x`）。

## 2. 范围与边界（Scope & Boundaries）

### In-Scope
- 面包屑导航（`首页 / <父级模块> / <分类> / <商品名>`）。
- 商品主图、标题、描边特性标签、价格、已售数、实时库存状态、规格选择（SKU）、数量步进器、`立即购买` 按钮、底部保障条（`自动发货 · 数据隔离 · 售后保障`）。
- 详情标签页：`商品介绍`、`购买须知`、`使用教程`（固定 3 步卡片：`01 获取账号` → `02 登录使用` → `03 开始使用`）。
- 下架或不存在商品的 404/引导页。

### Out-of-Scope
- 商品评价/晒单评论区。
- 加入购物车、商品收藏、对比或分享海报生成。
- 富文本任意外链脚本执行（XSS 禁用）。

## 3. 规范性要求（Normative Requirements）

- **REQ-PROD-001**：系统 **MUST** 通过 `GET /api/v1/public/products/{id}` 返回商品详情及其全部启用态 SKU 列表；每个 SKU 的 `availableStock` **MUST** 实时反映 `biz_card_inventory` 中 `status='AVAILABLE'` 的真实可用卡密数量。
- **REQ-PROD-002**：详情页 **MUST** 在进入时自动选中第一个有库存的启用 SKU（若全部无库存则选中默认 SKU 并将 `立即购买` 置灰禁用为 `已售罄`）。
- **REQ-PROD-003**：切换 SKU 时，页面展示的价格、可用库存、限购上限以及数量步进器最大值 **MUST** 同步刷新；若当前数量超出新 SKU 的 `min(availableStock, maxPerOrder)`，**MUST** 自动收窄至合法上限。
- **REQ-PROD-004**：数量步进器下限 **MUST** 为 `1`，上限 **MUST** 为 `min(availableStock, sku.maxPerOrder)`（默认单笔上限 `10`，由后台配置）。
- **REQ-PROD-005**：`商品介绍` 与 `购买须知` 若支持后台富文本或 Markdown，前后端 **MUST** 进行 HTML 白名单消毒（Sanitize），严禁 `<script>`、内联事件处理器及危险协议（`javascript:`）注入。
- **REQ-PROD-006**：`使用教程` Tab **MUST** 展示结构化 3 步指引卡片（默认为 `01 获取账号` → `02 登录使用` → `03 开始使用`），支持后台按商品覆盖每步标题与说明。
- **REQ-PROD-007**：访问已下架（`status=0`）、已软删除或不存在的 `id` 时，接口 **MUST** 返回业务错误码 `2001`（商品不存在或已下架），前端展示友好空状态与返回首页/AI 工具账号链接。
- **REQ-PROD-008**：点击 `立即购买` 时 **MUST** 复用 `checkout-payment-delivery` 规格定义的下单流程（含移动端引导拦截与桌面端 `BuyPayModal`），传递所选 `skuId` 和 `quantity`。

## 4. 约束与边界条件（Constraints & Edge Cases）

- **多 SKU 售罄混排**：若 SKU A 无库存而 SKU B 有库存，SKU A 按钮显示售罄态，页面默认高亮 SKU B，允许用户下单。
- **页面停留期间库存被抢光**：提交下单时以后端事务锁定结果为准，若库存不足返回 `2003` 并引导前端刷新详情页最新库存。
- **无图或图片异常**：主图失败时自动回退至同源默认占位图。
- **非法 ID 参数**：`/products/abc` 等非数字 ID 应在路由层/控制器校验后直接返回 `400` 或跳转 404，不得暴露异常堆栈。

## 5. 验收场景（Acceptance Scenarios）

- **Scenario 1：正常浏览多规格商品并切换 SKU**
  - **Given** 商品 `6` 已上架，包含 SKU `月付 ¥48.00`（库存 10）与 `一次性 ¥268.00`（库存 3）
  - **When** 用户打开 `/products/6` 并将数量调为 `5`，随后切换至 `一次性 ¥268.00`
  - **Then** 价格更新为 `¥268.00`，库存显示 `库存 3`，数量自动收窄为 `3`。

- **Scenario 2：全部 SKU 售罄禁用下单**
  - **Given** 商品 `9` 所有 SKU 的 `availableStock` 均为 `0`
  - **When** 用户访问 `/products/9`
  - **Then** 状态显示 `已售罄`，`立即购买` 按钮处于禁用状态且无法触发 `BuyPayModal`。

- **Scenario 3：下架商品访问拦截**
  - **Given** 商品 `99` 状态为下架（`status=0`）
  - **When** 访客访问 `/products/99` 或请求 `GET /api/v1/public/products/99`
  - **Then** 接口返回 `code=2001`，页面展示“商品已下架或不存在”与“返回首页”按钮。

- **Scenario 4：XSS 防护**
  - **Given** 管理员在商品介绍中录入 `<img src=x onerror=alert(1)>`
  - **When** 访客打开该商品详情页
  - **Then** 危险属性被清理，浏览器不执行任何脚本。

---

> 所属领域：`product-detail` | 状态：Active | 更新时间：2026-12-22
