-- ============================================================
--  角色体系重构 + 养老服务门户（可重复执行）
--  执行方式：mysql --default-character-set=utf8mb4 -h127.0.0.1 -P3310 -uroot eldercare < server/db/portal-migration.sql
--  角色收敛：
--    platform_admin / institution_manager  → community_admin（社区管理员）
--    community_social_worker / frontline_service / emergency_duty → personal（个人账号）
--    health_followup / service_dispatcher / data_analyst → 删除
--  新增个人账号模块授权表与养老服务业务表
-- ============================================================

USE eldercare;
SET NAMES utf8mb4;

-- ------------------------------------------------------------
-- 1. 个人账号的模块授权（由社区管理员分配）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_account_permission (
  user_id     VARCHAR(36) NOT NULL,
  module      VARCHAR(24) NOT NULL COMMENT 'overview/health/service/emergency/staff/elder',
  granted_by  VARCHAR(36) NOT NULL,
  granted_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (user_id, module),
  KEY idx_permission_user (user_id)
) ENGINE = InnoDB COMMENT '个人账号可见模块授权';

-- ------------------------------------------------------------
-- 1b. 个人账号被发放养老机构账号后在此绑定机构
-- ------------------------------------------------------------
SET @col_exists := (SELECT COUNT(*) FROM information_schema.columns
                    WHERE table_schema = 'eldercare' AND table_name = 'sys_user' AND column_name = 'institution_id');
SET @add_col := IF(@col_exists = 0,
  'ALTER TABLE sys_user ADD COLUMN institution_id VARCHAR(24) DEFAULT NULL AFTER staff_id',
  'SELECT 1');
PREPARE stmt FROM @add_col; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ------------------------------------------------------------
-- 2. 养老机构（含入驻申请状态）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS institution (
  id            VARCHAR(24)  NOT NULL,
  name          VARCHAR(64)  NOT NULL COMMENT '机构名称',
  type          VARCHAR(16)  NOT NULL DEFAULT '民办' COMMENT '民办/民办非/公办民营',
  category      VARCHAR(24)  NOT NULL DEFAULT '综合性养老机构' COMMENT '老年公寓/社区照料中心/综合性养老机构/护理院',
  city          VARCHAR(32)  NOT NULL,
  district      VARCHAR(32)  NOT NULL,
  address       VARCHAR(128) NOT NULL,
  beds          INT          NOT NULL DEFAULT 0 COMMENT '床位数',
  price_month   INT          NOT NULL DEFAULT 0 COMMENT '月费（元）',
  tags          VARCHAR(255) NOT NULL DEFAULT '' COMMENT '特色标签，逗号分隔',
  facilities    VARCHAR(255) NOT NULL DEFAULT '' COMMENT '设施与服务',
  intro         VARCHAR(500) NOT NULL DEFAULT '' COMMENT '机构简介',
  contact_name  VARCHAR(32)  NOT NULL DEFAULT '',
  contact_phone VARCHAR(20)  NOT NULL DEFAULT '',
  status        VARCHAR(16)  NOT NULL DEFAULT 'pending' COMMENT 'pending 待审核/approved 已通过/rejected 已驳回',
  applicant_id  VARCHAR(36)           DEFAULT NULL COMMENT '提交申请的个人账号',
  account_id    VARCHAR(36)           DEFAULT NULL COMMENT '审核通过后发放的机构账号',
  review_note   VARCHAR(255) NOT NULL DEFAULT '' COMMENT '审核意见',
  reviewed_by   VARCHAR(36)           DEFAULT NULL,
  reviewed_at   DATETIME              DEFAULT NULL,
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_institution_status (status, created_at),
  KEY idx_institution_city (city, status),
  KEY idx_institution_applicant (applicant_id)
) ENGINE = InnoDB COMMENT '养老机构档案与入驻申请';

