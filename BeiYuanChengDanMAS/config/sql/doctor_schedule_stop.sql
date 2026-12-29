-- =====================================================================
-- 医生端排班 / 停诊替诊
--
-- 说明：
--   * bycd_all.sql 已同步包含这些变更，本文件用于对已建好的库做增量变更
--   * 排班状态新增 4 已驳回，用于区分"医院驳回"和"日期已过"
--   * 停诊申请表补充替诊迁移数量和撤销时间
-- =====================================================================

USE bycd_hospital;

ALTER TABLE schedule
    MODIFY COLUMN status TINYINT NOT NULL DEFAULT 0
        COMMENT '状态：0待复核 1已放号 2已停诊 3已过期 4已驳回';

ALTER TABLE schedule_stop_apply
    ADD COLUMN replaced_count INT NOT NULL DEFAULT 0
        COMMENT '替诊实际迁移的预约数' AFTER affected_count,
    ADD COLUMN cancel_at DATETIME(3) DEFAULT NULL
        COMMENT '医生撤销时间' AFTER audit_remark,
    ADD KEY idx_stop_schedule_status (schedule_id, apply_status);


USE bycd_platform;

INSERT IGNORE INTO sys_config (config_key, config_value, value_type, config_group, remark) VALUES
('schedule.apply.max_advance_days', '30', 'int', 'schedule', '医生最多提前多少天提交排班'),
('schedule.apply.max_quota',        '100','int', 'schedule', '单条排班最大号源数'),
('stop.apply.min_hours',            '24', 'int', 'schedule', '距开诊多少小时内不允许申请停诊');

-- 自检：
--   SHOW FULL COLUMNS FROM bycd_hospital.schedule LIKE 'status';
--   DESCRIBE bycd_hospital.schedule_stop_apply;
--   SELECT * FROM bycd_platform.sys_config WHERE config_group = 'schedule';
