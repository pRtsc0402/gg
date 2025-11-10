-- MySQL 用户表设计（MD5 + JWT 基础）
CREATE TABLE IF NOT EXISTS `users` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `username` VARCHAR(64) NOT NULL,
  `password_hash` CHAR(32) NOT NULL COMMENT 'MD5(hex) 密码摘要',
  `email` VARCHAR(128) NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_users_username` (`username`),
  KEY `idx_users_email` (`email`),
  KEY `idx_users_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 备注：
-- 1) password_hash 使用 MD5(hex) 的 32 位字符串；如需更安全可改为 bcrypt/argon2。
-- 2) JWT 不存储在表中；登录时后端根据用户名生成签发的 token 返回给前端。
-- 3) 如需记录登录时间，可增加 last_login_at DATETIME 字段，在登录成功时更新。
