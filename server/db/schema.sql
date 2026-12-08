-- ============================================================
--  社区养老服务与健康监测可视化系统 —— 数据库结构
--  MySQL 8.0 / utf8mb4
--  执行方式： mysql -uroot -p < schema.sql
-- ============================================================

CREATE DATABASE IF NOT EXISTS eldercare DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE eldercare;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS sys_dict;
DROP TABLE IF EXISTS family_elder_relation;
DROP TABLE IF EXISTS sys_auth_session;
DROP TABLE IF EXISTS sys_email_verification;
DROP TABLE IF EXISTS sys_user;
DROP TABLE IF EXISTS purchase;
DROP TABLE IF EXISTS consultation;
DROP TABLE IF EXISTS health_product;
DROP TABLE IF EXISTS elder_course;
DROP TABLE IF EXISTS institution;
DROP TABLE IF EXISTS sys_field_policy;
DROP TABLE IF EXISTS export_request;
DROP TABLE IF EXISTS sys_account_permission;
DROP TABLE IF EXISTS login_attempt;
DROP TABLE IF EXISTS audit_log;
DROP TABLE IF EXISTS notice_delivery;
DROP TABLE IF EXISTS notice;
DROP TABLE IF EXISTS emergency_event_action;
DROP TABLE IF EXISTS health_followup_action;
DROP TABLE IF EXISTS health_followup_case;
DROP TABLE IF EXISTS service_order_action;
DROP TABLE IF EXISTS emergency_event;
DROP TABLE IF EXISTS service_review;
DROP TABLE IF EXISTS service_order;
DROP TABLE IF EXISTS staff_skill;
DROP TABLE IF EXISTS staff;
DROP TABLE IF EXISTS health_daily_stat;
DROP TABLE IF EXISTS vital_abnormal;
DROP TABLE IF EXISTS vital_sign;
DROP TABLE IF EXISTS elder_chronic;
DROP TABLE IF EXISTS elder;
DROP TABLE IF EXISTS community;

SET FOREIGN_KEY_CHECKS = 1;

-- Authentication tables. User accounts are provisioned separately; never seed a shared default password.
CREATE TABLE sys_user (
  id              VARCHAR(36)  NOT NULL,
  username        VARCHAR(64)  NOT NULL,
  display_name    VARCHAR(64)  NOT NULL,
  password_hash   VARCHAR(256) NOT NULL,
  role_key        VARCHAR(40)  NOT NULL,
  staff_id        VARCHAR(16)  DEFAULT NULL,
  institution_id  VARCHAR(24)  DEFAULT NULL COMMENT '审核通过后绑定的养老机构',
  community_scope VARCHAR(512) NOT NULL DEFAULT '*',
  elder_id        VARCHAR(16)           DEFAULT NULL COMMENT '老人账号对应的档案；子女账号为空',
  enabled         TINYINT      NOT NULL DEFAULT 1,
  create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_sys_user_username (username),
  KEY idx_sys_user_role (role_key),
  UNIQUE KEY uk_sys_user_staff (staff_id)
) ENGINE = InnoDB COMMENT '系统用户与社区授权';

CREATE TABLE sys_auth_session (
  id          VARCHAR(64) NOT NULL,
  user_id     VARCHAR(36) NOT NULL,
  expires_at  DATETIME    NOT NULL,
  revoked_at  DATETIME             DEFAULT NULL,
  create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_auth_session_user (user_id, expires_at),
  CONSTRAINT fk_auth_session_user FOREIGN KEY (user_id) REFERENCES sys_user (id)
) ENGINE = InnoDB COMMENT '登录会话及撤销状态';

-- 邮箱注册验证码：每个邮箱一条记录，含发送频控（60 秒冷却 / 每日 10 次）
CREATE TABLE sys_email_verification (
  email            VARCHAR(128) NOT NULL COMMENT '注册邮箱（小写，兼作账号）',
  code_hash        VARCHAR(128) NOT NULL COMMENT 'sha256(salt + ":" + code) 的 Base64',
  salt             VARCHAR(64)  NOT NULL COMMENT '验证码哈希盐',
  expires_at       DATETIME     NOT NULL COMMENT '验证码过期时间（5 分钟）',
  last_sent_at     DATETIME     NOT NULL COMMENT '最近一次发送时间',
  send_date        DATE         NOT NULL COMMENT '发送次数统计日期',
  send_count_today INT          NOT NULL DEFAULT 1 COMMENT '当日已发送次数',
  fail_count       INT          NOT NULL DEFAULT 0 COMMENT '连续校验失败次数',
  used_at          DATETIME     DEFAULT NULL COMMENT '使用时间，非空表示已消费',
  create_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (email),
  KEY idx_email_verification_expire (expires_at)
) ENGINE = InnoDB COMMENT '邮箱注册验证码与发送频控';

