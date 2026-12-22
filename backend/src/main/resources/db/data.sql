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

-- 10 个原型分类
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

-- 18 个原型基线商品（2 页，每页 9 张）
INSERT IGNORE INTO `biz_product` (`id`, `category_id`, `card_variant`, `title`, `subtitle`, `icon_url`, `region`, `badge_text`, `tags_json`, `highlights_json`, `description`, `notice`, `tutorial_json`, `sales_count`, `sort_order`, `status`) VALUES
(1, 8, 'STANDARD', '5000G流量/月付', '高速稳定多地区节点，适合重度开发与视频', '/api/v1/public/assets/icons/network.svg', '', '热销', '[{"label":"高速网络","color":"green"},{"label":"多设备","color":"blue"}]', '["高速节点专线","支持多设备同时在线","自动发货即买即用","售后群实时答疑"]', '<p>5000G 月付高速流量套餐，下单后自动发放订阅凭证，覆盖主流开发与创作场景。</p>', '<p>1. 数字虚拟商品，支付成功后自动发货。<br>2. 请填写正确手机号接收订单通知。<br>3. 套餐有效期内可进群申请售后支持。</p>', '[{"step":"01","title":"获取订阅信息","desc":"支付成功后弹窗展示或通过手机号查单提取。"},{"step":"02","title":"导入客户端","desc":"打开常用客户端粘贴订阅地址并同步节点。"},{"step":"03","title":"开始使用","desc":"选择低延迟节点即可畅享高速连接。"}]', 186, 1, 1),
(2, 10, 'STANDARD', 'Google独享账号', '一手独享注册，同源素材无裂图，即买即用', '/api/v1/public/assets/icons/google.svg', '', '推荐', '[{"label":"独享账号","color":"blue"},{"label":"有质保","color":"blue"}]', '["官方纯净注册","独立密保可改","自动发货","售后保障"]', '<p>高质量 Google 独享账号，适合绑定各类 AI 工具与开发平台。</p>', '<p>1. 虚拟账号一经售出不支持无理由退换。<br>2. 首次登录后建议绑定本人安全信息。</p>', '[{"step":"01","title":"获取账号","desc":"付款后自动展示账号与初始密码。"},{"step":"02","title":"登录使用","desc":"使用干净网络环境登录并按提示完成验证。"},{"step":"03","title":"开始使用","desc":"修改密码并开启二次验证保障安全。"}]', 142, 2, 1),
(3, 1, 'STANDARD', 'ChatGPT Pro 5x', '高频推理与代码生成旗舰档，官方直充稳定', '/api/v1/public/assets/icons/chatgpt.svg', '', '热销', '[{"label":"官方正品","color":"blue"},{"label":"有质保","color":"blue"}]', '["官方直充渠道","独享数据隔离","自动发货","质保支持"]', '<p>ChatGPT Pro 5x 官方直充档位，满足重度研发、长文档分析与多模态需求。</p>', '<p>1. 请勿共享给陌生多人同时登录。<br>2. 质保期内非违规问题联系群内客服处理。</p>', '[{"step":"01","title":"获取账号","desc":"支付完成后立即获取登录凭证。"},{"step":"02","title":"登录使用","desc":"访问官网输入账号信息登录。"},{"step":"03","title":"开始使用","desc":"即可开启旗舰模型对话与工具调用。"}]', 96, 3, 1),
(4, 1, 'STANDARD', 'ChatGPT 网页免费账号', '轻量体验入门首选，支持即刻网页端使用', '/api/v1/public/assets/icons/chatgpt.svg', '', '', '[{"label":"入门","color":"blue"},{"label":"自动发货","color":"green"}]', '["官方纯净号","独享不共享","下单即发","新手友好"]', '<p>入门级 ChatGPT 网页端账号，适合日常问答与轻度体验。</p>', '<p>1. 下单后自动发货。<br>2. 建议尽快修改个人密码。</p>', '[{"step":"01","title":"获取账号","desc":"在支付成功页或查单页复制账号信息。"},{"step":"02","title":"登录使用","desc":"打开网页端登录。"},{"step":"03","title":"开始使用","desc":"开始你的 AI 对话体验。"}]', 318, 4, 1),
(5, 8, 'STANDARD', '5000G流量/一次性', '永久不过期按量计费，适合备用与团队分发', '/api/v1/public/assets/icons/network.svg', '', '推荐', '[{"label":"高速网络","color":"green"},{"label":"不限时","color":"orange"}]', '["用完即止无月租","高速专线","多设备兼容","售后支持"]', '<p>一次性 5000G 流量包，无到期时间压力，按实际使用量扣减。</p>', '<p>1. 一次性流量包用完即止。<br>2. 支持多客户端通用。</p>', '[{"step":"01","title":"获取订阅","desc":"自动发放专属订阅链接。"},{"step":"02","title":"导入配置","desc":"在客户端导入订阅。"},{"step":"03","title":"开始使用","desc":"按需连接即可。"}]', 129, 5, 1),
(6, 3, 'STANDARD', 'Codex Pro 5x', 'Codex Pro 5x 官方直冲，下单后自动发货', '/api/v1/public/assets/icons/codex.svg', '', '推荐', '[{"label":"官方直冲","color":"blue"},{"label":"有质保","color":"blue"},{"label":"官方正品","color":"blue"},{"label":"独享账号","color":"blue"}]', '["官方正品","账号质保","自动发货","售后支持"]', '<p>Codex Pro 5x 官方直冲，下单后自动发货。</p>', '<p>1. 数字虚拟商品，支付成功后自动发货。<br>2. 请填写正确手机号接收账号信息。<br>3. 账号在质保期内可申请售后。</p>', '[{"step":"01","title":"获取账号","desc":"支付成功后系统自动发放账号或兑换码。"},{"step":"02","title":"登录使用","desc":"按附带说明登录对应平台并激活权益。"},{"step":"03","title":"开始使用","desc":"享受完整 Codex Pro 5x 开发体验。"}]', 84, 6, 1),
(7, 8, 'STANDARD', '500G流量/月付', '日常办公浏览入门档，性价比高即买即用', '/api/v1/public/assets/icons/network.svg', '', '', '[{"label":"高速网络","color":"green"},{"label":"入门","color":"blue"}]', '["月付灵活续订","稳定低延迟","多设备","自动发货"]', '<p>适合个人日常检索、文档查阅与轻量办公使用。</p>', '<p>1. 周期自发放之日起算 30 天。</p>', '[{"step":"01","title":"获取订阅","desc":"支付后秒发凭证。"},{"step":"02","title":"导入客户端","desc":"粘贴订阅地址。"},{"step":"03","title":"开始使用","desc":"一键连接。"}]', 274, 7, 1),
(8, 2, 'STANDARD', 'Cursor Premium', 'AI 编程 IDE 会员独享号，大幅提升研发效率', '/api/v1/public/assets/icons/cursor.svg', '', '热销', '[{"label":"官方直冲","color":"blue"},{"label":"独享账号","color":"blue"}]', '["Cursor官方号","代码补全高速","自动发货","质保30天"]', '<p>Cursor 官方订阅账号，支持 Agent 模式与高频智能补全。</p>', '<p>1. 虚拟商品售出后质保 30 天。<br>2. 请遵守平台使用规范。</p>', '[{"step":"01","title":"获取账号","desc":"下单支付自动发放。"},{"step":"02","title":"登录 IDE","desc":"打开 Cursor 登录授权。"},{"step":"03","title":"开始编程","desc":"畅享高效 AI 辅助编码。"}]', 205, 8, 1),
(9, 8, 'STANDARD', '1000G流量/一次性', '轻量按量流量包，随用随停无过期焦虑', '/api/v1/public/assets/icons/network.svg', '', '', '[{"label":"高速网络","color":"green"},{"label":"入门","color":"blue"}]', '["一次性计费","不限时用完止","多设备","自动发货"]', '<p>1000G 一次性流量包，适合作为备用流量或低频用户。</p>', '<p>1. 一次性包不支持中途拆分转移。</p>', '[{"step":"01","title":"获取订阅","desc":"支付后立即发放。"},{"step":"02","title":"导入客户端","desc":"导入订阅链接。"},{"step":"03","title":"开始使用","desc":"即刻连接。"}]', 164, 9, 1),
(10, 4, 'STANDARD', 'Gemini Advanced 独享', '长上下文多模态模型，适合研究与办公', '/api/v1/public/assets/icons/gemini.svg', '', '推荐', '[{"label":"官方正品","color":"blue"},{"label":"有质保","color":"blue"}]', '["超长上下文","多模态能力","独享隔离","自动发货"]', '<p>Gemini Advanced 独享会员账号，支持超长文档与图片代码多模态处理。</p>', '<p>1. 质保期内如遇异常请联系客服。</p>', '[{"step":"01","title":"获取账号","desc":"自动发放账号凭证。"},{"step":"02","title":"登录使用","desc":"登录官网。"},{"step":"03","title":"开始使用","desc":"开启多模态创作。"}]', 73, 10, 1),
(11, 5, 'STANDARD', 'Claude Pro 独享号', '长文本与代码质量标杆，独立数据隐私', '/api/v1/public/assets/icons/claude.svg', '', '热销', '[{"label":"官方正品","color":"blue"},{"label":"独享账号","color":"blue"}]', '["代码与写作强项","数据隔离","自动发货","售后支持"]', '<p>Claude Pro 独享账号，适合高质量代码重构与长篇分析。</p>', '<p>1. 请保持稳定环境登录。</p>', '[{"step":"01","title":"获取账号","desc":"支付后秒发。"},{"step":"02","title":"登录使用","desc":"访问官网登录。"},{"step":"03","title":"开始使用","desc":"体验专业写作与编码。"}]', 118, 11, 1),
(12, 6, 'STANDARD', 'Muse AI 专业号', '创意设计与多模态生成工具账号', '/api/v1/public/assets/icons/muse.svg', '', '', '[{"label":"官方正品","color":"blue"},{"label":"自动发货","color":"green"}]', '["专业版权益","创意效率倍增","自动发货","售后保障"]', '<p>Muse AI 专业版账号，下单后自动发放。</p>', '<p>1. 虚拟商品下单前请确认规格。</p>', '[{"step":"01","title":"获取账号","desc":"自动发货。"},{"step":"02","title":"登录使用","desc":"登录平台。"},{"step":"03","title":"开始使用","desc":"开启创作。"}]', 42, 12, 1),
(13, 7, 'STANDARD', '多邻国 Super 年卡', '外语学习无广告无限红心，官方权益', '/api/v1/public/assets/icons/duolingo.svg', '', '', '[{"label":"入门","color":"blue"},{"label":"有质保","color":"blue"}]', '["无广告体验","无限红心","官方权益","自动发货"]', '<p>多邻国 Super 会员兑换权益，支持多端同步学习。</p>', '<p>1. 下单后请尽快激活兑换。</p>', '[{"step":"01","title":"获取兑换码","desc":"支付完成立即下发。"},{"step":"02","title":"登录激活","desc":"在账号设置中兑换。"},{"step":"03","title":"开始学习","desc":"开启每日外语打卡。"}]', 67, 13, 1),
(14, 2, 'STANDARD', 'Cursor Pro+ 团队档', '更多高级模型额度，面向核心开发者', '/api/v1/public/assets/icons/cursor.svg', '', '', '[{"label":"官方直冲","color":"blue"},{"label":"有质保","color":"blue"}]', '["高额度调用","官方正品","自动发货","群内售后"]', '<p>Cursor Pro+ 增强额度账号。</p>', '<p>1. 虚拟商品请妥善保管凭证。</p>', '[{"step":"01","title":"获取账号","desc":"付款秒发。"},{"step":"02","title":"登录使用","desc":"登录客户端。"},{"step":"03","title":"开始使用","desc":"畅享增强额度。"}]', 51, 14, 1),
(15, 1, 'STANDARD', 'ChatGPT Plus 月卡', '经典订阅档位，覆盖 GPT 与插件生态', '/api/v1/public/assets/icons/chatgpt.svg', '', '推荐', '[{"label":"官方正品","color":"blue"},{"label":"有质保","color":"blue"}]', '["质保30天","独享账号","自动发货","售后无忧"]', '<p>ChatGPT Plus 经典月卡，官方订阅稳定可靠。</p>', '<p>1. 质保 30 天内掉线可进群售后。</p>', '[{"step":"01","title":"获取账号","desc":"自动发放。"},{"step":"02","title":"登录使用","desc":"官网登录。"},{"step":"03","title":"开始使用","desc":"使用 Plus 全部功能。"}]', 412, 15, 1),
(16, 9, 'ACCOUNT_MASKED', 'Apple ID 中国区', '纯净中国区 Apple ID，付款后查看账号密码', '/api/v1/public/assets/icons/apple.svg', '中国', '', '[]', '["纯净注册","自动发货"]', '<p>中国区 Apple ID 独享账号，购买后自动解锁完整账号与密码。</p>', '<p>1. 请仅在 App Store 登录下载，勿登录 iCloud。</p>', '[{"step":"01","title":"获取账号","desc":"支付成功自动显示。"},{"step":"02","title":"登录商店","desc":"仅登录 App Store。"},{"step":"03","title":"开始下载","desc":"下载所需应用。"}]', 88, 16, 1),
(17, 9, 'ACCOUNT_MASKED', 'Apple ID 香港区', '纯净香港区 Apple ID，付款后查看账号密码', '/api/v1/public/assets/icons/apple.svg', '香港', '', '[]', '["纯净注册","自动发货"]', '<p>香港区 Apple ID 独享账号。</p>', '<p>1. 请仅在 App Store 登录下载，勿登录 iCloud。</p>', '[{"step":"01","title":"获取账号","desc":"支付成功自动显示。"},{"step":"02","title":"登录商店","desc":"仅登录 App Store。"},{"step":"03","title":"开始下载","desc":"下载所需应用。"}]', 135, 17, 1),
(18, 9, 'ACCOUNT_MASKED', 'Apple ID 美国区', '纯净美国区 Apple ID，付款后查看账号密码', '/api/v1/public/assets/icons/apple.svg', '美国', '', '[]', '["纯净注册","自动发货"]', '<p>美国区 Apple ID 独享账号，适合下载美区 AI 工具应用。</p>', '<p>1. 请仅在 App Store 登录下载，勿登录 iCloud。</p>', '[{"step":"01","title":"获取账号","desc":"支付成功自动显示。"},{"step":"02","title":"登录商店","desc":"仅登录 App Store。"},{"step":"03","title":"开始下载","desc":"下载所需应用。"}]', 219, 18, 1);

