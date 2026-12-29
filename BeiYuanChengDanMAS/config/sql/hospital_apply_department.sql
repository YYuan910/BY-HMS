-- =====================================================================
-- 医院入驻 + 科室管理
--
-- 说明：
--   * bycd_all.sql 已同步包含这些表结构和初始化数据，本文件用于对已上线/已建好的库做增量变更
--   * 按脚本头部的 USE 分库执行
--   * 审核流水统一放 bycd_platform.audit_record（biz_type：1 医院入驻、2 科室）
--   * 提交/重提事件放 bycd_hospital.apply_log（biz_type 同上）
-- =====================================================================


-- =====================================================================
-- 一、bycd_hospital：医院入驻申请字段
-- =====================================================================
USE bycd_hospital;

ALTER TABLE hospital
    ADD COLUMN submit_count   INT NOT NULL DEFAULT 0   COMMENT '提交次数（首次+驳回后重提）' AFTER audit_remark,
    ADD COLUMN last_submit_at DATETIME(3) DEFAULT NULL COMMENT '最近一次提交时间' AFTER submit_count,
    ADD COLUMN reject_count   INT NOT NULL DEFAULT 0   COMMENT '累计驳回次数' AFTER last_submit_at,
    ADD COLUMN version        INT NOT NULL DEFAULT 0   COMMENT '乐观锁版本号' AFTER reject_count,
    -- 一张执业许可证只能入驻一家医院，防止一套资质重复申请
    ADD UNIQUE KEY uk_hospital_license (license_no),
    -- 入驻进度按登录账号查询
    ADD KEY idx_hospital_created_by (created_by);

ALTER TABLE hospital
    MODIFY COLUMN audit_status TINYINT NOT NULL DEFAULT 0
        COMMENT '审核状态：0待审核 1审核通过 2审核驳回';


-- =====================================================================
-- 二、bycd_hospital：科室管理字段
-- =====================================================================
USE bycd_hospital;

ALTER TABLE department
    ADD COLUMN submit_count   INT NOT NULL DEFAULT 0   COMMENT '提交审核次数' AFTER audit_remark,
    ADD COLUMN last_submit_at DATETIME(3) DEFAULT NULL COMMENT '最近一次提交时间' AFTER submit_count,
    ADD COLUMN reject_count   INT NOT NULL DEFAULT 0   COMMENT '累计驳回次数' AFTER last_submit_at,
    ADD COLUMN version        INT NOT NULL DEFAULT 0   COMMENT '乐观锁版本号' AFTER reject_count;

-- 3 = 草稿（新增后未提交），2 = 驳回，1 = 通过，0 = 待审核
ALTER TABLE department
    MODIFY COLUMN audit_status TINYINT NOT NULL DEFAULT 0
        COMMENT '审核状态：0待审核 1审核通过 2审核驳回 3草稿';


-- =====================================================================
-- 三、bycd_hospital：入驻/科室提交记录（进度时间线用）
-- =====================================================================
USE bycd_hospital;

CREATE TABLE apply_log (
    id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    biz_type   TINYINT         NOT NULL                COMMENT '业务类型：1医院入驻 2科室',
    biz_id     BIGINT UNSIGNED NOT NULL                COMMENT '业务ID：hospital.id / department.id',
    account_id BIGINT UNSIGNED NOT NULL                COMMENT '提交人账号ID',
    action     TINYINT         NOT NULL                COMMENT '动作：1首次提交 2驳回后重提 3修改后提交',
    snapshot   JSON            DEFAULT NULL            COMMENT '提交内容快照（便于追溯）',
    created_at DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '提交时间',
    PRIMARY KEY (id),
    KEY idx_apply_log_biz (biz_type, biz_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='入驻/科室提交记录表';


-- =====================================================================
-- 四、bycd_auth：角色-菜单 authorization 初始化
--     bycd_all.sql 只插入了 role / permission，role_permission 是空的，
--     不补的话管理端菜单树渲染不出来。
-- =====================================================================
USE bycd_auth;

-- 医院管理员：医院管理整组菜单
INSERT IGNORE INTO role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM role r
         JOIN permission p ON p.perm_code IN
    ('hospital', 'hospital:apply', 'hospital:dept', 'hospital:doctor',
     'hospital:schedule', 'hospital:appointment', 'hospital:report')
WHERE r.role_code = 'HOSPITAL_ADMIN';

-- 平台审核员：平台监管整组菜单
INSERT IGNORE INTO role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM role r
         JOIN permission p ON p.perm_code IN
    ('platform', 'platform:hospital', 'platform:qualify', 'platform:blacklist',
     'platform:monitor', 'platform:review', 'platform:config')
WHERE r.role_code = 'PLATFORM_AUDITOR';

-- 超级管理员：全部菜单
INSERT IGNORE INTO role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM role r
         JOIN permission p ON 1 = 1
WHERE r.role_code = 'SUPER_ADMIN';

-- 医生：医生工作台
INSERT IGNORE INTO role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM role r
         JOIN permission p ON p.perm_code IN
    ('doctor', 'doctor:schedule', 'doctor:leave', 'doctor:patient', 'doctor:review')
WHERE r.role_code = 'DOCTOR';


-- =====================================================================
-- 五、bycd_platform：审核相关参数与字典
-- =====================================================================
USE bycd_platform;

INSERT IGNORE INTO sys_config (config_key, config_value, value_type, config_group, remark) VALUES
('hospital.apply.max_reject', '3',  'int', 'audit', '医院入驻最多驳回次数，超过后冻结申请'),
('hospital.apply.sla_hours',  '48', 'int', 'audit', '入驻审核时效（小时），用于前端展示预计完成时间'),
('department.apply.max',      '100','int', 'audit', '单家医院最多科室数量');

INSERT IGNORE INTO sys_dict_type (dict_type, dict_name) VALUES
('hospital_level',        '医院等级'),
('hospital_category',     '医院类别'),
('hospital_apply_status', '医院入驻审核状态'),
('dept_audit_status',     '科室审核状态');

INSERT IGNORE INTO sys_dict_item (dict_type, item_value, item_label, sort_no) VALUES
('hospital_level',        '1', '三级甲等',   10),
('hospital_level',        '2', '三级乙等',   20),
('hospital_level',        '3', '二级甲等',   30),
('hospital_level',        '4', '二级乙等',   40),
('hospital_level',        '5', '一级',       50),
('hospital_level',        '9', '未定级',     60),
('hospital_category',     '1', '综合医院',   10),
('hospital_category',     '2', '中医医院',   20),
('hospital_category',     '3', '专科医院',   30),
('hospital_category',     '4', '妇幼医院',   40),
('hospital_category',     '5', '社区医院',   50),
('hospital_apply_status', '0', '待审核',     10),
('hospital_apply_status', '1', '审核通过',   20),
('hospital_apply_status', '2', '审核驳回',   30),
('dept_audit_status',     '0', '待审核',     10),
('dept_audit_status',     '1', '审核通过',   20),
('dept_audit_status',     '2', '审核驳回',   30),
('dept_audit_status',     '3', '草稿',       40);

-- 自检：
--   SELECT * FROM bycd_auth.role_permission LIMIT 20;
--   SELECT * FROM bycd_hospital.hospital WHERE audit_status = 0;
--   DESCRIBE bycd_hospital.apply_log;