-- ------------------------------------------------------------
-- 1. 社区档案
-- ------------------------------------------------------------
CREATE TABLE community (
  id              VARCHAR(8)   NOT NULL COMMENT '社区编号',
  name            VARCHAR(32)  NOT NULL COMMENT '社区名称',
  elders          INT          NOT NULL DEFAULT 0 COMMENT '在册老人数',
  service_radius  INT          NOT NULL DEFAULT 600 COMMENT '平均服务半径（米）',
  create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_community_name (name)
) ENGINE = InnoDB COMMENT '社区基础档案';

-- ------------------------------------------------------------
-- 2. 老人档案（含最近一次监测结果）
-- ------------------------------------------------------------
CREATE TABLE elder (
  id            VARCHAR(16)  NOT NULL COMMENT '老人编号',
  name          VARCHAR(32)  NOT NULL COMMENT '姓名',
  gender        VARCHAR(2)   NOT NULL COMMENT '性别',
  age           INT          NOT NULL COMMENT '年龄',
  community_id  VARCHAR(8)   NOT NULL COMMENT '所属社区',
  address       VARCHAR(64)           DEFAULT NULL COMMENT '住址',
  living        VARCHAR(16)           DEFAULT NULL COMMENT '居住方式',
  score         DECIMAL(4,1) NOT NULL DEFAULT 0 COMMENT '综合健康评分',
  risk_score    INT          NOT NULL DEFAULT 0 COMMENT '风险评分 0-100',
  risk_level    VARCHAR(8)   NOT NULL COMMENT '风险等级',
  sbp           INT                   DEFAULT NULL COMMENT '最近收缩压',
  dbp           INT                   DEFAULT NULL COMMENT '最近舒张压',
  glu           DECIMAL(4,1)          DEFAULT NULL COMMENT '最近空腹血糖',
  hr            INT                   DEFAULT NULL COMMENT '最近心率',
  spo2          INT                   DEFAULT NULL COMMENT '最近血氧',
  bmi           DECIMAL(4,1)          DEFAULT NULL COMMENT '最近体重指数',
  sbp_abn       TINYINT      NOT NULL DEFAULT 0 COMMENT '收缩压异常',
  dbp_abn       TINYINT      NOT NULL DEFAULT 0 COMMENT '舒张压异常',
  glu_abn       TINYINT      NOT NULL DEFAULT 0 COMMENT '血糖异常',
  hr_abn        TINYINT      NOT NULL DEFAULT 0 COMMENT '心率异常',
  spo2_abn      TINYINT      NOT NULL DEFAULT 0 COMMENT '血氧异常',
  bmi_abn       TINYINT      NOT NULL DEFAULT 0 COMMENT '体重指数异常',
  abnormal_flag TINYINT      NOT NULL DEFAULT 0 COMMENT '存在任一指标异常',
  archived      TINYINT      NOT NULL DEFAULT 1 COMMENT '是否建立健康档案',
  monitored     TINYINT      NOT NULL DEFAULT 1 COMMENT '是否纳入持续监测',
  device_bound  VARCHAR(8)   NOT NULL DEFAULT '已绑定' COMMENT '设备绑定状态',
  last_check    DATE                  DEFAULT NULL COMMENT '最近监测日期',
  create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_elder_community (community_id),
  KEY idx_elder_risk (risk_level),
  KEY idx_elder_age (age),
  KEY idx_elder_abnormal (abnormal_flag)
) ENGINE = InnoDB COMMENT '老人健康档案';

