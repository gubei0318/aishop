-- AI小铺（aishop）生产环境纯净基础数据初始化脚本
-- 仅包含：角色、菜单与按钮权限、基础站点配置、10 个商品分类框架。
-- 不包含：演示商品、演示 SKU、演示卡密、演示订单、演示播报、硬编码管理员账号/密码。
-- 管理员账号由 ProdAdminBootstrap 在 prod Profile 首次启动时根据环境变量自动创建。

-- 初始角色
INSERT IGNORE INTO `sys_role` (`id`, `role_name`, `role_key`, `role_sort`, `status`, `remark`) VALUES
(1, '超级管理员', 'admin', 1, 1, '拥有全部后台权限'),
(2, '运营查看员', 'operator', 2, 1, '仅可查看仪表盘与订单');

-- 初始菜单与按钮权限
INSERT IGNORE INTO `sys_menu` (`id`, `parent_id`, `menu_name`, `menu_type`, `path`, `component`, `perms`, `order_num`, `visible`, `status`) VALUES
(1, 0, '仪表盘', 'C', '/admin/dashboard', 'DashboardView', 'dashboard:view', 1, 1, 1),
(2, 0, '商品与分类', 'C', '/admin/catalog', 'CatalogManageView', 'product:list', 2, 1, 1),
(201, 2, '商品编辑', 'F', '', NULL, 'product:edit', 1, 0, 1),
(202, 2, '分类管理', 'F', '', NULL, 'category:edit', 2, 0, 1),
(3, 0, '卡密库存池', 'C', '/admin/cards', 'CardInventoryView', 'card:list', 3, 1, 1),
(301, 3, '批量导入', 'F', '', NULL, 'card:import', 1, 0, 1),
(302, 3, '作废卡密', 'F', '', NULL, 'card:invalid', 2, 0, 1),
(4, 0, '订单管理', 'C', '/admin/orders', 'OrderManageView', 'order:list', 4, 1, 1),
(401, 4, '人工补发', 'F', '', NULL, 'order:redeliver', 1, 0, 1),
(402, 4, '人工退款', 'F', '', NULL, 'order:refund', 2, 0, 1),
(5, 0, '任务与返现', 'C', '/admin/tasks', 'TaskAuditView', 'task:manage', 5, 1, 1),
(501, 5, '任务审核', 'F', '', NULL, 'task:audit', 1, 0, 1),
(502, 5, '返现登记', 'F', '', NULL, 'task:payout', 2, 0, 1),
(6, 0, '站点配置', 'C', '/admin/config', 'SiteConfigView', 'config:edit', 6, 1, 1),
(7, 0, '权限与日志', 'C', '/admin/system', 'SystemRbacView', 'sys:user', 7, 1, 1),
(701, 7, '角色管理', 'F', '', NULL, 'sys:role', 1, 0, 1),
(702, 7, '菜单管理', 'F', '', NULL, 'sys:menu', 2, 0, 1),
(703, 7, '审计日志', 'F', '', NULL, 'sys:log', 3, 0, 1);

-- 角色菜单关联（operator 仅 dashboard:view 与 order:list）
INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES
(1,1),(1,2),(1,201),(1,202),(1,3),(1,301),(1,302),(1,4),(1,401),(1,402),(1,5),(1,501),(1,502),(1,6),(1,7),(1,701),(1,702),(1,703),
(2,1),(2,4);

-- 站点公开默认配置
INSERT IGNORE INTO `biz_site_config` (`config_key`, `config_value`, `is_public`, `remark`) VALUES
('site_title', 'AI小铺 - AI工具与上网服务，一站式购买', 1, '站点标题'),
('brand_name', 'AI小铺', 1, '品牌名'),
('qq_group_no', '3511278651', 1, 'QQ售卖群号'),
('qq_group_qr_url', '/api/v1/public/assets/group-qr.svg', 1, 'QQ群二维码同源路径'),
('external_sms_url', 'https://codexbox.cn/', 1, '自助接码外链'),
('mobile_checkout_enabled', 'false', 1, '是否允许移动端直接下单'),
('disclaimer_text', '本站商品为虚拟商品，购买即视为同意风险提示与免责声明。', 1, '页脚虚拟商品免责声明');

-- 10 个商品分类框架（上线后可在管理后台新增/调整真实商品与定价）
INSERT IGNORE INTO `biz_category` (`id`, `code`, `name`, `group_type`, `icon_url`, `sort_order`, `status`) VALUES
(1, 'chatgpt', 'ChatGPT', 'AI_TOOL', '/api/v1/public/assets/icons/chatgpt.svg', 1, 1),
(2, 'cursor', 'Cursor官方号', 'AI_TOOL', '/api/v1/public/assets/icons/cursor.svg', 2, 1),
(3, 'codex', 'Codex', 'AI_TOOL', '/api/v1/public/assets/icons/codex.svg', 3, 1),
(4, 'gemini', 'Gemini账号', 'AI_TOOL', '/api/v1/public/assets/icons/gemini.svg', 4, 1),
(5, 'claude', 'Claude', 'AI_TOOL', '/api/v1/public/assets/icons/claude.svg', 5, 1),
(6, 'muse', 'muse账号', 'AI_TOOL', '/api/v1/public/assets/icons/muse.svg', 6, 1),
(7, 'duolingo', '多邻国', 'AI_TOOL', '/api/v1/public/assets/icons/duolingo.svg', 7, 1),
(8, 'network', '流量套餐', 'NETWORK', '/api/v1/public/assets/icons/network.svg', 8, 1),
(9, 'apple-id', 'Apple ID账号', 'ACCOUNT', '/api/v1/public/assets/icons/apple.svg', 9, 1),
(10, 'google', 'Google账号', 'ACCOUNT', '/api/v1/public/assets/icons/google.svg', 10, 1);
