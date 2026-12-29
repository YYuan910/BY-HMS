# 医生端出诊排班 / 停诊替诊 实现说明

对应菜单：出诊排班（查看本人排班、提交排班计划、查看排班状态）和停诊与替诊（提交停诊申请、指定替诊医生、查看审批进度）。

## 一、功能与接口映射

| 菜单 | 接口 | 实现 |
|---|---|---|
| 查看本人排班 | GET /doctor/self/schedules | DoctorScheduleServiceImpl.list |
| 提交排班计划 | POST /doctor/self/schedules | DoctorScheduleServiceImpl.submit |
| 查看排班状态 | GET /doctor/self/schedules/{id} | DoctorScheduleServiceImpl.detail |
| 提交停诊申请 | POST /doctor/self/stop-applies | DoctorStopApplyServiceImpl.submit |
| 指定替诊医生 | GET /doctor/self/stop-applies/replace-doctors，提交时传 replaceDoctorId | DoctorStopApplyServiceImpl.replaceDoctors |
| 查看审批进度 | GET /doctor/self/stop-applies，GET /doctor/self/stop-applies/{id} | DoctorStopApplyServiceImpl.page / detail |
| 撤销申请 | PUT /doctor/self/stop-applies/{id}/cancel | DoctorStopApplyServiceImpl.cancel |
| 医院审批（已有接口增强） | PUT /hospital/manage/stop-applies/{id}/approve | StopApplyServiceImpl.approve |

医生身份不信任前端传参：网关写入 X-User-Id，医院服务调用医生服务内部接口 /internal/doctor/by-account/{accountId} 换取 doctorId、hospitalId、deptId，见 DoctorIdentityResolver。

网关新增规则 /doctor/self/** 仅允许 userType=2，和居民端公开的 /doctor/* 查询区分开。

## 二、排班状态机

    0 待复核 --医院通过--> 1 已放号 --停诊审批通过--> 2 已停诊
       |                      |
       |--医院驳回--> 4 已驳回 --医生修改重提--> 0
                              |
                              +--日期已过--> 3 已过期

- 驳回不再复用 3（已过期），避免和"过期"混淆，也避免唯一键 doctor_id + work_date + period 挡住重提。
- 重提是更新原行：清空 audit_remark，状态回到 0，source 重置为 1。
- 排班状态 4 需要数据库注释同步，见 config/sql/doctor_schedule_stop.sql。

## 三、停诊申请状态机

    0 待审批 --医院通过--> 1 已通过（执行停诊或替诊）
       |--医院驳回--> 2 已驳回
       |--医生撤销--> 3 已撤销

规则：

1. 只有已放号（status=1）的排班可以申请停诊；
2. 距离开诊不足 24 小时不允许申请（上午按 9 点、下午按 14 点计算）；
3. 同一排班只允许存在一条待审批申请；
4. stopType=2 时必须指定替诊医生：同院、同科、审核通过且状态正常，该时段没有排班；
5. 医生可以撤销待审批的申请。

## 四、提交排班计划的流程

1. 医生登录后进入工作台，前端调 GET /doctor/self/schedules 拉取未来排班；
2. 选择日期、上午/下午、号源数、挂号费、备注，可一次提交多条；
3. 后端逐条校验：
   - 医生档案审核通过且状态正常；
   - 日期不早于今天、不超过今天之后 30 天；
   - 号源 1 到 100，挂号费 0 到 1000000 分；
   - 科室必须等于医生所属科室；
   - 当日号源合计不超过 doctor.max_daily_limit（0 表示不限制）；
   - 同一医生同一天同一时段只能有一条排班；
4. 不存在排班则新增，status=0、source=1；存在且 status=4 则更新为待复核；
5. 返回逐条结果：总数、成功数、失败数、每条的失败原因。

## 五、医院复核

医院管理员在 /hospital/manage/schedules 查看待复核排班：

- 通过：生成 time_slot（上午 9 点起、下午 14 点起，每 30 分钟一段，最多 6 段），status 改为 1；
- 驳回：status 改为 4，填写驳回原因，医生可在本人排班列表看到原因并重提。

## 六、停诊与替诊的审批执行

### 6.1 停诊不替诊

1. 排班 status 改为 2，阻断新预约；
2. 该排班下所有 time_slot.status 改为 0；
3. 调预约服务 /internal/appointment/cancel-by-schedule 批量退号并释放号源；
4. 申请单 affected_count 记录退号数量，状态改为 1。

### 6.2 停诊并替诊

1. 校验替诊医生：同院同科、状态正常、该时段没有自己的排班；
2. 查询原排班活跃预约（待就诊、已取号），按时间段统计迁移需求；
3. 准备替诊排班：
   - 替诊医生该时段已有已放号排班时复用，但要求每个时间段剩余号源足够；
   - 没有排班则新建一条 status=1、source=3 的排班，时段按原排班复制，号源数等于待迁移人数；
4. 调预约服务 /internal/appointment/replace-by-schedule 迁移预约：
   - 先锁新号源再改预约，最后释放原号源；
   - 迁移前整体校验容量，不够直接拒绝，避免迁移一半；
   - 每单写 appointment_log，操作人类型 5（系统/医院）；
5. 原排班 status 改为 2，原时段全部停用；
6. 申请单 replaced_count 记录实际迁移数。

### 6.3 失败与并发

- 排班状态用条件更新（status=1 才改为 2），两个管理员同时审批只有一个成功；
- 审批前先把排班和时段停用，新的预约无法锁定号源；
- 迁移过程中如果出现异常，会释放本次已锁定的替诊号源；已经迁移成功的预约不回滚，需要人工核对，日志里会记录 appointmentId 与 slotId。

## 七、数据库变更

增量脚本：config/sql/doctor_schedule_stop.sql

- schedule.status 注释增加 4 已驳回；
- schedule_stop_apply 增加 replaced_count（替诊迁移数）、cancel_at（撤销时间）、索引 idx_stop_schedule_status；
- sys_config 增加 schedule.apply.max_advance_days、schedule.apply.max_quota、stop.apply.min_hours。

bycd_all.sql 已同步，可直接初始化新库。

## 八、联调步骤

1. 执行 config/sql/doctor_schedule_stop.sql；
2. 医生账号登录（user_type=2，doctor.account_id 已绑定）；
3. 提交排班：POST /doctor/self/schedules；
4. 医院管理员登录，审批通过：PUT /hospital/manage/schedules/{id}/approve；
5. 居民端能看到排班并预约；
6. 医生提交停诊：POST /doctor/self/stop-applies；
7. 医院管理员审批：PUT /hospital/manage/stop-applies/{id}/approve；
8. 医生查看进度：GET /doctor/self/stop-applies。

直连服务调试时需要手动补 X-User-Id、X-User-Type=2，正常链路由网关注入。

## 九、边界与后续

1. 通知：审核结果、停诊通知依赖 message 服务，目前 message8006 仍是空模块，短信模板 STOP_NOTICE 已在库里但没有代码调用；
2. 排班过期：status=3 仍需要定时任务处理，本次未加；
3. 已取号的预约在停诊时也会被退号，取号后的费用处理需要接支付模块；
4. 替诊迁移如果中途失败，只能在日志里定位后人工处理，建议后续加迁移批次表做补偿；
5. 前端管理端/医生端工程不在仓库里，本次交付后端接口、SQL 与文档。
