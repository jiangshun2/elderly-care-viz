-- Safe, additive authentication migration. Run once against an existing eldercare database.
-- Passwords must be PBKDF2 hashes in the format documented in docs/功能文档.md.
CREATE TABLE IF NOT EXISTS sys_user (
  id              VARCHAR(36)  NOT NULL,
  username        VARCHAR(64)  NOT NULL,
  display_name    VARCHAR(64)  NOT NULL,
  password_hash   VARCHAR(256) NOT NULL,
  role_key        VARCHAR(40)  NOT NULL,
  community_scope VARCHAR(512) NOT NULL DEFAULT '*',
  enabled         TINYINT      NOT NULL DEFAULT 1,
  create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_sys_user_username (username),
  KEY idx_sys_user_role (role_key)
) ENGINE = InnoDB COMMENT '系统用户与社区授权';

CREATE TABLE IF NOT EXISTS sys_auth_session (
  id          VARCHAR(64) NOT NULL,
  user_id     VARCHAR(36) NOT NULL,
  expires_at  DATETIME    NOT NULL,
  revoked_at  DATETIME             DEFAULT NULL,
  create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_auth_session_user (user_id, expires_at),
  CONSTRAINT fk_auth_session_user FOREIGN KEY (user_id) REFERENCES sys_user (id)
) ENGINE = InnoDB COMMENT '登录会话及撤销状态';

-- Provision accounts through a controlled administrator workflow. Do not insert plaintext passwords.