-- 家属绑定单独成表：授权范围和有效期要能撤销，不能只写在账号的社区范围上。
CREATE TABLE family_elder_relation (
  id              VARCHAR(36)  NOT NULL,
  family_user_id  VARCHAR(36)  NOT NULL COMMENT '子女账号',
  elder_id        VARCHAR(16)  NOT NULL COMMENT '老人档案',
  relation_type   VARCHAR(20)  NOT NULL COMMENT '女儿/儿子/配偶等',
  scopes          VARCHAR(200) NOT NULL COMMENT '逗号分隔：健康摘要、告警通知、服务协同、住址、电话、原始体征',
  status          VARCHAR(20)  NOT NULL COMMENT '待审核/已生效/已驳回/已取消',
  reviewer_id     VARCHAR(36)           DEFAULT NULL,
  reviewed_at     DATETIME              DEFAULT NULL,
  expires_at      DATE                  DEFAULT NULL,
  revoke_reason   VARCHAR(200)          DEFAULT NULL,
  created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_family_user (family_user_id, status),
  KEY idx_family_elder (elder_id, status),
  CONSTRAINT fk_family_user FOREIGN KEY (family_user_id) REFERENCES sys_user (id),
  CONSTRAINT fk_family_elder FOREIGN KEY (elder_id) REFERENCES elder (id)
) ENGINE = InnoDB COMMENT '子女与老人的绑定及字段授权';

-- ------------------------------------------------------------
-- 3. 老人慢病标签（1:N）
-- ------------------------------------------------------------
CREATE TABLE elder_chronic (
  id           BIGINT      NOT NULL AUTO_INCREMENT,
  elder_id     VARCHAR(16) NOT NULL,
  chronic_name VARCHAR(32) NOT NULL COMMENT '慢病名称',
  PRIMARY KEY (id),
  KEY idx_chronic_elder (elder_id),
  KEY idx_chronic_name (chronic_name)
) ENGINE = InnoDB COMMENT '老人慢病标签';

-- ------------------------------------------------------------
-- 4. 体征监测明细（最近 7 天，持续监测老人每日一条）
-- ------------------------------------------------------------
CREATE TABLE vital_sign (
  id            BIGINT       NOT NULL AUTO_INCREMENT,
  elder_id      VARCHAR(16)  NOT NULL,
  community_id  VARCHAR(8)   NOT NULL,
  check_time    DATETIME     NOT NULL,
  sbp           INT          NOT NULL,
  dbp           INT          NOT NULL,
  glu           DECIMAL(4,1) NOT NULL,
  hr            INT          NOT NULL,
  spo2          INT          NOT NULL,
  bmi           DECIMAL(4,1) NOT NULL,
  abnormal_flag TINYINT      NOT NULL DEFAULT 0,
  device        VARCHAR(16)  NOT NULL COMMENT '采集设备',
  PRIMARY KEY (id),
  KEY idx_vital_elder_time (elder_id, check_time),
  KEY idx_vital_time (check_time),
  KEY idx_vital_community_time (community_id, check_time)
) ENGINE = InnoDB COMMENT '体征监测明细';

-- ------------------------------------------------------------
-- 5. 指标异常明细（由体征明细 ETL 展开，供异常列表直接查询）
-- ------------------------------------------------------------
CREATE TABLE vital_abnormal (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  elder_id     VARCHAR(16)  NOT NULL,
  community_id VARCHAR(8)   NOT NULL,
  check_time   DATETIME     NOT NULL,
  indicator    VARCHAR(16)  NOT NULL COMMENT '异常指标名称',
  indicator_key VARCHAR(8)  NOT NULL COMMENT '异常指标编码',
  value        DECIMAL(6,1) NOT NULL COMMENT '实测值',
  level_name   VARCHAR(4)   NOT NULL COMMENT '严重程度',
  device       VARCHAR(16)  NOT NULL,
  PRIMARY KEY (id),
  KEY idx_abn_time (check_time),
  KEY idx_abn_elder (elder_id),
  KEY idx_abn_key (indicator_key)
) ENGINE = InnoDB COMMENT '指标异常明细';