-- 商品 SKU（含多规格示例：Codex Pro 5x 与流量套餐）
INSERT IGNORE INTO `biz_product_sku` (`id`, `product_id`, `sku_name`, `billing_cycle`, `price`, `max_per_order`, `is_default`, `sort_order`, `status`) VALUES
(1, 1, '月付 5000G', 'MONTHLY', 98.00, 5, 1, 1, 1),
(2, 2, '独享标准版', 'CUSTOM', 78.00, 5, 1, 1, 1),
(3, 3, '月付官方直充', 'MONTHLY', 820.00, 3, 1, 1, 1),
(4, 4, '网页入门号', 'ONCE', 40.00, 10, 1, 1, 1),
(5, 5, '一次性 5000G', 'ONCE', 268.00, 5, 1, 1, 1),
(6, 6, '标准直充', 'CUSTOM', 820.00, 5, 1, 1, 1),
(7, 6, '季付尊享', 'CUSTOM', 2299.00, 2, 0, 2, 1),
(8, 7, '月付 500G', 'MONTHLY', 48.00, 10, 1, 1, 1),
(9, 8, '官方月付', 'MONTHLY', 219.00, 5, 1, 1, 1),
(10, 9, '一次性 1000G', 'ONCE', 98.00, 10, 1, 1, 1),
(11, 10, '独享月卡', 'MONTHLY', 128.00, 5, 1, 1, 1),
(12, 11, '独享月卡', 'MONTHLY', 168.00, 5, 1, 1, 1),
(13, 12, '专业版月卡', 'MONTHLY', 88.00, 5, 1, 1, 1),
(14, 13, '年卡兑换码', 'ONCE', 119.00, 5, 1, 1, 1),
(15, 14, 'Pro+ 月付', 'MONTHLY', 399.00, 3, 1, 1, 1),
(16, 15, 'Plus 月卡', 'MONTHLY', 148.00, 5, 1, 1, 1),
(17, 16, '中国区独享', 'ONCE', 19.90, 5, 1, 1, 1),
(18, 17, '香港区独享', 'ONCE', 24.90, 5, 1, 1, 1),
(19, 18, '美国区独享', 'ONCE', 29.90, 5, 1, 1, 1);

-- 实时成交脱敏播报初始记录
INSERT IGNORE INTO `biz_deal_ticker` (`masked_buyer`, `action_text`, `product_name`, `detail_tag`, `source_type`, `sort_order`, `status`) VALUES
('15****82', '拍下了', 'ChatGPT Plus 账号', '质保30天', 'CURATED', 1, 1),
('wu****om', '拍下了', 'Cursor Premium 账号', '官方直冲', 'CURATED', 2, 1),
('zhang****56', '拍下了', 'Codex Pro 5x 账号', '王牌套餐', 'CURATED', 3, 1),
('sunny****12', '拍下了', '1000G流量/一次性', '高速套餐', 'CURATED', 4, 1),
('13****49', '拍下了', '500G流量/月付', '入门体验', 'CURATED', 5, 1),
('lin****88', '拍下了', 'Claude Pro 独享号', '数据隔离', 'CURATED', 6, 1);
