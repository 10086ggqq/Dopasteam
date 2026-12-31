-- =============================================================
-- DopaSteam 数据库脚本（MySQL 8.0）
-- 执行顺序：1) schema.sql  建表  2) data.sql  导入游戏数据（由 tools/fetch-steam-assets.mjs 生成）
-- =============================================================
CREATE DATABASE IF NOT EXISTS `java2026` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `java2026`;

-- 用户表：沿用原表，仅补充登录所需的账号、密码字段
-- （若列已存在会报 "Duplicate column"，忽略即可）
ALTER TABLE `user`
    ADD COLUMN `username` VARCHAR(50)  NULL COMMENT '登录账号' AFTER `id`,
    ADD COLUMN `password` VARCHAR(100) NULL COMMENT '密码（BCrypt 加密）' AFTER `username`,
    ADD UNIQUE INDEX `uk_username` (`username`);

-- 原表 id 未设自增，但实体 User 使用 IdType.AUTO，这里补上（已是自增则忽略报错）
ALTER TABLE `user` MODIFY COLUMN `id` BIGINT NOT NULL AUTO_INCREMENT;

-- 钱包余额（接收礼物卡后入账，可用于购买游戏；若列已存在会报 "Duplicate column"，忽略即可）
ALTER TABLE `user`
    ADD COLUMN `balance` DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '钱包余额（元）' AFTER `email`;