-- ------------------------------------------------------------
-- 6. 健康日统计（预聚合，支撑指标趋势折线）
-- ------------------------------------------------------------
CREATE TABLE health_daily_stat (
  id            BIGINT      NOT NULL AUTO_INCREMENT,
  stat_date     DATE        NOT NULL,
  community_id  VARCHAR(8)  NOT NULL,
  indicator_key VARCHAR(8)  NOT NULL,
  sample_cnt    INT         NOT NULL COMMENT '当日监测人次',
  abnormal_cnt  INT         NOT NULL COMMENT '当日异常人次',
  avg_value     DECIMAL(6,2) NOT NULL COMMENT '当日均值',
  PRIMARY KEY (id),
  UNIQUE KEY uk_stat (stat_date, community_id, indicator_key)
) ENGINE = InnoDB COMMENT '健康指标日统计';

-- ------------------------------------------------------------
-- 7. 服务人员
-- ------------------------------------------------------------
CREATE TABLE staff (
  id             VARCHAR(16)  NOT NULL,
  name           VARCHAR(32)  NOT NULL,
  role_name      VARCHAR(16)  NOT NULL COMMENT '岗位',
  community_id   VARCHAR(8)   NOT NULL,
  age            INT          NOT NULL,
  phone          VARCHAR(20)  NOT NULL,
  total_orders   INT          NOT NULL DEFAULT 0 COMMENT '累计服务工单',
  avg_response   DECIMAL(4,1) NOT NULL DEFAULT 0 COMMENT '平均响应时长（分钟）',
  satisfaction   DECIMAL(3,1) NOT NULL DEFAULT 0 COMMENT '满意度评分',
  status         VARCHAR(4)   NOT NULL COMMENT '在岗/休息',
  on_duty        TINYINT      NOT NULL DEFAULT 1,
  PRIMARY KEY (id),
  KEY idx_staff_community (community_id),
  KEY idx_staff_role (role_name)
) ENGINE = InnoDB COMMENT '服务人员档案';

-- ------------------------------------------------------------
-- 8. 人员技能评分（雷达图）
-- ------------------------------------------------------------
CREATE TABLE staff_skill (
  id         BIGINT      NOT NULL AUTO_INCREMENT,
  staff_id   VARCHAR(16) NOT NULL,
  role_name  VARCHAR(16) NOT NULL,
  indicator  VARCHAR(16) NOT NULL COMMENT '技能维度',
  score      DECIMAL(4,1) NOT NULL,
  PRIMARY KEY (id),
  KEY idx_skill_role (role_name),
  KEY idx_skill_staff (staff_id)
) ENGINE = InnoDB COMMENT '人员技能评分';

-- ------------------------------------------------------------
-- 9. 服务工单
-- ------------------------------------------------------------
CREATE TABLE service_order (
  id           VARCHAR(16)  NOT NULL,
  elder_id     VARCHAR(16)  NOT NULL,
  community_id VARCHAR(8)   NOT NULL,
  service_type VARCHAR(16)  NOT NULL,
  staff_id     VARCHAR(16)           DEFAULT NULL,
  status       VARCHAR(24)  NOT NULL COMMENT '待审核/待派单/待接单/已接单/服务中/待确认/待回访/已完成/已取消',
  create_time  DATETIME     NOT NULL,
  finish_time  DATETIME              DEFAULT NULL,
  service_start_time DATETIME        DEFAULT NULL,
  service_note VARCHAR(500) NOT NULL DEFAULT '',
  priority     VARCHAR(16)  NOT NULL DEFAULT '常规',
  scheduled_time DATETIME            DEFAULT NULL,
  creator_id   VARCHAR(36)           DEFAULT NULL,
  request_key  VARCHAR(64)           DEFAULT NULL,
  duration     INT                   DEFAULT NULL COMMENT '服务时长（分钟）',
  wait_minutes DECIMAL(4,1)          DEFAULT NULL COMMENT '派单等待时长（分钟）',
  PRIMARY KEY (id),
  KEY idx_order_time (create_time),
  KEY idx_order_community_time (community_id, create_time),
  KEY idx_order_staff (staff_id),
  KEY idx_order_type (service_type),
  UNIQUE KEY uk_order_request_key (request_key)
) ENGINE = InnoDB COMMENT '服务工单';

