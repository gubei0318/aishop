CREATE TABLE IF NOT EXISTS `sys_user` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT,
  `user_name`   VARCHAR(32)  NOT NULL,
  `nick_name`   VARCHAR(32)  NOT NULL,
  `password`    VARCHAR(100) NOT NULL,
  `status`      TINYINT(1)   NOT NULL DEFAULT 1,
  `login_ip`    VARCHAR(64)  DEFAULT '',
  `login_time`  DATETIME     DEFAULT NULL,
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `create_by`   VARCHAR(64)  DEFAULT '',
  `update_by`   VARCHAR(64)  DEFAULT '',
  `deleted`     TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sys_user_user_name` (`user_name`)
);

CREATE TABLE IF NOT EXISTS `sys_role` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT,
  `role_name`   VARCHAR(32)  NOT NULL,
  `role_key`    VARCHAR(64)  NOT NULL,
  `role_sort`   INT          NOT NULL DEFAULT 0,
  `status`      TINYINT(1)   NOT NULL DEFAULT 1,
  `remark`      VARCHAR(255) DEFAULT '',
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `deleted`     TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sys_role_role_key` (`role_key`)
);

CREATE TABLE IF NOT EXISTS `sys_menu` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT,
  `parent_id`   BIGINT       NOT NULL DEFAULT 0,
  `menu_name`   VARCHAR(50)  NOT NULL,
  `menu_type`   CHAR(1)      NOT NULL,
  `path`        VARCHAR(128) DEFAULT '',
  `component`   VARCHAR(128) DEFAULT NULL,
  `perms`       VARCHAR(100) DEFAULT NULL,
  `order_num`   INT          NOT NULL DEFAULT 0,
  `visible`     TINYINT(1)   NOT NULL DEFAULT 1,
  `status`      TINYINT(1)   NOT NULL DEFAULT 1,
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `sys_user_role` (
  `user_id` BIGINT NOT NULL,
  `role_id` BIGINT NOT NULL,
  PRIMARY KEY (`user_id`, `role_id`)
);

CREATE TABLE IF NOT EXISTS `sys_role_menu` (
  `role_id` BIGINT NOT NULL,
  `menu_id` BIGINT NOT NULL,
  PRIMARY KEY (`role_id`, `menu_id`)
);

CREATE TABLE IF NOT EXISTS `sys_oper_log` (
  `id`             BIGINT        NOT NULL AUTO_INCREMENT,
  `title`          VARCHAR(64)   NOT NULL,
  `business_type`  VARCHAR(24)   NOT NULL,
  `oper_name`      VARCHAR(64)   NOT NULL,
  `oper_ip`        VARCHAR(64)   DEFAULT '',
  `request_method` VARCHAR(10)   DEFAULT '',
  `oper_url`       VARCHAR(255)  DEFAULT '',
  `oper_param`     TEXT,
  `json_result`    TEXT,
  `status`         TINYINT(1)    NOT NULL DEFAULT 1,
  `error_msg`      VARCHAR(1000) DEFAULT '',
  `cost_time`      BIGINT        DEFAULT 0,
  `oper_time`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `biz_member` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT,
  `username`      VARCHAR(32)  NOT NULL,
  `password_hash` VARCHAR(100) NOT NULL,
  `status`        TINYINT(1)   NOT NULL DEFAULT 1,
  `last_login_ip` VARCHAR(64)  DEFAULT '',
  `last_login_at` DATETIME     DEFAULT NULL,
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `deleted`       TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_biz_member_username` (`username`)
);

CREATE TABLE IF NOT EXISTS `biz_category` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT,
  `code`        VARCHAR(32)  NOT NULL,
  `name`        VARCHAR(50)  NOT NULL,
  `group_type`  VARCHAR(16)  NOT NULL,
  `icon_url`    VARCHAR(255) DEFAULT '',
  `sort_order`  INT          NOT NULL DEFAULT 0,
  `status`      TINYINT(1)   NOT NULL DEFAULT 1,
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `deleted`     TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_biz_category_code` (`code`)
);