-- 游戏表：主键直接使用 Steam 的 appid，方便与真实 Steam 地址对应（/app/730）
CREATE TABLE IF NOT EXISTS `game`
(
    `id`              INT            NOT NULL COMMENT 'Steam appid',
    `name`            VARCHAR(200)   NOT NULL COMMENT '游戏名称（简体中文）',
    `short_desc`      VARCHAR(500)   NULL COMMENT '一句话简介',
    `about`           TEXT           NULL COMMENT '关于这款游戏',
    `developer`       VARCHAR(200)   NULL COMMENT '开发商',
    `publisher`       VARCHAR(200)   NULL COMMENT '发行商',
    `price`           DECIMAL(10, 2) NOT NULL DEFAULT 0 COMMENT '现价（国区，元）',
    `original_price`  DECIMAL(10, 2) NOT NULL DEFAULT 0 COMMENT '原价（元）',
    `discount`        INT            NOT NULL DEFAULT 0 COMMENT '折扣百分比，如 30 表示 -30%',
    `is_free`         TINYINT        NOT NULL DEFAULT 0 COMMENT '是否免费游玩',
    `release_date`    VARCHAR(50)    NULL COMMENT '发行日期文案',
    `release_ts`      INT            NULL COMMENT '发行日期时间戳（秒），用于排序',
    `coming_soon`     TINYINT        NOT NULL DEFAULT 0 COMMENT '是否尚未发行',
    `genres`          VARCHAR(200)   NULL COMMENT '类型，逗号分隔',
    `categories`      VARCHAR(300)   NULL COMMENT '游戏类别，逗号分隔',
    `tags`            VARCHAR(300)   NULL COMMENT '热门用户标签，逗号分隔',
    `platforms`       VARCHAR(50)    NULL COMMENT '支持平台 windows,mac,linux',
    `metacritic`      INT            NULL COMMENT 'Metacritic 评分',
    `review_desc`     VARCHAR(20)    NULL COMMENT '评测概括：好评如潮/特别好评...',
    `review_total`    INT            NOT NULL DEFAULT 0 COMMENT '评测总数',
    `review_positive` INT            NOT NULL DEFAULT 0 COMMENT '好评数',
    `review_negative` INT            NOT NULL DEFAULT 0 COMMENT '差评数',
    `screenshots`     VARCHAR(500)   NULL COMMENT '截图路径，逗号分隔（相对 asset 目录）',
    `featured`        TINYINT        NOT NULL DEFAULT 0 COMMENT '是否首页轮播精选',
    `sort_order`      INT            NOT NULL DEFAULT 0 COMMENT '排序权重',
    `create_time`     DATETIME       NULL,
    `update_time`     DATETIME       NULL,
    PRIMARY KEY (`id`),
    KEY `idx_price` (`price`),
    KEY `idx_review_total` (`review_total`),
    KEY `idx_release_ts` (`release_ts`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='游戏（数据来自 Steam 商店）';

-- 购物车
CREATE TABLE IF NOT EXISTS `cart`
(
    `id`          BIGINT NOT NULL AUTO_INCREMENT,
    `user_id`     BIGINT NOT NULL,
    `game_id`     INT    NOT NULL,
    `create_time` DATETIME NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_game` (`user_id`, `game_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='购物车';

-- 愿望单
CREATE TABLE IF NOT EXISTS `wishlist`
(
    `id`          BIGINT NOT NULL AUTO_INCREMENT,
    `user_id`     BIGINT NOT NULL,
    `game_id`     INT    NOT NULL,
    `sort_order`  INT    NOT NULL DEFAULT 0 COMMENT '用户自定义排名，越小越靠前',
    `create_time` DATETIME NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_game` (`user_id`, `game_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='愿望单';

-- 订单（假装购买：下单 -> 模拟支付 -> 入库）
CREATE TABLE IF NOT EXISTS `order`
(
    `id`          BIGINT      NOT NULL AUTO_INCREMENT,
    `order_no`    VARCHAR(32) NOT NULL COMMENT '订单号',
    `user_id`     BIGINT      NOT NULL,
    `total_amount` DECIMAL(10, 2) NOT NULL DEFAULT 0 COMMENT '总价',
    `status`      TINYINT     NOT NULL DEFAULT 0 COMMENT '0-待支付 1-已支付',
    `pay_method`  VARCHAR(20) NULL COMMENT '支付方式：alipay / wechat / card',
    `pay_time`    DATETIME    NULL,
    `create_time` DATETIME    NULL,
    `update_time` DATETIME    NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_no` (`order_no`),
    KEY `idx_user` (`user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='订单';

-- 订单明细（记录下单时的游戏名与成交价快照）
CREATE TABLE IF NOT EXISTS `order_item`
(
    `id`          BIGINT        NOT NULL AUTO_INCREMENT,
    `order_id`    BIGINT        NOT NULL,
    `user_id`     BIGINT        NOT NULL,
    `game_id`     INT           NOT NULL,
    `game_name`   VARCHAR(200)  NOT NULL,
    `price`       DECIMAL(10, 2) NOT NULL DEFAULT 0 COMMENT '成交价',
    `create_time` DATETIME      NULL,
    PRIMARY KEY (`id`),
    KEY `idx_order` (`order_id`),
    KEY `idx_user_game` (`user_id`, `game_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='订单明细';

-- 数字礼物卡（购买 → 支付后立即交付给接收人 → 接收后金额入接收人钱包；被拒/30天未领取则退回购买人钱包）
CREATE TABLE IF NOT EXISTS `gift_card`
(
    `id`            BIGINT        NOT NULL AUTO_INCREMENT,
    `card_no`       VARCHAR(32)   NOT NULL COMMENT '礼物卡编号',
    `buyer_id`      BIGINT        NOT NULL COMMENT '购买人用户ID',
    `buyer_name`    VARCHAR(50)   NULL COMMENT '购买人昵称快照（署名）',
    `recipient_id`  BIGINT        NULL COMMENT '接收人用户ID',
    `recipient_name` VARCHAR(50)  NULL COMMENT '接收人昵称快照',
    `amount`        DECIMAL(10, 2) NOT NULL COMMENT '礼物卡面额（元）',
    `message`       VARCHAR(300)  NULL COMMENT '祝福语',
    `status`        TINYINT       NOT NULL DEFAULT 0 COMMENT '0-待支付 1-待接收 2-已接收 3-已退回/已拒绝',
    `pay_method`    VARCHAR(20)   NULL COMMENT '支付方式：alipay / wechat / unionpay / card（不支持钱包余额购买）',
    `pay_time`      DATETIME      NULL,
    `accept_time`   DATETIME      NULL,
    `expire_time`   DATETIME      NULL COMMENT '接收截止时间（支付后30天）',
    `create_time`   DATETIME      NULL,
    `update_time`   DATETIME      NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_card_no` (`card_no`),
    KEY `idx_buyer` (`buyer_id`, `status`),
    KEY `idx_recipient` (`recipient_id`, `status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='数字礼物卡（购买并赠送）';

-- 用户注册限制：同 IP / 同设备一个月内只能注册 1 个新账号；user 表总人数最多 200（详细说明见 user-register-limit.sql）
-- 若列已存在会报 "Duplicate column"，忽略即可
ALTER TABLE `user`
    ADD COLUMN `register_ip` VARCHAR(64) NULL COMMENT '注册时的客户端 IP' AFTER `email`,
    ADD COLUMN `register_device` VARCHAR(64) NULL COMMENT '注册时的设备指纹' AFTER `register_ip`;
CREATE INDEX `idx_user_reg_ip_time` ON `user` (`register_ip`, `create_time`);
CREATE INDEX `idx_user_reg_dev_time` ON `user` (`register_device`, `create_time`);

-- 数据库层强制约束：user 表最多 200 个用户（防止绕过接口直接 INSERT）
-- 注意：在 Navicat 等工具里执行时，请用“查询”窗口整段运行（支持 DELIMITER）
DROP TRIGGER IF EXISTS `trg_user_max200_insert`;
DELIMITER $$
CREATE TRIGGER `trg_user_max200_insert`
BEFORE INSERT ON `user`
FOR EACH ROW
BEGIN
    IF (SELECT COUNT(*) FROM `user`) >= 200 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'User limit reached: max 200 users';
    END IF;
END$$
DELIMITER ;
