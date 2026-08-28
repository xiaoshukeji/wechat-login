CREATE DATABASE IF NOT EXISTS wechat_login
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE wechat_login;

CREATE TABLE IF NOT EXISTS login_session (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
  session_id VARCHAR(64) NOT NULL COMMENT '网站登录会话 ID',
  scene_id VARCHAR(64) NOT NULL COMMENT '微信公众号二维码场景值',
  client_id VARCHAR(64) DEFAULT 'shurong-web' COMMENT '接入方应用 ID (树融创新旗下系统标识)',
  redirect_uri VARCHAR(512) DEFAULT NULL COMMENT '登录成功后回跳地址',
  state VARCHAR(256) DEFAULT NULL COMMENT '接入方透传状态',
  openid VARCHAR(64) DEFAULT NULL COMMENT '微信用户 openid',
  login_code CHAR(4) DEFAULT NULL COMMENT '四位数字验证码',
  status VARCHAR(20) NOT NULL COMMENT 'WAIT_SCAN/SCANNED/LOGIN_SUCCESS/EXPIRED',
  expire_time DATETIME NOT NULL COMMENT '二维码或验证码过期时间',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_login_session_session_id (session_id),
  KEY idx_login_session_scene_id (scene_id),
  KEY idx_login_session_client_id (client_id),
  KEY idx_login_session_openid (openid),
  KEY idx_login_session_status_expire_time (status, expire_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='微信公众号扫码登录会话';
