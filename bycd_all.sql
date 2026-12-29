-- Final database schema, MySQL 8.0. Structure only.
-- For a new installation. Existing tables are never dropped.
SET NAMES utf8mb4;

-- bycd_appointment

CREATE DATABASE IF NOT EXISTS bycd_appointment CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

USE bycd_appointment;

CREATE TABLE `appointment`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `appointment_no` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '预约单号，业务唯一',
  `hospital_id` bigint UNSIGNED NOT NULL COMMENT '医院ID',
  `dept_id` bigint UNSIGNED NOT NULL COMMENT '科室ID',
  `doctor_id` bigint UNSIGNED NOT NULL COMMENT '医生ID',
  `schedule_id` bigint UNSIGNED NOT NULL COMMENT '排班ID',
  `slot_id` bigint UNSIGNED NOT NULL COMMENT '时段ID',
  `patient_id` bigint UNSIGNED NOT NULL COMMENT '下单居民ID',
  `visit_person_id` bigint UNSIGNED NOT NULL COMMENT '实际就诊人ID',
  `visit_date` date NOT NULL COMMENT '就诊日期',
  `period` tinyint NOT NULL COMMENT '时段：1上午 2下午',
  `slot_start_at` datetime NOT NULL COMMENT '就诊时段开始时间',
  `slot_end_at` datetime NOT NULL COMMENT '就诊时段结束时间',
  `queue_no` int NOT NULL COMMENT '就诊序号，时段内递增',
  `pickup_code` char(8) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '8位取号密码，全局唯一',
  `fee_cent` int NOT NULL DEFAULT 0 COMMENT '挂号费，单位：分',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1待就诊 2已取号 3已就诊 4已退号 5已违约 6已取消',
  `source` tinyint NOT NULL DEFAULT 1 COMMENT '来源：1居民线上 2窗口代办 3管理端代约',
  `checkin_at` datetime(3) NULL DEFAULT NULL COMMENT '取号时间',
  `visit_at` datetime(3) NULL DEFAULT NULL COMMENT '接诊时间',
  `cancel_at` datetime(3) NULL DEFAULT NULL COMMENT '退号或取消时间',
  `cancel_reason` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '退号或取消原因',
  `cancel_operator` bigint UNSIGNED NOT NULL DEFAULT 0 COMMENT '退号操作人ID，0为本人或系统',
  `active_flag` tinyint GENERATED ALWAYS AS ((case when (`status` in (1,2,3)) then 1 else NULL end)) STORED COMMENT '有效预约标记：有效为1，退号违约后为NULL，用于唯一约束' NULL,
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_appointment_no`(`appointment_no` ASC) USING BTREE,
  UNIQUE INDEX `uk_pickup_code`(`pickup_code` ASC) USING BTREE,
  UNIQUE INDEX `uk_appointment_active`(`visit_person_id` ASC, `slot_id` ASC, `active_flag` ASC) USING BTREE,
  INDEX `idx_appt_person`(`visit_person_id` ASC, `visit_date` ASC) USING BTREE,
  INDEX `idx_appt_doctor`(`doctor_id` ASC, `visit_date` ASC, `status` ASC) USING BTREE,
  INDEX `idx_appt_hospital`(`hospital_id` ASC, `visit_date` ASC, `status` ASC) USING BTREE,
  INDEX `idx_appt_patient`(`patient_id` ASC, `created_at` ASC) USING BTREE,
  INDEX `idx_appt_status_end`(`status` ASC, `slot_end_at` ASC) USING BTREE,
  INDEX `idx_appt_patient_status`(`patient_id` ASC, `status` ASC, `slot_start_at` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '预约单表' ROW_FORMAT = Dynamic;

CREATE TABLE `appointment_log`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `appointment_id` bigint UNSIGNED NOT NULL COMMENT '预约单ID',
  `from_status` tinyint NULL DEFAULT NULL COMMENT '变更前状态',
  `to_status` tinyint NOT NULL COMMENT '变更后状态',
  `operator_type` tinyint NOT NULL COMMENT '操作者类型：1居民 2医生 3医院管理员 4平台管理员 5系统',
  `operator_id` bigint UNSIGNED NOT NULL DEFAULT 0 COMMENT '操作者ID',
  `operator_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '操作者名称快照',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '变更说明',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '变更时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_log_appointment`(`appointment_id` ASC, `created_at` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '预约状态流水表' ROW_FORMAT = Dynamic;

