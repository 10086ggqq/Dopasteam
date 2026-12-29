-- 用户注册限制相关补充脚本（列已存在时忽略 Duplicate column 报错即可）
USE `java2026`;

-- 限制 1、2：记录每个新账号注册时的 IP 和设备指纹，用于“同 IP / 同设备一个月内只能注册 1 个”
ALTER TABLE `user`
    ADD COLUMN `register_ip` VARCHAR(64) NULL COMMENT '注册时的客户端 IP' AFTER `email`,
    ADD COLUMN `register_device` VARCHAR(64) NULL COMMENT '注册时的设备指纹' AFTER `register_ip`;
CREATE INDEX `idx_user_reg_ip_time` ON `user` (`register_ip`, `create_time`);
CREATE INDEX `idx_user_reg_dev_time` ON `user` (`register_device`, `create_time`);

-- 限制 3 的数据库兜底：无论如何（包括直接 SQL 或后台 CRUD 插入）user 表都不能超过 200 行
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
