-- Telegram Mini App 登录：给 user 表加 telegram_id（生产库执行一次即可）
-- 执行前先 git pull（本文件在仓库 cms_video/telegram_auth.sql）
ALTER TABLE `user` ADD COLUMN `telegram_id` bigint NULL COMMENT 'Telegram 用户 ID' AFTER `status`;
ALTER TABLE `user` ADD UNIQUE INDEX `uk_telegram_id` (`telegram_id`) USING BTREE;
