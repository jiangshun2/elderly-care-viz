-- 升级通知与送达确认（可重复执行）
-- 用法：mysql --default-character-set=utf8mb4 -h127.0.0.1 -P3310 -uroot eldercare < server/db/notice-delivery-migration.sql
CREATE TABLE IF NOT EXISTS notice_delivery (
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
