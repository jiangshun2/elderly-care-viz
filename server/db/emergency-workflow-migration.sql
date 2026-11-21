-- Additive migration for emergency event state transitions and append-only history.
-- Run once on an existing eldercare database.
CREATE TABLE IF NOT EXISTS emergency_event_action (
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
