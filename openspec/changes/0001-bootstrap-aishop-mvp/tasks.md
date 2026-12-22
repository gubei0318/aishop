# 实施任务清单：0001-bootstrap-aishop-mvp

> **当前状态**：`implemented`（全栈 MVP 已完成开发与本地验证；仅生产真实商户证书与正式归档保留为上线前人工事项）。

## Phase 0：工程脚手架与数据库初始化
- [x] 创建 `docker-compose.yml`（MySQL 8.0 `aishop` 映射 `3307` + Redis 7.x）与 `.env.example`（严禁真实密钥）。
- [x] 初始化 `backend/`（Spring Boot 3.5.6 + MyBatis-Plus + Redis + Knife4j，JDK 25 下以 Java 17 release 无 Lombok 构建）与 `frontend/`（Vue 3 + TypeScript + Vite 6 + Pinia + Vue Router）。
- [x] 编写 `db/schema.sql` 与 `migration/V1.0.0__init_aishop.sql`（18 张表覆盖 `sys_*`、`biz_*`、`log_payment_callback`）。
- [x] 编写幂等 `db/data.sql` 初始种子数据（10 个原型分类、18 个商品/19 个 SKU、站点默认配置、播报、管理端初始菜单角色）。
- [x] 准备本地占位图与同源 SVG 静态资产目录（`logo-brand.svg`、`group-qr.svg`、`product-placeholder.svg` 及 10 个分类图标，消除外部图床 ORB 依赖）。

## Phase 1：安全基线、加密服务与双域鉴权
- [x] 实现 `CardCryptoService`（AES-256-GCM 加解密、随机 IV、`key_version`、SHA-256 去重与掩码）及单元测试。
- [x] 配置双域 Spring Security 过滤链（`ADMIN_JWT_SECRET` vs `MEMBER_JWT_SECRET`）与 `@PreAuthorize` 校验。
- [x] 实现图形验证码接口（TTL 300s、单次消费）与统一 `CacheStore` 限流组件（`RedisCacheStore` + `local`/`test` `InMemoryCacheStore`）。
- [x] 实现 C 端 `/api/v1/auth/register`、`login`、`logout`、`info` 及连续失败 5 次锁定 15 分钟机制。
- [x] 实现 B 端 `/api/v1/admin/auth/login`、`logout`、`info` 与 `sys_oper_log` 自动脱敏审计切面。
- [x] 验证：双域 Token 越权访问稳定返回 `401`/`403`；验证码重放被拒；`CardCryptoServiceTest` 与 `SecurityAndTaskIntegrationTest` 通过。

## Phase 2：商品目录、站点配置与加密卡密库存池
- [x] 实现公开接口：分类、商品列表（9/页、支持 `STANDARD`/`ACCOUNT_MASKED`）、商品详情（实时库存）、实时成交播报、站点配置（带缓存）。
- [x] 实现同源媒体上传/读取服务（扩展名 + 大小 + 魔数校验 + `CORP: same-origin` + `nosniff`）。
- [x] 实现管理端分类、商品、SKU CRUD 及站点配置修改（保存即清缓存）。
- [x] 实现管理端卡密批量导入（单批 ≤ 2000 行、`content_hash` 去重、AES-256-GCM 入库、列表脱敏、仅空闲允许作废）。
- [x] 验证：所有列表与详情响应不含明文/密文卡密；重复卡密自动跳过；禁止作废已售卡密（`2005`）。

## Phase 3：下单、微信支付回调与自动发货闭环
- [x] 实现 `POST /api/v1/orders`（授权校验、服务端算价、18 位订单号、`Idempotency-Key`、`databaseId="mysql"` `FOR UPDATE SKIP LOCKED` 锁卡）。
- [x] 实现 `PaymentGateway` 策略接口、`WechatPayV3Gateway`（fail-closed）与 `dev`/`local`/`test` 专用 `MockPaymentGateway`。
- [x] 实现 `POST /api/v1/pay/wechat/notify` 幂等回调与原子发货（`PENDING_PAY → PAID → DELIVERED` + `PAID_NEED_MANUAL` 兜底）。
- [x] 实现定时任务 `OrderExpireScheduler`：每分钟扫描关闭超时（15 分钟）未支付订单并释放锁定卡密。
- [x] 实现手机号查单 `POST /api/v1/orders/lookup`（双维度限流 + 验证码 + `lookupToken`）与单笔受控解密 `POST /api/v1/orders/{orderNo}/reveal`（`view_count` 审计）。
- [x] 实现后台订单管理（详情、人工补发 `PAID_NEED_MANUAL`、人工退款登记）。
- [x] 验证：`OrderFlowIntegrationTest` 20 线程并发抢 3 张卡密零超卖；重复回调 3 次仅发 1 次卡；金额不匹配拒发；超时订单自动释放。

## Phase 4：C 端前台商城与任务大厅 UI
- [x] 配置设计 Token（`#D9001B`、`#F7F8FA`、`#FFFFFF`、状态徽章色）与响应式断点。
- [x] 实现顶部导航（桌面 5 项 + `<search><form>` 手机号查单 + 售卖群胶囊 + 登录；窄屏汉堡抽屉）、Hero 展区、`实时成交` 滚动播报、悬浮 `加群` 弹窗与页脚免责声明。
- [x] 实现首页（11 Tab + 左侧分类栏 + 3/2/1 列网格 + URL 同步分页）、`/ai-tools`（8 Tab）、`/network`（3 Tab）。
- [x] 实现 `ProductCardStandard`、`ProductCardAccount` 与 `SafeImage` 兜底组件。
- [x] 实现 `/products/:id` 详情页（面包屑、SKU 切换、库存/步进器、3 大详情 Tab + 3 步使用教程卡片 + 原生 Sanitizer API / 懒加载 DOMPurify 消毒）。
- [x] 实现 `useDesktopPurchaseHint` 移动端引导拦截弹窗与桌面双栏 `BuyPayModal`（原生 `<dialog>` 授权解锁二维码 + 倒计时 + 轮询 + 模拟支付发货展示）。
- [x] 实现 `/login`、`/register` 50/50 分屏页及 `OrderLookupModal` 查单结果/卡密复制组件。
- [x] 实现 `/task-hall` 统计卡片、空状态引导、登录态截图上传与提交状态展示。
- [x] 验证：5 个 Vitest 测试文件（6/6 用例）通过；桌面 `1440×900` 与移动 `390×844` 浏览器 E2E 全部通过且零裂图。

## Phase 5：B 端管理后台与全链路验收
- [x] 实现 `/admin` 独立路由、登录页、Layout、双域 Axios 实例与懒加载分包（`admin-ui`、`admin-charts` 与 C 端分离）。
- [x] 实现后台管理页面：仪表盘图表、分类/商品/SKU、卡密批量导入与脱敏列表、订单列表/补发/退款、任务管理/审核/返现登记、站点配置、实时成交播报、最小化 RBAC 与操作日志。
- [x] 执行本地安全基线检查（`prod` 配置关闭 Swagger/Mock、仓库真实密钥扫描命中 `0`、查单限流与双域越权测试通过）。
- [ ] **上线前人工事项**：填入生产 `WXPAY_*` 商户证书实现真实微信 Native V3 下单/验签回调，并在真机 MySQL 8.0 + Redis 7 + Nginx 环境执行最终压测后归档本变更至 `openspec/changes/archive/`。