CREATE TABLE IF NOT EXISTS `biz_product` (
  `id`              BIGINT        NOT NULL AUTO_INCREMENT,
  `category_id`     BIGINT        NOT NULL,
  `card_variant`    VARCHAR(24)   NOT NULL DEFAULT 'STANDARD',
  `title`           VARCHAR(100)  NOT NULL,
  `subtitle`        VARCHAR(200)  DEFAULT '',
  `icon_url`        VARCHAR(255)  DEFAULT '',
  `region`          VARCHAR(32)   DEFAULT '',
  `badge_text`      VARCHAR(16)   DEFAULT '',
  `tags_json`       VARCHAR(500)  DEFAULT '[]',
  `highlights_json` VARCHAR(800)  DEFAULT '[]',
  `description`     TEXT,
  `notice`          TEXT,
  `tutorial_json`   TEXT,
  `sales_count`     INT           NOT NULL DEFAULT 0,
  `sort_order`      INT           NOT NULL DEFAULT 0,
  `status`          TINYINT(1)    NOT NULL DEFAULT 1,
  `create_time`     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `create_by`       VARCHAR(64)   DEFAULT '',
  `update_by`       VARCHAR(64)   DEFAULT '',
  `deleted`         TINYINT(1)    NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `biz_product_sku` (
  `id`            BIGINT        NOT NULL AUTO_INCREMENT,
  `product_id`    BIGINT        NOT NULL,
  `sku_name`      VARCHAR(64)   NOT NULL,
  `billing_cycle` VARCHAR(16)   DEFAULT 'ONCE',
  `price`         DECIMAL(10,2) NOT NULL,
  `max_per_order` INT           NOT NULL DEFAULT 10,
  `is_default`    TINYINT(1)    NOT NULL DEFAULT 0,
  `sort_order`    INT           NOT NULL DEFAULT 0,
  `status`        TINYINT(1)    NOT NULL DEFAULT 1,
  `create_time`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `deleted`       TINYINT(1)    NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `biz_card_inventory` (
  `id`              BIGINT       NOT NULL AUTO_INCREMENT,
  `sku_id`          BIGINT       NOT NULL,
  `content_cipher`  TEXT         NOT NULL,
  `content_mask`    VARCHAR(128) NOT NULL,
  `content_hash`    CHAR(64)     NOT NULL,
  `key_version`     VARCHAR(16)  NOT NULL DEFAULT 'v1',
  `status`          VARCHAR(16)  NOT NULL DEFAULT 'AVAILABLE',
  `locked_order_id` BIGINT       DEFAULT NULL,
  `locked_until`    DATETIME     DEFAULT NULL,
  `sold_order_id`   BIGINT       DEFAULT NULL,
  `sold_time`       DATETIME     DEFAULT NULL,
  `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `create_by`       VARCHAR(64)  DEFAULT '',
  `deleted`         TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_biz_card_sku_hash` (`sku_id`, `content_hash`)
);

CREATE TABLE IF NOT EXISTS `biz_order` (
  `id`               BIGINT        NOT NULL AUTO_INCREMENT,
  `order_no`         CHAR(18)      NOT NULL,
  `member_id`        BIGINT        DEFAULT NULL,
  `product_id`       BIGINT        NOT NULL,
  `sku_id`           BIGINT        NOT NULL,
  `product_title`    VARCHAR(100)  NOT NULL,
  `sku_name`         VARCHAR(64)   NOT NULL,
  `unit_price`       DECIMAL(10,2) NOT NULL,
  `quantity`         INT           NOT NULL,
  `total_amount`     DECIMAL(10,2) NOT NULL,
  `contact_phone`    VARCHAR(11)   NOT NULL,
  `consent_accepted` TINYINT(1)    NOT NULL DEFAULT 1,
  `consent_time`     DATETIME      NOT NULL,
  `pay_channel`      VARCHAR(16)   NOT NULL DEFAULT 'WECHAT_NATIVE',
  `pay_code_url`     TEXT,
  `transaction_id`   VARCHAR(64)   DEFAULT NULL,
  `status`           VARCHAR(20)   NOT NULL DEFAULT 'PENDING_PAY',
  `expire_time`      DATETIME      NOT NULL,
  `pay_time`         DATETIME      DEFAULT NULL,
  `deliver_time`     DATETIME      DEFAULT NULL,
  `refund_reason`    VARCHAR(255)  DEFAULT '',
  `client_ip`        VARCHAR(64)   DEFAULT '',
  `create_time`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `deleted`          TINYINT(1)    NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_biz_order_no` (`order_no`)
);

CREATE TABLE IF NOT EXISTS `biz_order_delivery` (
  `id`             BIGINT       NOT NULL AUTO_INCREMENT,
  `order_id`       BIGINT       NOT NULL,
  `order_no`       CHAR(18)     NOT NULL,
  `card_id`        BIGINT       NOT NULL,
  `content_mask`   VARCHAR(128) NOT NULL,
  `delivery_type`  VARCHAR(16)  NOT NULL DEFAULT 'AUTO',
  `view_count`     INT          NOT NULL DEFAULT 0,
  `last_view_time` DATETIME     DEFAULT NULL,
  `create_time`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_biz_delivery_card_id` (`card_id`)
);

CREATE TABLE IF NOT EXISTS `log_payment_callback` (
  `id`             BIGINT       NOT NULL AUTO_INCREMENT,
  `channel`        VARCHAR(16)  NOT NULL DEFAULT 'WECHAT_NATIVE',
  `transaction_id` VARCHAR(64)  NOT NULL,
  `order_no`       CHAR(18)     NOT NULL,
  `amount_fen`     INT          NOT NULL,
  `verify_status`  VARCHAR(16)  NOT NULL,
  `process_status` VARCHAR(16)  NOT NULL,
  `error_msg`      VARCHAR(500) DEFAULT '',
  `raw_digest`     CHAR(64)     DEFAULT '',
  `create_time`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_log_pay_tx_order` (`channel`, `transaction_id`, `order_no`)
);

CREATE TABLE IF NOT EXISTS `biz_task` (
  `id`              BIGINT        NOT NULL AUTO_INCREMENT,
  `title`           VARCHAR(100)  NOT NULL,
  `description`     TEXT          NOT NULL,
  `reward_amount`   DECIMAL(10,2) NOT NULL,
  `quota`           INT           NOT NULL DEFAULT 0,
  `approved_count`  INT           NOT NULL DEFAULT 0,
  `start_time`      DATETIME      DEFAULT NULL,
  `end_time`        DATETIME      DEFAULT NULL,
  `status`          VARCHAR(16)   NOT NULL DEFAULT 'DRAFT',
  `sort_order`      INT           NOT NULL DEFAULT 0,
  `create_time`     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `create_by`       VARCHAR(64)   DEFAULT '',
  `deleted`         TINYINT(1)    NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `biz_task_submission` (
  `id`             BIGINT       NOT NULL AUTO_INCREMENT,
  `task_id`        BIGINT       NOT NULL,
  `member_id`      BIGINT       NOT NULL,
  `screenshot_url` VARCHAR(255) NOT NULL,
  `payout_note`    VARCHAR(255) DEFAULT '',
  `audit_status`   VARCHAR(16)  NOT NULL DEFAULT 'PENDING',
  `reject_reason`  VARCHAR(255) DEFAULT '',
  `audit_by`       VARCHAR(64)  DEFAULT '',
  `audit_time`     DATETIME     DEFAULT NULL,
  `payout_status`  VARCHAR(16)  NOT NULL DEFAULT 'UNPAID',
  `payout_by`      VARCHAR(64)  DEFAULT '',
  `payout_time`    DATETIME     DEFAULT NULL,
  `payout_remark`  VARCHAR(255) DEFAULT '',
  `create_time`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `deleted`        TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_task_member` (`task_id`, `member_id`)
);

CREATE TABLE IF NOT EXISTS `biz_site_config` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT,
  `config_key`   VARCHAR(64)  NOT NULL,
  `config_value` TEXT         NOT NULL,
  `is_public`    TINYINT(1)   NOT NULL DEFAULT 1,
  `remark`       VARCHAR(200) DEFAULT '',
  `update_by`    VARCHAR(64)  DEFAULT '',
  `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_site_config_key` (`config_key`)
);

CREATE TABLE IF NOT EXISTS `biz_deal_ticker` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT,
  `masked_buyer` VARCHAR(32)  NOT NULL,
  `action_text`  VARCHAR(16)  NOT NULL DEFAULT '拍下了',
  `product_name` VARCHAR(64)  NOT NULL,
  `detail_tag`   VARCHAR(32)  DEFAULT '',
  `source_type`  VARCHAR(16)  NOT NULL DEFAULT 'AUTO',
  `sort_order`   INT          NOT NULL DEFAULT 0,
  `status`       TINYINT(1)   NOT NULL DEFAULT 1,
  `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
);
