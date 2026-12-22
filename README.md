# AI小铺（aishop）

基于 `openspec/` 规范驱动开发的 **AI工具与上网服务一站式数字商品自动发货平台**（参考原型：`https://aishopx.cn/`）。

## 目录结构

- `openspec/`：规范体系（`project.md`、`AGENTS.md`、7 大领域 `specs/`、`changes/0001-bootstrap-aishop-mvp/`）
- `doc/`：全套 9 份工程文档（v2.0）
- `backend/`：Java 17+ / Spring Boot 3.5 / MyBatis-Plus / 双域 JWT / 加密卡密池 / 微信支付 V3（含 Mock 适配器）
- `frontend/`：Vue 3 + TypeScript + Vite 5 + Pinia（C 端浅色商城 + B 端 `/admin` Element Plus 懒加载分包）

## 快速启动

### 方式 A：`local` 零依赖本地模式（推荐快速体验）
无需启动 Docker，使用内存模式 MySQL 兼容库（H2）与内存缓存/限流器，自动填充演示数据与开发模拟支付：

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

> 默认本地开发账号仅在 `dev`/`local`/`test` Profile 自动初始化（见 `DevDataInitializer`）；`prod` 生产环境强制要求环境变量注入真实密钥，并自动关闭 Mock 支付与 Swagger 文档。

### 方式 B：`dev` 模式（Docker MySQL 8.0 + Redis 7）
```powershell
Copy-Item .env.example .env
# 编辑 .env 填入开发凭据（默认 MySQL 映射到 3307 避免与本机 3306 冲突）
docker compose up -d
cd backend; mvn spring-boot:run "-Dspring-boot.run.profiles=dev"
```

## 测试与构建

```powershell
cd backend; mvn test
cd frontend; npm run type-check; npm run lint; npm run test; npm run build
```
