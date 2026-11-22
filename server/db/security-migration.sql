-- 登录失败限速（跨实例生效）
-- 用法：mysql --default-character-set=utf8mb4 -h127.0.0.1 -P3310 -uroot eldercare < server/db/security-migration.sql
CREATE TABLE IF NOT EXISTS login_attempt (
  scope_key      VARCHAR(96)  NOT NULL COMMENT 'account:账号 或 address:来源IP',
  attempt_count  INT          NOT NULL DEFAULT 0 COMMENT '当前窗口内的失败次数',
  window_started DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '计数窗口起点',
  locked_until   DATETIME              DEFAULT NULL COMMENT '锁定截止时间',
  updated_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (scope_key),
  KEY idx_login_attempt_locked (locked_until)
) ENGINE = InnoDB COMMENT '登录失败限速计数';
