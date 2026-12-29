-- =====================================================================
-- 预约列表 / 状态跟踪 / 详情 / 检验报告 相关索引
--
-- 说明：
--   * bycd_all.sql 已同步包含这些索引，本文件用于对已上线的库做增量变更
--   * 两个库分别执行，注意脚本头部的 USE 语句
-- =====================================================================


-- =====================================================================
--  一、bycd_appointment
-- =====================================================================
USE bycd_appointment;

-- 列表主查询：WHERE patient_id = ? AND status IN (...) ORDER BY slot_start_at
-- 原 idx_appt_patient (patient_id, created_at) 只能定位到行，排序要走 filesort；
-- 换成 (patient_id, status, slot_start_at) 后 status 等值/范围 + slot_start_at 排序都能走索引。
ALTER TABLE appointment
    ADD KEY idx_appt_patient_status (patient_id, status, slot_start_at);

-- 自检：
--   EXPLAIN SELECT id FROM appointment
--    WHERE patient_id = 1 AND status IN (1,2) ORDER BY slot_start_at ASC LIMIT 10;
--   期望 key = idx_appt_patient_status，Extra 不含 "Using filesort"

-- 新索引已覆盖 patient_id 前缀，确认没有其它查询强依赖 created_at 排序后再删旧索引：
-- ALTER TABLE appointment DROP KEY idx_appt_patient;

-- 黑名单 / 违约记录查询现有索引已够用，无需新增：
--   blacklist        idx_blacklist_patient (patient_id, status, end_at)
--   violation_record idx_violation_patient (patient_id, status)


-- =====================================================================
--  二、bycd_hospital
-- =====================================================================
USE bycd_hospital;

-- 居民端报告列表：WHERE patient_id = ? AND status = 1 ORDER BY report_date DESC
-- 现有 idx_report_person (visit_person_id, report_date) 不覆盖 patient_id 查询
ALTER TABLE report
    ADD KEY idx_report_patient (patient_id, status, report_date);

-- 自检：
--   EXPLAIN SELECT id FROM report
--    WHERE patient_id = 1 AND status = 1 ORDER BY report_date DESC LIMIT 10;
--   期望 key = idx_report_patient，Extra 不含 "Using filesort"

-- 明细项按报告查询已有 idx_item_report (report_id, sort_no)，无需新增