-- ------------------------------------------------------------
-- 3. 老年大学课程
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS elder_course (
  id         VARCHAR(24)  NOT NULL,
  name       VARCHAR(64)  NOT NULL,
  category   VARCHAR(24)  NOT NULL DEFAULT '文化课程' COMMENT '文化/健康/科技/艺术/体育',
  teacher    VARCHAR(32)  NOT NULL DEFAULT '',
  schedule   VARCHAR(64)  NOT NULL DEFAULT '' COMMENT '上课时间',
  place      VARCHAR(64)  NOT NULL DEFAULT '',
  capacity   INT          NOT NULL DEFAULT 30,
  enrolled   INT          NOT NULL DEFAULT 0,
  price      INT          NOT NULL DEFAULT 0 COMMENT '课时费，元',
  intro      VARCHAR(255) NOT NULL DEFAULT '',
  created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_course_category (category)
) ENGINE = InnoDB COMMENT '老年大学课程';

-- ------------------------------------------------------------
-- 4. 养老保健品
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS health_product (
  id         VARCHAR(24)  NOT NULL,
  name       VARCHAR(64)  NOT NULL,
  category   VARCHAR(24)  NOT NULL DEFAULT '营养保健' COMMENT '营养保健/护理用品/康复器械/老年食品',
  brand      VARCHAR(32)  NOT NULL DEFAULT '',
  price      INT          NOT NULL DEFAULT 0 COMMENT '售价，元',
  unit       VARCHAR(16)  NOT NULL DEFAULT '盒',
  stock      INT          NOT NULL DEFAULT 0,
  sales      INT          NOT NULL DEFAULT 0,
  intro      VARCHAR(255) NOT NULL DEFAULT '',
  created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_product_category (category)
) ENGINE = InnoDB COMMENT '养老保健品';

-- ------------------------------------------------------------
-- 5. 养老咨询
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS consultation (
  id            VARCHAR(24)  NOT NULL,
  user_id       VARCHAR(36)          DEFAULT NULL COMMENT '未登录时为空',
  contact_name  VARCHAR(32)  NOT NULL,
  contact_phone VARCHAR(20)  NOT NULL,
  topic         VARCHAR(32)  NOT NULL DEFAULT '养老咨询',
  content       VARCHAR(500) NOT NULL,
  status        VARCHAR(16)  NOT NULL DEFAULT 'pending' COMMENT 'pending 待回复/answered 已回复',
  reply         VARCHAR(500) NOT NULL DEFAULT '',
  replied_by    VARCHAR(36)           DEFAULT NULL,
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  replied_at    DATETIME              DEFAULT NULL,
  PRIMARY KEY (id),
  KEY idx_consultation_status (status, created_at),
  KEY idx_consultation_user (user_id)
) ENGINE = InnoDB COMMENT '养老咨询工单';

-- ------------------------------------------------------------
-- 6. 保健品购买记录
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS purchase (
  id          VARCHAR(24)  NOT NULL,
  user_id     VARCHAR(36) NOT NULL,
  product_id  VARCHAR(24) NOT NULL,
  quantity    INT         NOT NULL DEFAULT 1,
  amount      INT         NOT NULL DEFAULT 0,
  status      VARCHAR(16) NOT NULL DEFAULT 'paid' COMMENT 'paid 已付款/shipped 已发货/done 已完成',
  created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_purchase_user (user_id, created_at)
) ENGINE = InnoDB COMMENT '养老保健品购买记录';

-- ------------------------------------------------------------
-- 7. 角色迁移
-- ------------------------------------------------------------
UPDATE sys_user SET role_key = 'community_admin'
 WHERE role_key IN ('platform_admin', 'institution_manager');

UPDATE sys_user SET role_key = 'personal'
 WHERE role_key IN ('community_social_worker', 'frontline_service', 'emergency_duty');

-- 三个被删除岗位的账号并入个人账号（保留其服务人员绑定）
UPDATE sys_user SET role_key = 'personal'
 WHERE role_key IN ('health_followup', 'service_dispatcher', 'data_analyst');

-- 已合并岗位的账号清理个人账号的旧授权位：community_admin 之外的角色不再持有审计与账号管理
DELETE FROM sys_account_permission WHERE module IN ('audit', 'admin', 'portal', 'my');
