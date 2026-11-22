-- 导出审批流 + 字段级权限策略（可重复执行）
-- 用法：mysql --default-character-set=utf8mb4 -h127.0.0.1 -P3310 -uroot eldercare < server/db/governance-migration.sql

-- ------------------------------------------------------------
-- 1. 导出申请：个人账号申请 → 社区管理员审批 → 通过后一次性下载
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS export_request (
  id             VARCHAR(24)  NOT NULL,
  requester_id   VARCHAR(36)  NOT NULL,
  requester_name VARCHAR(64)  NOT NULL,
  role_key       VARCHAR(40)  NOT NULL,
  type           VARCHAR(16)  NOT NULL COMMENT 'elders/orders/events',
  community_id   VARCHAR(8)            DEFAULT NULL COMMENT '申请范围，空表示全部授权社区',
  days           INT          NOT NULL DEFAULT 30,
  fields         VARCHAR(255) NOT NULL DEFAULT '' COMMENT '申请字段（逗号分隔），空表示默认白名单',
  reason         VARCHAR(255) NOT NULL DEFAULT '' COMMENT '申请理由',
  status         VARCHAR(16)  NOT NULL DEFAULT 'pending' COMMENT 'pending 待审批/approved 已通过/rejected 已驳回',
  reviewer_id    VARCHAR(36)           DEFAULT NULL,
  reviewer_name  VARCHAR(64)           DEFAULT NULL,
  review_note    VARCHAR(255) NOT NULL DEFAULT '',
  reviewed_at    DATETIME              DEFAULT NULL,
  token          VARCHAR(64)           DEFAULT NULL COMMENT '下载凭据',
  expires_at     DATETIME              DEFAULT NULL COMMENT '凭据有效期',
  content        MEDIUMTEXT                     COMMENT '审批通过后生成的 CSV 内容',
  rows_count     INT          NOT NULL DEFAULT 0,
  downloaded_at  DATETIME              DEFAULT NULL,
  created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_export_request_status (status, created_at),
  KEY idx_export_request_requester (requester_id, created_at),
  KEY idx_export_request_token (token)
) ENGINE = InnoDB COMMENT '导出申请与审批';

-- ------------------------------------------------------------
-- 2. 字段级权限：按角色定义每个资源可见的字段
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_field_policy (
  role_key   VARCHAR(40)  NOT NULL,
  resource   VARCHAR(24)  NOT NULL COMMENT 'elder/order/event/staff',
  allowed    VARCHAR(255) NOT NULL COMMENT '可见字段（逗号分隔），* 表示全部',
  updated_by VARCHAR(36)  NOT NULL,
  updated_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (role_key, resource)
) ENGINE = InnoDB COMMENT '角色字段可见策略';