CREATE TABLE service_order_action (
  id BIGINT NOT NULL AUTO_INCREMENT,
  order_id VARCHAR(16) NOT NULL,
  action_key VARCHAR(24) NOT NULL,
  from_status VARCHAR(24) NOT NULL,
  to_status VARCHAR(24) NOT NULL,
  actor_id VARCHAR(36) NOT NULL,
  actor_name VARCHAR(64) NOT NULL,
  staff_id VARCHAR(16) DEFAULT NULL,
  contact_target VARCHAR(24) DEFAULT NULL,
  contact_channel VARCHAR(24) DEFAULT NULL,
  contact_outcome VARCHAR(32) DEFAULT NULL,
  note VARCHAR(500) NOT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id), KEY idx_service_order_action (order_id,id),
  CONSTRAINT fk_service_order_action_order FOREIGN KEY (order_id) REFERENCES service_order(id)
) ENGINE = InnoDB COMMENT '服务工单追加式操作记录';

-- ------------------------------------------------------------
-- 10. 服务评价
-- ------------------------------------------------------------
CREATE TABLE service_review (
  id           BIGINT      NOT NULL AUTO_INCREMENT,
  order_id     VARCHAR(16) NOT NULL,
  elder_id     VARCHAR(16) NOT NULL,
  community_id VARCHAR(8)  NOT NULL,
  rating       TINYINT     NOT NULL COMMENT '总体评分 1-5',
  dim_timely   DECIMAL(3,1) NOT NULL COMMENT '服务及时性',
  dim_profession DECIMAL(3,1) NOT NULL COMMENT '服务专业度',
  dim_attitude DECIMAL(3,1) NOT NULL COMMENT '服务态度',
  dim_match    DECIMAL(3,1) NOT NULL COMMENT '服务内容匹配',
  dim_privacy  DECIMAL(3,1) NOT NULL COMMENT '隐私保护',
  dim_family   DECIMAL(3,1) NOT NULL COMMENT '家属沟通',
  content      VARCHAR(128)         DEFAULT NULL,
  create_time  DATETIME    NOT NULL,
  PRIMARY KEY (id),
  KEY idx_review_time (create_time),
  KEY idx_review_community (community_id)
) ENGINE = InnoDB COMMENT '服务评价';

-- ------------------------------------------------------------
-- 11. 紧急事件（五个阶段时间戳支撑处置漏斗）
-- ------------------------------------------------------------
CREATE TABLE emergency_event (
  id            VARCHAR(16) NOT NULL,
  type_name     VARCHAR(24) NOT NULL COMMENT '事件类型',
  level_name    VARCHAR(8)  NOT NULL COMMENT '紧急/重要/一般',
  community_id  VARCHAR(8)  NOT NULL,
  elder_id      VARCHAR(16)          DEFAULT NULL,
  device        VARCHAR(16)          DEFAULT NULL,
  trigger_type  VARCHAR(16)          DEFAULT NULL COMMENT '手动触发/设备自动告警',
  staff_id      VARCHAR(16)          DEFAULT NULL,
  report_time   DATETIME    NOT NULL COMMENT '上报时间',
  accept_time   DATETIME             DEFAULT NULL COMMENT '平台受理',
  dispatch_time DATETIME             DEFAULT NULL COMMENT '派单时间',
  arrive_time   DATETIME             DEFAULT NULL COMMENT '到达现场',
  finish_time   DATETIME             DEFAULT NULL COMMENT '处置完成',
  response_time DECIMAL(8,1)         DEFAULT NULL COMMENT '响应时长（分钟）',
  handle_time   DECIMAL(5,1)         DEFAULT NULL COMMENT '处置时长（分钟）',
  status        VARCHAR(16) NOT NULL COMMENT '待响应/已受理/已派单/处置中/已结案/误报/重复事件/历史状态',
  result        VARCHAR(64)          DEFAULT NULL COMMENT '处置结果',
  PRIMARY KEY (id),
  KEY idx_emg_report (report_time),
  KEY idx_emg_community (community_id, report_time),
  KEY idx_emg_type (type_name)
) ENGINE = InnoDB COMMENT '紧急事件台账';

