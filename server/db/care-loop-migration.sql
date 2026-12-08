-- 已有库升级：老人/子女身份、档案绑定。可重复执行。
-- 新库直接用 schema.sql 即可，不必再跑本文件。
USE eldercare;
SET NAMES utf8mb4;

SET @elder_col := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_user' AND COLUMN_NAME = 'elder_id'
);
SET @elder_sql := IF(@elder_col = 0,
  'ALTER TABLE sys_user ADD COLUMN elder_id VARCHAR(16) NULL COMMENT ''老人账号对应的档案；子女账号为空'' AFTER community_scope',
  'SELECT 1');
PREPARE elder_stmt FROM @elder_sql;
EXECUTE elder_stmt;
DEALLOCATE PREPARE elder_stmt;

CREATE TABLE IF NOT EXISTS family_elder_relation (
  id              VARCHAR(36)  NOT NULL,
  family_user_id  VARCHAR(36)  NOT NULL COMMENT '子女账号',
  elder_id        VARCHAR(16)  NOT NULL COMMENT '老人档案',
  relation_type   VARCHAR(20)  NOT NULL COMMENT '女儿/儿子/配偶等',
  scopes          VARCHAR(200) NOT NULL COMMENT '逗号分隔的授权范围',
  status          VARCHAR(20)  NOT NULL COMMENT '待审核/已生效/已驳回/已取消',
  reviewer_id     VARCHAR(36)           DEFAULT NULL,
  reviewed_at     DATETIME              DEFAULT NULL,
  expires_at      DATE                  DEFAULT NULL,
  revoke_reason   VARCHAR(200)          DEFAULT NULL,
  created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_family_user (family_user_id, status),
  KEY idx_family_elder (elder_id, status)
) ENGINE = InnoDB COMMENT '子女与老人的绑定及字段授权';
