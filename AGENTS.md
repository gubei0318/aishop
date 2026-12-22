# AGENTS.md — AI小铺项目协作与踩坑约束

> 本文件位于仓库根目录，对本仓库内所有开发与排查任务持续生效。OpenSpec 规范驱动、范围锁定与代码安全红线见 [openspec/AGENTS.md](./openspec/AGENTS.md)。

## 1. 静态资源替换与缓存失效

- 覆盖同名图片、SVG、图标或二维码文件时，**必须**同步核查后端 `Cache-Control` 响应头，并在前端引入版本号/哈希参数（如 `frontend/src/components/store/SafeImage.vue` 中的 `ASSET_VERSION`）强制失效浏览器旧缓存，不能默认旧 URL 会自动刷新。
- 若发现用户本地已有运行中的后端或前端服务进程（例如 `8080` / `5174` 被占用），须直接核查该运行实例的实际响应内容与响应头，并在修改后明确提醒用户重启服务或刷新页面，避免“只在临时隔离端口验证通过、用户实际页面仍未生效”。

## 2. 无 BOM UTF-8 文件编码

- 在 Windows PowerShell 5.1 中生成或改写 `.svg`、`.json`、`.yml`、`.md` 及源码文件时，**严禁**使用会默认写入 UTF-8 BOM 的 `Set-Content -Encoding UTF8` 或 `Out-File -Encoding UTF8`。
- 须优先使用文件编辑/写入工具，或显式使用无 BOM UTF-8：`[System.IO.File]::WriteAllText($path, $text, [System.Text.UTF8Encoding]::new($false))`。

## 3. 视觉与图标改动必须“看图验收”

- UI、品牌样式与图标类改动，**不得**仅以 `HTTP 200`、元素可见、`naturalWidth > 0` 或非零尺寸作为验收通过标准。
- 必须在真实浏览器渲染后**直接打开截图**用视觉逐项核对实际图标图形、配色、对齐与文字溢出，并同时评估带有旧浏览器缓存的普通刷新场景是否会命中过期资源。

## 4. 歧义需求先对齐再实施

- 遇到“官方样式”“按原样改”等可能指向多种参照对象（例如参考原型站 vs 所售商品各自品牌官网）的表述时，先用一句话向用户确认参照目标后再开始实现，避免理解偏差导致返工。