CREATE TABLE emergency_event_action (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  event_id    VARCHAR(16)  NOT NULL,
  action_key  VARCHAR(24)  NOT NULL,
  from_status VARCHAR(16)  NOT NULL,
  to_status   VARCHAR(16)  NOT NULL,
  actor_id    VARCHAR(36)  NOT NULL,
  actor_name  VARCHAR(64)  NOT NULL,
  staff_id    VARCHAR(16)           DEFAULT NULL,
  note        VARCHAR(500) NOT NULL,
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_emg_action_event (event_id, id),
  CONSTRAINT fk_emg_action_event FOREIGN KEY (event_id) REFERENCES emergency_event (id)
) ENGINE = InnoDB COMMENT '紧急事件追加式操作记录';

CREATE TABLE health_followup_case (
  abnormal_id BIGINT NOT NULL,
  elder_id VARCHAR(16) NOT NULL,
  community_id VARCHAR(8) NOT NULL,
  status VARCHAR(24) NOT NULL DEFAULT '待核实',
  owner_user_id VARCHAR(64) DEFAULT NULL,
  next_followup_date DATE DEFAULT NULL,
  version INT NOT NULL DEFAULT 0,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (abnormal_id), KEY idx_health_followup_scope (community_id, status, next_followup_date),
  CONSTRAINT fk_health_followup_abnormal FOREIGN KEY (abnormal_id) REFERENCES vital_abnormal(id),
  CONSTRAINT fk_health_followup_elder FOREIGN KEY (elder_id) REFERENCES elder(id),
  CONSTRAINT fk_health_followup_community FOREIGN KEY (community_id) REFERENCES community(id)
) ENGINE = InnoDB COMMENT '健康异常随访个案当前状态';

CREATE TABLE health_followup_action (
  id BIGINT NOT NULL AUTO_INCREMENT,
  abnormal_id BIGINT NOT NULL,
  action_key VARCHAR(24) NOT NULL,
  from_status VARCHAR(24) NOT NULL,
  to_status VARCHAR(24) NOT NULL,
  actor_id VARCHAR(64) NOT NULL,
  actor_name VARCHAR(64) NOT NULL,
  contact_target VARCHAR(24) DEFAULT NULL,
  referral_to VARCHAR(128) DEFAULT NULL,
  next_followup_date DATE DEFAULT NULL,
  note VARCHAR(500) NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id), KEY idx_health_followup_action_case (abnormal_id, id),
  CONSTRAINT fk_health_followup_action_case FOREIGN KEY (abnormal_id) REFERENCES health_followup_case(abnormal_id)
) ENGINE = InnoDB COMMENT '健康异常随访追加式操作记录';

-- ------------------------------------------------------------
-- 12. 通知公告
-- ------------------------------------------------------------
CREATE TABLE notice (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  level       VARCHAR(8)   NOT NULL COMMENT 'danger/warning/info',
  title       VARCHAR(128) NOT NULL,
  create_time DATETIME     NOT NULL,
  PRIMARY KEY (id),
  KEY idx_notice_time (create_time)
) ENGINE = InnoDB COMMENT '通知公告';

-- 升级通知的送达与确认记录：发送即落库，对方确认后回填，未确认的会一直挂在待办里
CREATE TABLE notice_delivery (
  id              BIGINT       NOT NULL AUTO_INCREMENT,
  biz_type        VARCHAR(16)  NOT NULL COMMENT 'emergency/order/followup',
  biz_id          VARCHAR(24)  NOT NULL COMMENT '业务主键',
  community_id    VARCHAR(8)   NOT NULL COMMENT '所属社区，用于范围校验',
  channel         VARCHAR(16)  NOT NULL COMMENT '站内/电话/短信',
  target_role     VARCHAR(40)  NOT NULL COMMENT '接收岗位',
  target_user_id  VARCHAR(36)           DEFAULT NULL COMMENT '指定接收人，空表示按岗位',
  target_name     VARCHAR(64)           DEFAULT NULL COMMENT '接收方显示名',
  sent_by         VARCHAR(36)  NOT NULL COMMENT '发起人账号 ID',
  sent_by_name    VARCHAR(64)  NOT NULL,
  sent_at         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  acknowledged_at DATETIME              DEFAULT NULL COMMENT '对方确认时间，空表示未送达确认',
  acknowledged_by VARCHAR(64)           DEFAULT NULL,
  note            VARCHAR(255) NOT NULL DEFAULT '' COMMENT '升级原因/说明',
  PRIMARY KEY (id),
  KEY idx_notice_delivery_biz (biz_type, biz_id, sent_at),
  KEY idx_notice_delivery_pending (acknowledged_at, target_role, sent_at),
  KEY idx_notice_delivery_community (community_id, sent_at)
) ENGINE = InnoDB COMMENT '升级通知送达与确认记录';

