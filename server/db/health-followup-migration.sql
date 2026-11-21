-- Existing database migration for the health abnormal follow-up workflow.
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
