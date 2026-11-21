-- Existing database migration for order dispatch and fulfillment tracking. Run once.
ALTER TABLE sys_user ADD COLUMN staff_id VARCHAR(16) DEFAULT NULL AFTER role_key;
ALTER TABLE sys_user ADD UNIQUE KEY uk_sys_user_staff (staff_id);
ALTER TABLE service_order MODIFY COLUMN status VARCHAR(24) NOT NULL COMMENT '待审核/待派单/待接单/已接单/服务中/待确认/待回访/已完成/已取消';
ALTER TABLE service_order ADD COLUMN service_start_time DATETIME DEFAULT NULL AFTER finish_time;
ALTER TABLE service_order ADD COLUMN service_note VARCHAR(500) NOT NULL DEFAULT '';
ALTER TABLE service_order ADD COLUMN priority VARCHAR(16) NOT NULL DEFAULT '常规';
ALTER TABLE service_order ADD COLUMN scheduled_time DATETIME DEFAULT NULL;
ALTER TABLE service_order ADD COLUMN creator_id VARCHAR(36) DEFAULT NULL;
ALTER TABLE service_order ADD COLUMN request_key VARCHAR(64) DEFAULT NULL;
ALTER TABLE service_order ADD UNIQUE KEY uk_order_request_key (request_key);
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