-- 关键操作审计：登录、敏感明细查看、导出、升级、账号管理都落这里，只追加不修改
CREATE TABLE audit_log (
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

CREATE TABLE login_attempt (
  scope_key      VARCHAR(96)  NOT NULL COMMENT 'account:账号 或 address:来源IP',
  attempt_count  INT          NOT NULL DEFAULT 0 COMMENT '当前窗口内的失败次数',
  window_started DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '计数窗口起点',
  locked_until   DATETIME              DEFAULT NULL COMMENT '锁定截止时间',
  updated_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (scope_key),
  KEY idx_login_attempt_locked (locked_until)
) ENGINE = InnoDB COMMENT '登录失败限速计数';

CREATE TABLE sys_account_permission (
  user_id     VARCHAR(36) NOT NULL,
  module      VARCHAR(24) NOT NULL COMMENT 'overview/health/service/emergency/staff/elder',
  granted_by  VARCHAR(36) NOT NULL,
  granted_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (user_id, module),
  KEY idx_permission_user (user_id)
) ENGINE = InnoDB COMMENT '个人账号可见模块授权';

-- ------------------------------------------------------------
-- 14. 导出审批与字段级权限
-- ------------------------------------------------------------
-- 导出申请：个人账号申请 → 社区管理员审批 → 通过后一次性下载
CREATE TABLE export_request (
  id             VARCHAR(24)  NOT NULL,
  requester_id   VARCHAR(36)  NOT NULL,
  requester_name VARCHAR(64)  NOT NULL,
  role_key       VARCHAR(40)  NOT NULL,
  type           VARCHAR(16)  NOT NULL COMMENT 'elders/orders/events',
  community_id   VARCHAR(8)            DEFAULT NULL COMMENT '申请范围，空表示全部授权社区',
  days           INT          NOT NULL DEFAULT 30,
  fields         VARCHAR(255) NOT NULL DEFAULT '' COMMENT '申请字段（逗号分隔），空表示默认白名单',
  reason         VARCHAR(255) NOT NULL DEFAULT '' COMMENT '申请理由',
  status         VARCHAR(16)  NOT NULL DEFAULT 'pending' COMMENT 'pending 待审批/approved 已通过/rejected 已驳回/expired 已过期',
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

-- 字段级权限：按角色定义每个资源可见的字段
CREATE TABLE sys_field_policy (
  role_key   VARCHAR(40)  NOT NULL,
  resource   VARCHAR(24)  NOT NULL COMMENT 'elder/order/event/staff',
  allowed    VARCHAR(255) NOT NULL COMMENT '可见字段（逗号分隔），* 表示全部',
  updated_by VARCHAR(36)  NOT NULL,
  updated_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (role_key, resource)
) ENGINE = InnoDB COMMENT '角色字段可见策略';

CREATE TABLE institution (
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

CREATE TABLE elder_course (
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

CREATE TABLE health_product (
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

CREATE TABLE consultation (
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

CREATE TABLE purchase (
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
-- 13. 数据字典（枚举、配色、指标元数据统一下发）
-- ------------------------------------------------------------
CREATE TABLE sys_dict (
  id        BIGINT      NOT NULL AUTO_INCREMENT,
  dict_type VARCHAR(24) NOT NULL COMMENT '字典类型',
  code      VARCHAR(24) NOT NULL COMMENT '编码',
  name      VARCHAR(32) NOT NULL COMMENT '显示名',
  color     VARCHAR(16)          DEFAULT NULL COMMENT '展示配色',
  extra     VARCHAR(32)          DEFAULT NULL COMMENT '扩展字段（单位/区间）',
  sort      INT         NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_dict (dict_type, code)
) ENGINE = InnoDB COMMENT '数据字典';

-- ------------------------------------------------------------
-- 字典初始数据
-- ------------------------------------------------------------
INSERT INTO sys_dict (dict_type, code, name, color, extra, sort) VALUES
('indicator', 'sbp',  '收缩压偏高', '#e5544b', 'mmHg',   1),
('indicator', 'dbp',  '舒张压偏高', '#f2a63b', 'mmHg',   2),
('indicator', 'glu',  '血糖异常',   '#7a5bf0', 'mmol/L', 3),
('indicator', 'hr',   '心率异常',   '#3a6ff0', 'bpm',    4),
('indicator', 'spo2', '血氧偏低',   '#2fb6e0', '%',      5),
('indicator', 'bmi',  '体重异常',   '#12b0a4', 'kg',     6),

('service_type', 'st01', '上门护理', '#3a6ff0', NULL, 1),
('service_type', 'st02', '康复理疗', '#12b0a4', NULL, 2),
('service_type', 'st03', '慢病管理', '#7a5bf0', NULL, 3),
('service_type', 'st04', '助餐助浴', '#f2a63b', NULL, 4),
('service_type', 'st05', '健康体检', '#2fb6e0', NULL, 5),
('service_type', 'st06', '精神慰藉', '#e86fa8', NULL, 6),
('service_type', 'st07', '助洁助行', '#e5544b', NULL, 7),
('service_type', 'st08', '紧急救护', '#8b96ab', NULL, 8),

('emergency_type', 'et01', '跌倒受伤',      '#e5544b', NULL, 1),
('emergency_type', 'et02', '突发心梗/脑梗', '#e07b3c', NULL, 2),
('emergency_type', 'et03', '紧急呼叫按钮',  '#f2a63b', NULL, 3),
('emergency_type', 'et04', '独居老人无应答','#7a5bf0', NULL, 4),
('emergency_type', 'et05', '燃气/烟雾告警', '#12b0a4', NULL, 5),
('emergency_type', 'et06', '走失',          '#3a6ff0', NULL, 6),
('emergency_type', 'et07', '情绪异常',      '#e86fa8', NULL, 7),
('emergency_type', 'et08', '用药不良反应',  '#2fb6e0', NULL, 8),

('order_status',    'os1', '已完成', '#28a86b', NULL, 1),
('order_status',    'os2', '服务中', '#3a6ff0', NULL, 2),
('order_status',    'os3', '待派单', '#f2a63b', NULL, 3),
('order_status',    'os4', '已取消', '#8b96ab', NULL, 4),

('emergency_level', 'el1', '紧急', '#e5544b', NULL, 1),
('emergency_level', 'el2', '重要', '#f2a63b', NULL, 2),
('emergency_level', 'el3', '一般', '#3a6ff0', NULL, 3),

('emergency_status','es1', '已处置', '#28a86b', NULL, 1),
('emergency_status','es2', '处置中', '#3a6ff0', NULL, 2),
('emergency_status','es3', '待响应', '#e5544b', NULL, 3),
('emergency_status','es4', '已受理', '#f2a63b', NULL, 4),
('emergency_status','es5', '已派单', '#7a5bf0', NULL, 5),
('emergency_status','es6', '已结案', '#28a86b', NULL, 6),
('emergency_status','es7', '误报', '#98a2b3', NULL, 7),
('emergency_status','es8', '重复事件', '#98a2b3', NULL, 8),

('staff_role', 'sr1', '护理员',     '#3a6ff0', NULL, 1),
('staff_role', 'sr2', '社区社工',   '#12b0a4', NULL, 2),
('staff_role', 'sr3', '康复治疗师', '#7a5bf0', NULL, 3),
('staff_role', 'sr4', '家庭医生',   '#2fb6e0', NULL, 4),
('staff_role', 'sr5', '急救员',     '#e5544b', NULL, 5),
('staff_role', 'sr6', '协调调度员', '#f2a63b', NULL, 6),

('risk_level', 'rl1', '低风险',   '#28a86b', '0-30',   1),
('risk_level', 'rl2', '中风险',   '#f2a63b', '31-60',  2),
('risk_level', 'rl3', '高风险',   '#e07b3c', '61-80',  3),
('risk_level', 'rl4', '极高风险', '#e5544b', '81-100', 4),

('abnormal_level', 'al1', '严重', '#e5544b', NULL, 1),
('abnormal_level', 'al2', '中度', '#f2a63b', NULL, 2),
('abnormal_level', 'al3', '轻度', '#3a6ff0', NULL, 3);