CREATE TABLE `blacklist`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `patient_id` bigint UNSIGNED NOT NULL COMMENT '居民ID',
  `violation_count` int NOT NULL DEFAULT 0 COMMENT '加入时累计违约次数',
  `reason` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '加入原因',
  `start_at` datetime NOT NULL COMMENT '生效时间',
  `end_at` datetime NOT NULL COMMENT '失效时间',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1生效 0已解除',
  `operator_id` bigint UNSIGNED NOT NULL DEFAULT 0 COMMENT '操作人ID，0为系统自动',
  `release_at` datetime NULL DEFAULT NULL COMMENT '解除时间',
  `release_reason` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '解除原因',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_blacklist_patient`(`patient_id` ASC, `status` ASC, `end_at` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '黑名单表' ROW_FORMAT = Dynamic;

CREATE TABLE `violation_record`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `appointment_id` bigint UNSIGNED NOT NULL COMMENT '关联预约单ID',
  `patient_id` bigint UNSIGNED NOT NULL COMMENT '下单居民ID',
  `visit_person_id` bigint UNSIGNED NOT NULL COMMENT '就诊人ID',
  `hospital_id` bigint UNSIGNED NOT NULL COMMENT '医院ID',
  `violation_date` date NOT NULL COMMENT '违约判定日期',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1有效 2已撤销',
  `revoke_by` bigint UNSIGNED NOT NULL DEFAULT 0 COMMENT '撤销人ID',
  `revoke_at` datetime(3) NULL DEFAULT NULL COMMENT '撤销时间',
  `revoke_reason` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '撤销原因',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_violation_appt`(`appointment_id` ASC) USING BTREE,
  INDEX `idx_violation_patient`(`patient_id` ASC, `status` ASC) USING BTREE,
  INDEX `idx_violation_date`(`violation_date` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '违约记录表' ROW_FORMAT = Dynamic;



-- bycd_auth

CREATE DATABASE IF NOT EXISTS bycd_auth CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

USE bycd_auth;

CREATE TABLE `account`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '手机号，登录名，全局唯一',
  `password_hash` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '密码哈希（BCrypt）',
  `user_type` tinyint NOT NULL COMMENT '账号类型：1居民 2医生 3医院管理员 4平台管理员',
  `nickname` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '昵称',
  `avatar_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '头像地址',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1正常 0禁用',
  `pwd_update_at` datetime(3) NULL DEFAULT NULL COMMENT '密码最后修改时间',
  `last_login_at` datetime(3) NULL DEFAULT NULL COMMENT '最后登录时间',
  `last_login_ip` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '最后登录IP',
  `login_fail_cnt` tinyint NOT NULL DEFAULT 0 COMMENT '连续登录失败次数',
  `lock_until` datetime(3) NULL DEFAULT NULL COMMENT '锁定截止时间',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_account_phone`(`phone` ASC) USING BTREE,
  INDEX `idx_account_type`(`user_type` ASC, `status` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '登录账号表' ROW_FORMAT = Dynamic;

CREATE TABLE `admin_user`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `account_id` bigint UNSIGNED NOT NULL COMMENT '关联账号ID',
  `admin_type` tinyint NOT NULL COMMENT '类型：1医院管理员 2平台管理员',
  `hospital_id` bigint UNSIGNED NOT NULL DEFAULT 0 COMMENT '所属医院ID，平台管理员为0',
  `real_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '姓名',
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '联系电话',
  `email` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '邮箱',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1正常 0禁用',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_admin_account`(`account_id` ASC) USING BTREE,
  INDEX `idx_admin_hospital`(`hospital_id` ASC, `admin_type` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '管理端用户表' ROW_FORMAT = Dynamic;

CREATE TABLE `admin_user_role`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `admin_user_id` bigint UNSIGNED NOT NULL COMMENT '管理端用户ID',
  `role_id` bigint UNSIGNED NOT NULL COMMENT '角色ID',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_user_role`(`admin_user_id` ASC, `role_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户角色关联表' ROW_FORMAT = Dynamic;

CREATE TABLE `login_log`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `account_id` bigint UNSIGNED NOT NULL COMMENT '账号ID',
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '登录手机号',
  `user_type` tinyint NOT NULL DEFAULT 0 COMMENT '账号类型：1居民 2医生 3医院管理员 4平台管理员',
  `login_ip` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '登录IP',
  `user_agent` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '浏览器或客户端标识',
  `login_type` tinyint NOT NULL DEFAULT 1 COMMENT '登录方式：1密码 2验证码',
  `result` tinyint NOT NULL DEFAULT 1 COMMENT '登录结果：1成功 0失败',
  `fail_reason` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '失败原因',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '登录时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_login_account`(`account_id` ASC, `created_at` ASC) USING BTREE,
  INDEX `idx_login_time`(`created_at` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '登录日志表' ROW_FORMAT = Dynamic;

CREATE TABLE `permission`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `parent_id` bigint UNSIGNED NOT NULL DEFAULT 0 COMMENT '上级权限ID，0为顶级',
  `perm_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '权限编码，如 hospital:audit',
  `perm_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '权限名称',
  `perm_type` tinyint NOT NULL DEFAULT 1 COMMENT '类型：1菜单 2按钮 3接口',
  `path` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '前端路由或接口路径',
  `icon` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '菜单图标',
  `sort_no` int NOT NULL DEFAULT 0 COMMENT '排序号',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1启用 0停用',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_perm_code`(`perm_code` ASC) USING BTREE,
  INDEX `idx_perm_parent`(`parent_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '权限表' ROW_FORMAT = Dynamic;

CREATE TABLE `role`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `role_code` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '角色编码',
  `role_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '角色名称',
  `data_scope` tinyint NOT NULL DEFAULT 1 COMMENT '数据范围：1全部 2本院 3本人',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1启用 0停用',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_role_code`(`role_code` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '角色表' ROW_FORMAT = Dynamic;

CREATE TABLE `role_permission`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `role_id` bigint UNSIGNED NOT NULL COMMENT '角色ID',
  `permission_id` bigint UNSIGNED NOT NULL COMMENT '权限ID',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_role_perm`(`role_id` ASC, `permission_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '角色权限关联表' ROW_FORMAT = Dynamic;



-- bycd_doctor

CREATE DATABASE IF NOT EXISTS bycd_doctor CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

USE bycd_doctor;

CREATE TABLE `doctor`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `account_id` bigint UNSIGNED NULL DEFAULT NULL COMMENT '关联登录账号ID（bycd_auth.account.id）',
  `hospital_id` bigint UNSIGNED NOT NULL COMMENT '所属医院ID',
  `dept_id` bigint UNSIGNED NOT NULL COMMENT '所属科室ID',
  `doctor_code` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '医生工号，院内唯一',
  `doctor_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '医生姓名',
  `title_code` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '职称编码：1主任医师 2副主任医师 3主治医师 4住院医师',
  `gender` tinyint NOT NULL DEFAULT 0 COMMENT '性别：0未知 1男 2女',
  `avatar_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '头像地址',
  `specialty` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '擅长疾病，分号分隔',
  `intro` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '个人简介',
  `license_no` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '执业证编号',
  `license_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '执业证扫描件',
  `cert_images` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '其他资质材料JSON',
  `reg_fee_cent` int NOT NULL DEFAULT 0 COMMENT '默认挂号费，单位：分',
  `max_daily_limit` int NOT NULL DEFAULT 0 COMMENT '每日最大接诊量，0表示不限制',
  `audit_status` tinyint NOT NULL DEFAULT 0 COMMENT '资质审核状态：0待审核 1通过 2驳回',
  `audit_remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '审核意见',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1正常 0停诊或停用',
  `sort_no` int NOT NULL DEFAULT 0 COMMENT '排序号',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_doctor_code`(`hospital_id` ASC, `doctor_code` ASC) USING BTREE,
  UNIQUE INDEX `uk_doctor_account`(`account_id` ASC) USING BTREE,
  INDEX `idx_doctor_dept`(`hospital_id` ASC, `dept_id` ASC, `status` ASC) USING BTREE,
  INDEX `idx_doctor_name`(`doctor_name` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '医生信息表' ROW_FORMAT = Dynamic;



-- bycd_hospital

CREATE DATABASE IF NOT EXISTS bycd_hospital CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

USE bycd_hospital;

CREATE TABLE `apply_log`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `biz_type` tinyint NOT NULL COMMENT '业务类型：1医院入驻 2科室',
  `biz_id` bigint UNSIGNED NOT NULL COMMENT '业务ID：hospital.id / department.id',
  `account_id` bigint UNSIGNED NOT NULL COMMENT '提交人账号ID',
  `action` tinyint NOT NULL COMMENT '动作：1首次提交 2驳回后重提 3修改后提交',
  `snapshot` json NULL COMMENT '提交内容快照（便于追溯）',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '提交时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_apply_log_biz`(`biz_type` ASC, `biz_id` ASC, `created_at` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '入驻/科室提交记录表' ROW_FORMAT = Dynamic;

CREATE TABLE `department`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `hospital_id` bigint UNSIGNED NOT NULL COMMENT '所属医院ID',
  `parent_id` bigint UNSIGNED NOT NULL DEFAULT 0 COMMENT '上级科室ID，0为一级科室',
  `dept_code` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '院内科室编码',
  `dept_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '科室名称',
  `std_dept_id` bigint UNSIGNED NULL DEFAULT NULL COMMENT '对应标准科室ID',
  `intro` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '科室简介',
  `location` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '科室位置，如门诊楼3层',
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '科室电话',
  `sort_no` int NOT NULL DEFAULT 0 COMMENT '排序号',
  `audit_status` tinyint NOT NULL DEFAULT 0 COMMENT '审核状态：0待审核 1审核通过 2审核驳回 3草稿',
  `audit_remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '审核意见',
  `submit_count` int NOT NULL DEFAULT 0 COMMENT '提交审核次数',
  `last_submit_at` datetime(3) NULL DEFAULT NULL COMMENT '最近一次提交时间',
  `reject_count` int NOT NULL DEFAULT 0 COMMENT '累计驳回次数',
  `version` int NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1启用 0停用',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_dept_code`(`hospital_id` ASC, `dept_code` ASC) USING BTREE,
  INDEX `idx_dept_hospital`(`hospital_id` ASC, `status` ASC) USING BTREE,
  INDEX `idx_dept_std`(`std_dept_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '医院科室表' ROW_FORMAT = Dynamic;

CREATE TABLE `hospital`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `hospital_code` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '机构代码，平台内唯一',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '医院全称',
  `short_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '医院简称',
  `level_code` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '医院等级：1三级甲等 2三级乙等 3二级甲等 4二级乙等 5一级 9未定级',
  `category_code` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '医院类别：1综合 2中医 3专科 4妇幼 5社区',
  `area_code` varchar(12) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '行政区划编码',
  `address` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '详细地址',
  `longitude` decimal(10, 7) NULL DEFAULT NULL COMMENT '经度',
  `latitude` decimal(10, 7) NULL DEFAULT NULL COMMENT '纬度',
  `contact_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '联系人姓名',
  `contact_phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '联系电话',
  `license_no` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '执业许可证编号',
  `license_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '执业许可证扫描件地址',
  `intro` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '医院简介',
  `audit_status` tinyint NOT NULL DEFAULT 0 COMMENT '审核状态：0待审核 1审核通过 2审核驳回',
  `audit_remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '审核意见',
  `submit_count` int NOT NULL DEFAULT 0 COMMENT '提交次数（首次+驳回后重提）',
  `last_submit_at` datetime(3) NULL DEFAULT NULL COMMENT '最近一次提交时间',
  `reject_count` int NOT NULL DEFAULT 0 COMMENT '累计驳回次数',
  `version` int NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '启用状态：1启用 0停用',
  `sort_no` int NOT NULL DEFAULT 0 COMMENT '排序号',
  `created_by` bigint UNSIGNED NOT NULL DEFAULT 0 COMMENT '创建人ID',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_hospital_code`(`hospital_code` ASC) USING BTREE,
  UNIQUE INDEX `uk_hospital_license`(`license_no` ASC) USING BTREE,
  INDEX `idx_hospital_audit`(`audit_status` ASC) USING BTREE,
  INDEX `idx_hospital_area`(`area_code` ASC) USING BTREE,
  INDEX `idx_hospital_status`(`status` ASC) USING BTREE,
  INDEX `idx_hospital_created_by`(`created_by` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '医院信息表' ROW_FORMAT = Dynamic;

CREATE TABLE `report`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `report_no` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '报告编号，医院内唯一',
  `hospital_id` bigint UNSIGNED NOT NULL COMMENT '医院ID',
  `dept_id` bigint UNSIGNED NOT NULL COMMENT '出具科室ID',
  `doctor_id` bigint UNSIGNED NULL DEFAULT NULL COMMENT '开单医生ID',
  `patient_id` bigint UNSIGNED NOT NULL COMMENT '居民ID',
  `visit_person_id` bigint UNSIGNED NOT NULL COMMENT '就诊人ID',
  `appointment_id` bigint UNSIGNED NULL DEFAULT NULL COMMENT '关联预约单ID，可为空',
  `report_type` tinyint NOT NULL DEFAULT 1 COMMENT '类型：1检验 2检查',
  `title` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '报告名称',
  `report_date` date NOT NULL COMMENT '报告日期',
  `conclusion` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '报告结论或提示',
  `file_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '报告文件地址（PDF或图片）',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态：0待发布 1已发布 2已作废',
  `publish_at` datetime(3) NULL DEFAULT NULL COMMENT '发布时间',
  `created_by` bigint UNSIGNED NOT NULL DEFAULT 0 COMMENT '录入人ID',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_report_no`(`hospital_id` ASC, `report_no` ASC) USING BTREE,
  INDEX `idx_report_person`(`visit_person_id` ASC, `report_date` ASC) USING BTREE,
  INDEX `idx_report_hospital`(`hospital_id` ASC, `report_date` ASC) USING BTREE,
  INDEX `idx_report_patient`(`patient_id` ASC, `status` ASC, `report_date` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '检验检查报告表' ROW_FORMAT = Dynamic;

CREATE TABLE `report_item`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `report_id` bigint UNSIGNED NOT NULL COMMENT '报告ID',
  `item_code` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '项目编码',
  `item_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '项目名称',
  `result_value` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '检验结果值',
  `unit` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '结果单位',
  `ref_range` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '参考范围',
  `abnormal_flag` tinyint NOT NULL DEFAULT 0 COMMENT '异常标记：0正常 1偏高 2偏低',
  `sort_no` int NOT NULL DEFAULT 0 COMMENT '排序号',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_item_report`(`report_id` ASC, `sort_no` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '报告明细表' ROW_FORMAT = Dynamic;

CREATE TABLE `schedule`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `hospital_id` bigint UNSIGNED NOT NULL COMMENT '医院ID',
  `dept_id` bigint UNSIGNED NOT NULL COMMENT '科室ID',
  `doctor_id` bigint UNSIGNED NOT NULL COMMENT '医生ID',
  `work_date` date NOT NULL COMMENT '出诊日期',
  `period` tinyint NOT NULL COMMENT '时段：1上午 2下午',
  `reg_fee_cent` int NOT NULL DEFAULT 0 COMMENT '挂号费，单位：分',
  `total_quota` int NOT NULL DEFAULT 0 COMMENT '总号源数（各时段之和）',
  `booked_count` int NOT NULL DEFAULT 0 COMMENT '已预约数（各时段之和）',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态：0待复核 1已放号 2已停诊 3已过期 4已驳回',
  `source` tinyint NOT NULL DEFAULT 1 COMMENT '来源：1医生提交 2医院导入 3医院代排',
  `audit_by` bigint UNSIGNED NOT NULL DEFAULT 0 COMMENT '复核人ID',
  `audit_at` datetime(3) NULL DEFAULT NULL COMMENT '复核时间',
  `audit_remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '复核意见',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注（停诊原因等）',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_schedule`(`doctor_id` ASC, `work_date` ASC, `period` ASC) USING BTREE,
  INDEX `idx_schedule_query`(`hospital_id` ASC, `dept_id` ASC, `work_date` ASC, `status` ASC) USING BTREE,
  INDEX `idx_schedule_doctor`(`doctor_id` ASC, `work_date` ASC) USING BTREE,
  INDEX `idx_schedule_date`(`work_date` ASC, `status` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '医生排班表' ROW_FORMAT = Dynamic;

CREATE TABLE `schedule_stop_apply`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `schedule_id` bigint UNSIGNED NOT NULL COMMENT '申请停诊的排班ID',
  `doctor_id` bigint UNSIGNED NOT NULL COMMENT '申请医生ID',
  `hospital_id` bigint UNSIGNED NOT NULL COMMENT '医院ID',
  `stop_reason` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '停诊原因',
  `stop_type` tinyint NOT NULL DEFAULT 1 COMMENT '停诊类型：1停诊不替诊 2停诊并替诊',
  `replace_doctor_id` bigint UNSIGNED NULL DEFAULT NULL COMMENT '替诊医生ID',
  `affected_count` int NOT NULL DEFAULT 0 COMMENT '影响的预约单数量',
  `replaced_count` int NOT NULL DEFAULT 0 COMMENT '替诊实际迁移的预约数',
  `apply_status` tinyint NOT NULL DEFAULT 0 COMMENT '申请状态：0待审批 1审批通过 2审批驳回 3已撤销',
  `audit_by` bigint UNSIGNED NOT NULL DEFAULT 0 COMMENT '审批人ID',
  `audit_at` datetime(3) NULL DEFAULT NULL COMMENT '审批时间',
  `audit_remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '审批意见',
  `cancel_at` datetime(3) NULL DEFAULT NULL COMMENT '医生撤销时间',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '申请时间',
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_stop_schedule`(`schedule_id` ASC) USING BTREE,
  INDEX `idx_stop_doctor`(`doctor_id` ASC, `apply_status` ASC) USING BTREE,
  INDEX `idx_stop_hospital`(`hospital_id` ASC, `apply_status` ASC) USING BTREE,
  INDEX `idx_stop_schedule_status`(`schedule_id` ASC, `apply_status` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '停诊替诊申请表' ROW_FORMAT = Dynamic;

CREATE TABLE `standard_department`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `dept_code` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '标准科室编码，平台统一',
  `dept_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '标准科室名称',
  `parent_id` bigint UNSIGNED NOT NULL DEFAULT 0 COMMENT '上级标准科室ID，0为一级科室',
  `category` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '科室类别：1内科系统 2外科系统 3医技科室',
  `intro` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '科室说明',
  `sort_no` int NOT NULL DEFAULT 0 COMMENT '排序号',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1启用 0停用',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_std_dept_code`(`dept_code` ASC) USING BTREE,
  INDEX `idx_std_dept_parent`(`parent_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '标准科室表（平台字典）' ROW_FORMAT = Dynamic;

CREATE TABLE `time_slot`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `schedule_id` bigint UNSIGNED NOT NULL COMMENT '排班ID',
  `hospital_id` bigint UNSIGNED NOT NULL COMMENT '医院ID（冗余，便于查询）',
  `doctor_id` bigint UNSIGNED NOT NULL COMMENT '医生ID（冗余）',
  `start_time` time NOT NULL COMMENT '时段开始时间',
  `end_time` time NOT NULL COMMENT '时段结束时间',
  `quota` int NOT NULL DEFAULT 0 COMMENT '该时段号源总数',
  `used_count` int NOT NULL DEFAULT 0 COMMENT '该时段已占用数',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1可用 0停用',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_slot`(`schedule_id` ASC, `start_time` ASC) USING BTREE,
  INDEX `idx_slot_doctor`(`doctor_id` ASC, `schedule_id` ASC) USING BTREE,
  CONSTRAINT `ck_slot_quota` CHECK ((`quota` >= 0) and (`used_count` >= 0) and (`used_count` <= `quota`))
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '时段号源表' ROW_FORMAT = Dynamic;



-- bycd_message

CREATE DATABASE IF NOT EXISTS bycd_message CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

USE bycd_message;

CREATE TABLE `message`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `receiver_type` tinyint NOT NULL COMMENT '接收方类型：1居民 2医生 3医院管理员 4平台管理员',
  `receiver_id` bigint UNSIGNED NOT NULL COMMENT '接收方ID',
  `title` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '消息标题',
  `content` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '消息内容',
  `biz_type` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '业务类型：APPOINTMENT/STOP/REVIEW/AUDIT',
  `biz_id` bigint UNSIGNED NULL DEFAULT NULL COMMENT '业务ID',
  `read_flag` tinyint NOT NULL DEFAULT 0 COMMENT '是否已读：1是 0否',
  `read_at` datetime(3) NULL DEFAULT NULL COMMENT '阅读时间',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_message_receiver`(`receiver_type` ASC, `receiver_id` ASC, `read_flag` ASC, `created_at` ASC) USING BTREE,
  INDEX `idx_message_biz`(`biz_type` ASC, `biz_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '站内消息表' ROW_FORMAT = Dynamic;

CREATE TABLE `sms_log`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '接收手机号',
  `template_code` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '模板编码',
  `content` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '实际发送内容',
  `biz_type` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '业务类型：APPOINTMENT/CANCEL/STOP/REVIEW',
  `biz_id` bigint UNSIGNED NULL DEFAULT NULL COMMENT '业务ID',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态：0待发送 1发送成功 2发送失败',
  `retry_count` tinyint NOT NULL DEFAULT 0 COMMENT '重试次数',
  `error_msg` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '失败原因',
  `sent_at` datetime(3) NULL DEFAULT NULL COMMENT '发送成功时间',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_sms_status`(`status` ASC, `created_at` ASC) USING BTREE,
  INDEX `idx_sms_biz`(`biz_type` ASC, `biz_id` ASC) USING BTREE,
  INDEX `idx_sms_phone`(`phone` ASC, `created_at` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '短信发送记录表' ROW_FORMAT = Dynamic;

CREATE TABLE `sms_template`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `template_code` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '模板编码',
  `template_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '模板名称',
  `content` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '模板内容，占位符用${name}',
  `params` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '参数说明，逗号分隔',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1启用 0停用',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_sms_template_code`(`template_code` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '短信模板表' ROW_FORMAT = Dynamic;



-- bycd_platform

CREATE DATABASE IF NOT EXISTS bycd_platform CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

USE bycd_platform;

CREATE TABLE `audit_record`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `biz_type` tinyint NOT NULL COMMENT '业务类型：1医院入驻 2科室 3医生资质 4排班 5停诊申请 6评论',
  `biz_id` bigint UNSIGNED NOT NULL COMMENT '业务ID',
  `audit_status` tinyint NOT NULL COMMENT '审核结果：1通过 2驳回',
  `audit_remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '审核意见',
  `auditor_id` bigint UNSIGNED NOT NULL COMMENT '审核人ID',
  `auditor_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '审核人名称快照',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '审核时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_audit_biz`(`biz_type` ASC, `biz_id` ASC, `created_at` ASC) USING BTREE,
  INDEX `idx_audit_time`(`created_at` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '审核记录表' ROW_FORMAT = Dynamic;

CREATE TABLE `operation_log`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `operator_type` tinyint NOT NULL COMMENT '操作者类型：1居民 2医生 3医院管理员 4平台管理员',
  `operator_id` bigint UNSIGNED NOT NULL COMMENT '操作者ID',
  `operator_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '操作者名称快照',
  `module` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '功能模块，如预约管理',
  `action` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '操作动作，如退号',
  `biz_id` bigint UNSIGNED NULL DEFAULT NULL COMMENT '业务ID',
  `request_uri` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '请求地址',
  `request_ip` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '请求IP',
  `params` json NULL COMMENT '请求参数（脱敏后）',
  `result` tinyint NOT NULL DEFAULT 1 COMMENT '结果：1成功 0失败',
  `error_msg` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '失败原因',
  `cost_ms` int NOT NULL DEFAULT 0 COMMENT '耗时，单位毫秒',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '操作时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_oplog_operator`(`operator_type` ASC, `operator_id` ASC, `created_at` ASC) USING BTREE,
  INDEX `idx_oplog_time`(`created_at` ASC) USING BTREE,
  INDEX `idx_oplog_module`(`module` ASC, `created_at` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '操作日志表' ROW_FORMAT = Dynamic;

CREATE TABLE `stat_daily`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `stat_date` date NOT NULL COMMENT '统计日期',
  `hospital_id` bigint UNSIGNED NOT NULL DEFAULT 0 COMMENT '医院ID，0表示全平台',
  `dept_id` bigint UNSIGNED NOT NULL DEFAULT 0 COMMENT '科室ID，0表示全院',
  `quota_total` int NOT NULL DEFAULT 0 COMMENT '号源总数',
  `appoint_count` int NOT NULL DEFAULT 0 COMMENT '预约量',
  `checkin_count` int NOT NULL DEFAULT 0 COMMENT '取号量',
  `visit_count` int NOT NULL DEFAULT 0 COMMENT '就诊量',
  `cancel_count` int NOT NULL DEFAULT 0 COMMENT '退号量',
  `violate_count` int NOT NULL DEFAULT 0 COMMENT '违约量',
  `review_count` int NOT NULL DEFAULT 0 COMMENT '评论数',
  `avg_score` decimal(3, 2) NOT NULL DEFAULT 0.00 COMMENT '平均评分',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_stat`(`stat_date` ASC, `hospital_id` ASC, `dept_id` ASC) USING BTREE,
  INDEX `idx_stat_date`(`stat_date` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '日统计表' ROW_FORMAT = Dynamic;

CREATE TABLE `sys_config`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `config_key` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '参数键，如appointment.days',
  `config_value` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '参数值',
  `value_type` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT 'string' COMMENT '值类型：int/string/bool/json',
  `config_group` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '参数分组：appointment/cancel/violation/sms',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '参数说明',
  `updated_by` bigint UNSIGNED NOT NULL DEFAULT 0 COMMENT '最后修改人ID',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_config_key`(`config_key` ASC) USING BTREE,
  INDEX `idx_config_group`(`config_group` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '系统参数表' ROW_FORMAT = Dynamic;

CREATE TABLE `sys_dict_item`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `dict_type` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '字典类型编码',
  `item_value` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '字典值',
  `item_label` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '字典显示文本',
  `sort_no` int NOT NULL DEFAULT 0 COMMENT '排序号',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1启用 0停用',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_dict_item`(`dict_type` ASC, `item_value` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '字典项表' ROW_FORMAT = Dynamic;

CREATE TABLE `sys_dict_type`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `dict_type` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '字典类型编码',
  `dict_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '字典类型名称',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1启用 0停用',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_dict_type`(`dict_type` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '字典类型表' ROW_FORMAT = Dynamic;



-- bycd_review

CREATE DATABASE IF NOT EXISTS bycd_review CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

USE bycd_review;

CREATE TABLE `review`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `appointment_id` bigint UNSIGNED NOT NULL COMMENT '关联预约单ID，一单一评',
  `appointment_no` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '预约单号快照',
  `hospital_id` bigint UNSIGNED NOT NULL COMMENT '医院ID',
  `hospital_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '医院名称快照',
  `dept_id` bigint UNSIGNED NOT NULL COMMENT '科室ID',
  `dept_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '科室名称快照',
  `doctor_id` bigint UNSIGNED NOT NULL COMMENT '医生ID',
  `doctor_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '医生姓名快照',
  `patient_id` bigint UNSIGNED NOT NULL COMMENT '居民ID',
  `patient_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '评价人姓名快照',
  `visit_person_id` bigint UNSIGNED NOT NULL COMMENT '就诊人ID',
  `visit_date` date NULL DEFAULT NULL COMMENT '就诊日期快照',
  `time_slot` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '就诊时段快照',
  `score` tinyint NOT NULL COMMENT '综合评分：1-5星',
  `doctor_score` tinyint NULL DEFAULT NULL COMMENT '医生评分：1-5星',
  `service_score` tinyint NULL DEFAULT NULL COMMENT '服务评分：1-5星',
  `content` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '评论内容',
  `images` json NULL COMMENT '评论图片地址数组，最多9张',
  `anonymous` tinyint NOT NULL DEFAULT 0 COMMENT '是否匿名：1是 0否',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态：0待审核 1已发布 2已隐藏 3违规',
  `audit_by` bigint UNSIGNED NOT NULL DEFAULT 0 COMMENT '审核人ID',
  `audit_at` datetime(3) NULL DEFAULT NULL COMMENT '审核时间',
  `audit_remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '审核意见',
  `reply_content` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '医院或医生回复内容',
  `reply_by` bigint UNSIGNED NULL DEFAULT NULL COMMENT '回复人ID',
  `reply_at` datetime(3) NULL DEFAULT NULL COMMENT '回复时间',
  `like_count` int NOT NULL DEFAULT 0 COMMENT '点赞数',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_review_appointment`(`appointment_id` ASC) USING BTREE,
  INDEX `idx_review_doctor`(`doctor_id` ASC, `status` ASC, `created_at` ASC) USING BTREE,
  INDEX `idx_review_hospital`(`hospital_id` ASC, `status` ASC, `created_at` ASC) USING BTREE,
  INDEX `idx_review_patient`(`patient_id` ASC, `created_at` ASC) USING BTREE,
  INDEX `idx_review_status_time`(`status` ASC, `created_at` ASC) USING BTREE,
  CONSTRAINT `ck_review_score` CHECK (`score` between 1 and 5)
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '就诊评论表' ROW_FORMAT = Dynamic;

CREATE TABLE `review_tag`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `tag_name` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '标签名称，如态度好、候诊短',
  `tag_type` tinyint NOT NULL DEFAULT 1 COMMENT '标签类型：1好评标签 2差评标签',
  `sort_no` int NOT NULL DEFAULT 0 COMMENT '排序号',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1启用 0停用',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_review_tag_name`(`tag_name` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '评论标签表' ROW_FORMAT = Dynamic;

CREATE TABLE `review_tag_rel`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `review_id` bigint UNSIGNED NOT NULL COMMENT '评论ID',
  `tag_id` bigint UNSIGNED NOT NULL COMMENT '标签ID',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_review_tag`(`review_id` ASC, `tag_id` ASC) USING BTREE,
  INDEX `idx_tag_rel_tag`(`tag_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '评论标签关联表' ROW_FORMAT = Dynamic;



-- bycd_user

CREATE DATABASE IF NOT EXISTS bycd_user CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

USE bycd_user;

CREATE TABLE `patient`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `account_id` bigint UNSIGNED NOT NULL COMMENT '关联账号ID（bycd_auth.account.id）',
  `real_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '真实姓名',
  `id_card_cipher` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '身份证号密文（AES加密）',
  `id_card_mask` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '身份证脱敏串，如4102**********1234',
  `gender` tinyint NOT NULL DEFAULT 0 COMMENT '性别：0未知 1男 2女',
  `birth_date` date NULL DEFAULT NULL COMMENT '出生日期',
  `verify_status` tinyint NOT NULL DEFAULT 0 COMMENT '实名状态：0未认证 1已认证 2认证失败',
  `verify_time` datetime(3) NULL DEFAULT NULL COMMENT '实名认证时间',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1正常 0禁用',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_patient_account`(`account_id` ASC) USING BTREE,
  INDEX `idx_patient_mask`(`id_card_mask` ASC) USING BTREE,
  INDEX `idx_patient_name`(`real_name` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '居民实名信息表' ROW_FORMAT = Dynamic;

CREATE TABLE `visit_person`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `patient_id` bigint UNSIGNED NOT NULL COMMENT '所属居民ID',
  `person_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '就诊人姓名',
  `id_card_cipher` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '身份证号密文',
  `id_card_mask` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '身份证脱敏串',
  `id_card_hash` char(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '身份证HMAC',
  `gender` tinyint NOT NULL DEFAULT 0 COMMENT '性别：0未知 1男 2女',
  `birth_date` date NULL DEFAULT NULL COMMENT '出生日期',
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '联系电话',
  `relation` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT '本人' COMMENT '与账号关系：本人/父母/子女/配偶/其他',
  `is_default` tinyint NOT NULL DEFAULT 0 COMMENT '是否默认就诊人：1是 0否',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1正常 0停用',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_visit_person_card`(`patient_id` ASC, `id_card_mask` ASC) USING BTREE,
  UNIQUE INDEX `uk_visit_person_hash`(`patient_id` ASC, `id_card_hash` ASC) USING BTREE,
  INDEX `idx_visit_person_patient`(`patient_id` ASC, `status` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT=1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '就诊人表' ROW_FORMAT = Dynamic;

