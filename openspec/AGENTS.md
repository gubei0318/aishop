# AGENTS.md — AI 编程与 OpenSpec 协作铁律

> 本文件约束所有参与 **AI小铺（aishop）** 仓库开发的 AI 编程代理（Cursor、Claude Code、Copilot 等）与协作者。违反以下任一红线的输出视为无效，不得合入主分支。

## 1. OpenSpec 规范驱动硬性门禁（Spec-First Gate）

1. **先规格后代码**：在没有已评审通过的 `openspec/changes/<change-id>/`（含 `.openspec.yaml`、`proposal.md`、`design.md`、`tasks.md`）之前，**MUST NOT** 编写或修改任何业务代码。
2. **禁止擅自越界**：当前阶段若任务要求“先改文档/规格、暂不动代码”，**MUST** 严格限定只改动 `doc/` 和 `openspec/` 下的 Markdown/YAML 文件。
3. **变更归档闭环**：当变更实现且所有测试通过后，必须将 delta 规格合并入 `openspec/specs/` 对应主规格，并将变更目录移入 `openspec/changes/archive/`，同步更新 `doc/` 中受影响的章节。

## 2. 范围锁定（Scope Lock）

- **MUST NOT** 擅自实现 [project.md](./project.md#42-明确排除范围out-of-scope须发起新-openspec-change-方可启动) 中标记为 Out-of-Scope 的能力（如购物车、余额钱包、优惠券、多支付通道、短信登录、自动打款、多租户 SaaS）。
- **MUST NOT** 顺带引入或修改与当前 `tasks.md` 无关的模块、依赖或数据库表。
- 若发现主规格与原型或安全约束存在冲突，**MUST** 停止编码并更新提案交由人工确认。

## 3. 契约一致性要求（Contract Consistency）

每次修改涉及跨层改动时，以下四处必须保持字段名、枚举值、错误码与权限标识完全一致：

1. 领域主规格：`openspec/specs/<domain>/spec.md`
2. 数据库脚本设计：[doc/4.数据库脚本设计.md](../doc/4.数据库脚本设计.md)
3. API 契约设计：[doc/5.API 接口设计.md](../doc/5.API%20接口设计.md)
4. 前端 UI 与组件规范：[doc/6.UI 前端开发.md](../doc/6.UI%20前端开发.md)

## 4. 编码安全与质量红线（Red Lines）

### 4.1 凭据与敏感数据
- **MUST NOT** 硬编码真实密码、Token、JWT 密钥、AES 加密密钥或微信支付证书内容。
- **MUST NOT** 在日志、异常堆栈、操作日志 `oper_param` / `json_result`、列表 API 响应中打印或返回明文卡密、用户密码、手机号完整明文（除非受审计的详情查看接口）。

### 4.2 后端编码（Java 17 / Spring Boot 3）
- 数据库访问 **MUST** 使用参数化查询（MyBatis-Plus / `#{}`），禁止 `${}` 拼接用户输入。
- 涉及锁卡、发货、退款、余额/返现状态流转的方法 **MUST** 标注 `@Transactional(rollbackFor = Exception.class)` 并具备幂等与防并发控制。
- 所有 `/api/v1/admin/**` 管理端接口 **MUST** 携带 `@PreAuthorize("@ss.hasPermi('...')")`，且必须验证调用方 JWT `realm == "admin"`。
- 重要写操作（卡密导入、手动补发、退款、任务审核、打款标记、站点配置修改）**MUST** 记录 `sys_oper_log`。
- 文件上传（截图/图标/二维码）**MUST** 校验扩展名、文件大小与魔数签名，重新生成 UUID 文件名并禁止执行权限。
- 禁止使用 `System.out.println`，统一使用 SLF4J；统一返回 `Result<T>` 包装。

### 4.3 前端编码（Vue 3 / TypeScript）
- C 端（`member`）与 B 端（`admin`）Token、Pinia Store、Axios 实例必须严格隔离，避免后台 Token 污染前台或前台访问后台。
- 后台所有操作按钮 **MUST** 使用 `v-hasPermi` 指令控制显隐（仅作体验优化，真正鉴权在后端）。
- 商品与素材 `<img>` 标签 **MUST** 绑定 `@error` 兜底本地占位图，禁止硬编码外部第三方图床链接。
- 所有表单输入（手机号、用户名、密码、验证码、数量步进器）**MUST** 做客户端边界校验与 `loading` 防重复提交。

## 5. 测试与验收门禁（Verification Gate）

在将 `tasks.md` 中任一条目标记为 `[x]` 之前，AI 代理必须确认：

1. 对应的 `openspec/specs/<domain>/spec.md` 中每一条 `Given / When / Then` 验收场景均已有自动化测试或可复现的检查步骤覆盖。
2. 并发锁卡、重复支付回调、订单超时释放、卡密加解密往返、双域 JWT 越权拦截、手机号查单限流等关键路径 **MUST** 有独立单元测试/集成测试并通过。
3. 后端 `mvn test`、前端 `npm run type-check && npm run lint && npm run test` 无报错（待代码初始化后执行）。
4. 变更未引入任何硬编码密钥、调试日志或未授权的第三方外链图片。

## 6. 工作流提示词约定

执行具体任务时，请显式引用以下上下文：

```text
@openspec/project.md
@openspec/AGENTS.md
@openspec/specs/<对应领域>/spec.md
@openspec/changes/<变更ID>/proposal.md
@openspec/changes/<变更ID>/design.md
@openspec/changes/<变更ID>/tasks.md
```

---

> 文档版本：v2.0  
> 最后更新：2026-12-22
