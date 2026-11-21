-- 审计日志（可重复执行）
-- 用法：mysql --default-character-set=utf8mb4 -h127.0.0.1 -P3310 -uroot eldercare < server/db/audit-migration.sql
CREATE TABLE IF NOT EXISTS audit_log (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  user_id      VARCHAR(36)           DEFAULT NULL,
  username     VARCHAR(64)           DEFAULT NULL,
  display_name VARCHAR(64)           DEFAULT NULL,
  role_key     VARCHAR(40)           DEFAULT NULL,
  action       VARCHAR(32)  NOT NULL COMMENT 'LOGIN/LOGIN_FAIL/LOGOUT/EXPORT/VIEW_DETAIL/ESCALATE/ADMIN',
  module       VARCHAR(24)  NOT NULL DEFAULT '' COMMENT '所属模块',
  target_type  VARCHAR(24)           DEFAULT NULL COMMENT '对象类型',
  target_id    VARCHAR(64)           DEFAULT NULL COMMENT '对象主键',
  community_id VARCHAR(8)            DEFAULT NULL,
  detail       VARCHAR(255) NOT NULL DEFAULT '' COMMENT '可读说明（不含敏感字段值）',
  ip           VARCHAR(64)           DEFAULT NULL,
  user_agent   VARCHAR(255)          DEFAULT NULL,
  create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_audit_time (create_time),
  KEY idx_audit_user (user_id, create_time),
  KEY idx_audit_action (action, create_time)
) ENGINE = InnoDB COMMENT '关键操作审计日志';
