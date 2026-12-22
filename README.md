# AI小铺（aishop）

基于 `openspec/` 规范驱动开发的 **AI 工具账号与上网流量一站式自动发货商城**。

- **C 端前台商城**：官方品牌风格卡片（OpenAI / Claude / Codex / Cursor / Gemini / Google / Duolingo / Apple ID / 高速专线）、同源 SVG 图标、商品详情、手机号查单、任务大厅。
- **B 端可视化管理台（`/admin`）**：店铺销量 / GMV ECharts 可视化看板、CSV 导出、商品/SKU、AES-256-GCM 加密卡密库存池、订单补发/退款、任务审核、站点配置与 RBAC。
- **支付对接**：**数捷PAY V2（`SHA256WithRSA`，支付宝 `alipay`）**，支持统一下单、前端二维码渲染、跳转/收银台兜底、异步回调验签及主动查单兜底。

## 目录结构

- `openspec/`：规范体系（`project.md`、`AGENTS.md`、7 大领域 `specs/`、`changes/`）
- `doc/`：全套 9 份工程文档
- `backend/`：Java 17 / Spring Boot 3.5 / MyBatis-Plus / 双域 JWT / 加密卡密池 / 数捷PAY V2 / `Dockerfile`
- `frontend/`：Vue 3 + TypeScript + Vite 6 + Pinia + Element Plus / ECharts / `Dockerfile`
- `deploy/nginx.conf`：生产 Nginx 反向代理、SPA 路由、安全头与 HTTPS 模板
- `docker-compose.yml`：本地开发 MySQL 8.0 + Redis 7 编排
- `docker-compose.prod.yml`：生产全栈编排（MySQL 8.0 + Redis 7 + Backend + Frontend/Nginx）
- `.github/workflows/ci-deploy.yml`：GitHub Actions CI 测试、GHCR 镜像发布与 SSH 自动部署

## 快速启动

### 方式 A：`local` 零依赖本地模式（推荐快速体验）
使用 H2 内存库与内存缓存，自动填充演示数据与开发模拟支付：

```powershell
# 终端 1：后端（端口 8080）
cd backend
mvn spring-boot:run "-Dspring-boot.run.profiles=local"

# 终端 2：前端（端口 5174）
cd frontend
npm ci
npm run dev
```

访问：
- C 端前台：`http://localhost:5174/`
- B 端管理后台：`http://localhost:5174/admin`
- 接口文档（仅非 prod）：`http://localhost:8080/doc.html`

> 本地联调真实数捷PAY 时，在 `backend/.env.local`（已被 `.gitignore` 忽略）中填入 `SHUJIEPAY_PID`、`SHUJIEPAY_PRIVATE_KEY`、`SHUJIEPAY_PLATFORM_PUBLIC_KEY` 并将 `AISHOP_PAY_MOCK_ENABLED=false`。

### 方式 B：生产部署（Docker Compose + GitHub Actions）
1. 在服务器创建 `/opt/aishop/.env.prod`（参考 `.env.prod.example`，`chmod 600`），填入强随机 `DB_*`、`REDIS_PASSWORD`、`MEMBER_JWT_SECRET`、`ADMIN_JWT_SECRET`、`CARD_ENCRYPT_KEY`、`INIT_ADMIN_USERNAME` / `INIT_ADMIN_PASSWORD`（≥ 12 位）与数捷PAY V2 配置。
2. 首次启动会自动导入纯净生产基础数据 [init-prod-base.sql](backend/src/main/resources/db/init-prod-base.sql)（不含任何演示商品/卡密/订单），并由 `ProdAdminBootstrap` 自动创建初始超级管理员账号。
3. 在 GitHub 仓库 `Settings -> Secrets and variables -> Actions` 配置以下 Secrets 后，每次推送 `main` 将自动完成测试、构建镜像、推送 GHCR 并 SSH 更新服务器：

| Secret 名称 | 必填 | 说明 |
| --- | --- | --- |
| `DEPLOY_HOST` | 是 | 云服务器公网 IP 或域名 |
| `DEPLOY_USER` | 是 | SSH 登录用户名（如 `ubuntu` / `root`） |
| `DEPLOY_SSH_KEY` | 是 | SSH 私钥全文 |
| `DEPLOY_PORT` | 否 | SSH 端口（默认 `22`） |
| `DEPLOY_PATH` | 否 | 服务器部署目录（默认 `/opt/aishop`） |
| `GHCR_TOKEN` | 否 | 若 GHCR 镜像设为私有，填入具备 `read:packages` 的 Token |

> 完整部署、HTTPS、备份与回滚步骤见 [doc/9.部署上线.md](doc/9.部署上线.md)。

## 测试与构建

```powershell
cd backend; mvn test
cd frontend; npm run type-check; npm run lint; npm run test; npm run build
```
