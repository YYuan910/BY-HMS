/**
 * ============================================================
 *  医生端工作台 · 假数据 + 模拟接口
 * ============================================================
 *  严格按后端医生端已有功能与返回结构造数据，字段名、状态码、
 *  分页结构（records/total/current/size/pages）都与后端一致，
 *  页面不需要做任何字段翻译。
 *
 *  对应的后端能力：
 *    工作台      GET  /appointment/doctor/workbench
 *                GET  /appointment/doctor/list
 *                POST /appointment/doctor/{id}/complete
 *    我的排班    GET  /doctor/self/schedules
 *                POST /doctor/self/schedules
 *                GET  /doctor/self/schedules/{id}
 *    停诊与替诊  POST /doctor/self/stop-applies
 *                GET  /doctor/self/stop-applies
 *                GET  /doctor/self/stop-applies/{id}
 *                PUT  /doctor/self/stop-applies/{id}/cancel
 *                GET  /doctor/self/stop-applies/replace-doctors
 *    个人资料    GET  /doctor/me/profile
 *                PUT  /doctor/me/profile
 *                POST /doctor/me/submit
 *
 *  联调时：删掉本文件，把 src/api/doctorSelf.js 里的 export *
 *  换成文件末尾注释中的 axios 请求即可，页面零改动。
 * ============================================================
 */

/* ============================ 常量：与后端一致 ============================ */

/** 职称：1主任医师 2副主任医师 3主治医师 4住院医师 */
export const TITLE_OPTIONS = [
  { code: '1', name: '主任医师' },
  { code: '2', name: '副主任医师' },
  { code: '3', name: '主治医师' },
  { code: '4', name: '住院医师' }
]

/** 排班状态：0待复核 1已放号 2已停诊 3已过期 4已驳回 */
export const SCHEDULE_STATUS = {
  0: { name: '待复核', type: 'warning' },
  1: { name: '已放号', type: 'success' },
  2: { name: '已停诊', type: 'info' },
  3: { name: '已过期', type: 'info' },
  4: { name: '已驳回', type: 'danger' }
}

/** 停诊申请状态：0待审批 1已通过 2已驳回 3已撤销 */
export const STOP_APPLY_STATUS = {
  0: { name: '待审批', type: 'warning' },
  1: { name: '已通过', type: 'success' },
  2: { name: '已驳回', type: 'danger' },
  3: { name: '已撤销', type: 'info' }
}

/** 就诊状态：1待就诊 2已取号 3已就诊 4已退号 5已违约 6已取消 */
export const APPOINTMENT_STATUS = {
  1: { name: '待就诊', type: 'warning' },
  2: { name: '已取号', type: 'primary' },
  3: { name: '已就诊', type: 'success' },
  4: { name: '已退号', type: 'info' },
  5: { name: '已违约', type: 'danger' },
  6: { name: '已取消', type: 'info' }
}

/** 后端校验口径，页面上直接用它做提示与前端预校验 */
export const CONTRACT = {
  /** 最多提前多少天排班 */
  maxAdvanceDays: 30,
  /** 一次批量提交上限 */
  maxBatch: 31,
  /** 单条号源上限 */
  maxQuota: 100,
  /** 挂号费上限，单位分 */
  maxFeeCent: 1000000,
  /** 停诊最小提前小时数 */
  stopMinHours: 24,
  /** 排班查询区间最大跨度 */
  maxRangeDays: 92
}

/** 停诊类型：1停诊不替诊 2停诊并替诊 */
export const STOP_TYPE_OPTIONS = [
  { value: 1, name: '停诊不替诊', desc: '患者统一退号，号源释放' },
  { value: 2, name: '停诊并替诊', desc: '预约迁移到同院同科的替诊医生' }
]

/* ============================ 基础档案 ============================ */

export const HOSPITAL = { id: 2, hospitalName: '成都市第四人民医院' }

export const DEPARTMENTS = [
  { id: 21, deptName: '神经内科' },
  { id: 22, deptName: '精神心理科' },
  { id: 23, deptName: '皮肤科' },
  { id: 24, deptName: '儿科' }
]

/** 本人档案，结构同后端 DoctorDTO */
const PROFILE_SEED = {
  id: 1006,
  accountId: 9006,
  hospitalId: HOSPITAL.id,
  deptId: 23,
  doctorCode: 'D20250106',
  doctorName: '马敏',
  titleCode: '1',
  titleName: '主任医师',
  gender: 2,
  genderName: '女',
  avatarUrl: '',
  specialty: '痤疮、湿疹、敏感性皮肤修复',
  intro: '皮肤科主任，擅长慢性湿疹与敏感性皮肤的阶梯式治疗，门诊量常年居院内前列。',
  licenseNo: '1106****0075',
  licenseUrl: '',
  certImages: '',
  regFeeCent: 4500,
  maxDailyLimit: 60,
  auditStatus: 1,
  auditStatusName: '审核通过',
  status: 1,
  statusName: '正常',
  sortNo: 1,
  createdAt: '2025-02-18 09:10:00',
  updatedAt: '2025-02-20 16:00:00'
}

/* ============================ 工具 ============================ */

const clone = function (data) {
  return JSON.parse(JSON.stringify(data === undefined ? null : data))
}

const delay = function (data, ms) {
  return new Promise(function (resolve) {
    setTimeout(function () { resolve(clone(data)) }, ms === undefined ? 240 : ms)
  })
}

function pad(n) {
  return n < 10 ? '0' + n : String(n)
}

function fmtDate(date) {
  return date.getFullYear() + '-' + pad(date.getMonth() + 1) + '-' + pad(date.getDate())
}

function fmtDateTime(date) {
  return fmtDate(date) + ' ' + pad(date.getHours()) + ':' + pad(date.getMinutes()) + ':' + pad(date.getSeconds())
}

function today() {
  const d = new Date()
  d.setHours(0, 0, 0, 0)
  return d
}

function addDays(date, days) {
  const d = new Date(date.getTime())
  d.setDate(d.getDate() + days)
  return d
}

function parseDate(text) {
  if (!text) return null
  const parts = String(text).slice(0, 10).split('-')
  if (parts.length !== 3) return null
  return new Date(Number(parts[0]), Number(parts[1]) - 1, Number(parts[2]))
}

const WEEKDAYS = ['周一', '周二', '周三', '周四', '周五', '周六', '周日']

function weekdayName(date) {
  return WEEKDAYS[date.getDay() === 0 ? 6 : date.getDay() - 1]
}

function periodName(period) {
  return period === 1 ? '上午' : period === 2 ? '下午' : ''
}

function titleName(code) {
  const hit = TITLE_OPTIONS.filter(function (item) { return item.code === String(code) })[0]
  return hit ? hit.name : ''
}

function auditStatusName(code) {
  if (code === 0) return '待审核'
  if (code === 1) return '审核通过'
  if (code === 2) return '审核驳回'
  return ''
}

function statusName(code) {
  return code === 1 ? '正常' : '停诊或停用'
}

/** 开诊时间：上午 9 点、下午 14 点，与后端一致 */
function startTimeOf(workDate, period) {
  const d = parseDate(workDate)
  if (!d) return null
  d.setHours(period === 1 ? 9 : 14, 0, 0, 0)
  return d
}

function minutesRange(startTime, endTime) {
  return String(startTime).slice(0, 5) + '-' + String(endTime).slice(0, 5)
}

/**
 * 生成本人某天某时段的号源明细，结构同 TimeSlotVO。
 * 与后端一致：上午 9 点起、下午 14 点起，每 30 分钟一段，最多 6 段。
 */
function buildSlots(quota, period) {
  const slots = []
  const count = 6
  const each = Math.max(1, Math.floor((quota || 0) / count))
  const baseMin = period === 2 ? 14 * 60 : 9 * 60
  for (let i = 0; i < count; i++) {
    const startMin = baseMin + i * 30
    const endMin = startMin + 30
    const startTime = pad(Math.floor(startMin / 60)) + ':' + pad(startMin % 60) + ':00'
    const endTime = pad(Math.floor(endMin / 60)) + ':' + pad(endMin % 60) + ':00'
    slots.push({
      id: i + 1,
      startTime: startTime,
      endTime: endTime,
      timeRange: minutesRange(startTime, endTime),
      quota: each,
      usedCount: 0,
      remainingCount: each,
      status: 1,
      available: true
    })
  }
  return slots
}

/* ============================ 运行时数据 ============================ */

const db = {
  profile: Object.assign({}, PROFILE_SEED),
  schedules: [],
  stopApplies: [],
  appointments: [],
  /** 自增主键 */
  seq: { schedule: 5000, apply: 7000, appointment: 9000 }
}

function nextId(key) {
  db.seq[key] = db.seq[key] + 1
  return db.seq[key]
}

/** 内部排班行，比 VO 多存一个 remark 便于重提时回显 */
const scheduleRows = []

function pushSchedule(offset, period, status, quota, booked, extra) {
  const workDate = fmtDate(addDays(today(), offset))
  const row = Object.assign({
    id: nextId('schedule'),
    hospitalId: HOSPITAL.id,
    deptId: db.profile.deptId,
    doctorId: db.profile.id,
    workDate: workDate,
    period: period,
    regFeeCent: db.profile.regFeeCent,
    totalQuota: quota,
    bookedCount: booked,
    status: status,
    source: 1,
    auditRemark: null,
    auditAt: null,
    remark: null,
    createdAt: fmtDateTime(new Date()),
    slots: status === 1 ? buildSlots(quota, period) : []
  }, extra || {})
  // 号源已用情况：按预约数回填时段
  if (row.status === 1 && row.slots.length && booked > 0) {
    let left = booked
    for (let i = 0; i < row.slots.length && left > 0; i++) {
      const slot = row.slots[i]
      const use = Math.min(slot.quota, Math.ceil(left / (row.slots.length - i)))
      slot.usedCount = use
      slot.remainingCount = slot.quota - use
      slot.available = slot.remainingCount > 0
      left = left - use
    }
  }
  scheduleRows.push(row)
  return row
}

// 已过期：日期已过，任何状态都不能再操作
pushSchedule(-2, 1, 3, 20, 18)
// 今天：已放号，可以申请停诊（但上午已过开诊时间，会被 24 小时规则挡住）
pushSchedule(0, 1, 1, 20, 14)
pushSchedule(0, 2, 1, 15, 11)
// 待复核
pushSchedule(1, 1, 0, 20, 0)
// 已驳回：可以修改后重提
pushSchedule(2, 2, 4, 18, 0, {
  auditRemark: '下午号源偏多，请与同科室其他医生错峰，或把号源降到 15 以内后重新提交',
  auditAt: fmtDateTime(new Date())
})
// 已停诊：对应下面「已通过」的停诊申请，停诊时退了 6 个号
pushSchedule(3, 1, 2, 20, 6)
// 待审批的停诊申请所在排班
pushSchedule(4, 2, 1, 15, 3)
// 已驳回的停诊申请所在排班，排班仍在正常放号
pushSchedule(5, 2, 1, 12, 0)
pushSchedule(7, 1, 0, 20, 0)
pushSchedule(9, 1, 4, 20, 0, {
  auditRemark: '该时段与科室业务学习冲突，请调整日期后重新提交',
  auditAt: fmtDateTime(new Date())
})
pushSchedule(11, 2, 0, 15, 0)

/** 同院同科其他医生，用于替诊选择 */
const COLLEAGUES = [
  { doctorId: 1014, doctorName: '徐倩', titleName: '主治医师', deptId: 23, deptName: '皮肤科' },
  { doctorId: 1017, doctorName: '赵芳', titleName: '主任医师', deptId: 23, deptName: '皮肤科' },
  { doctorId: 1018, doctorName: '李雪梅', titleName: '副主任医师', deptId: 23, deptName: '皮肤科' }
]

/** 今日预约，结构同后端 AppointmentListItemVO */
const APPOINTMENT_SEED = [
  {
    id: 9001, appointmentNo: 'A20261119001', hospitalId: 2, hospitalName: HOSPITAL.hospitalName,
    deptId: 23, deptName: '皮肤科', doctorId: 1006, doctorName: '马敏', doctorTitle: '主任医师',
    visitPersonId: 301, visitPersonName: '王**', visitDate: fmtDate(today()), weekday: weekdayName(today()),
    period: 1, periodDesc: '上午', timeSlot: '09:00-09:30', queueNo: 1,
    slotStartAt: fmtDate(today()) + ' 09:00:00', slotEndAt: fmtDate(today()) + ' 09:30:00',
    pickupCode: '8321', feeCent: 4500, status: 3, statusDesc: '已就诊', statusGroup: 'VISITED',
    canCancel: false, canReview: true, source: 1, createdAt: fmtDate(today()) + ' 08:12:00'
  },
  {
    id: 9002, appointmentNo: 'A20261119002', hospitalId: 2, hospitalName: HOSPITAL.hospitalName,
    deptId: 23, deptName: '皮肤科', doctorId: 1006, doctorName: '马敏', doctorTitle: '主任医师',
    visitPersonId: 302, visitPersonName: '李**', visitDate: fmtDate(today()), weekday: weekdayName(today()),
    period: 1, periodDesc: '上午', timeSlot: '09:30-10:00', queueNo: 2,
    slotStartAt: fmtDate(today()) + ' 09:30:00', slotEndAt: fmtDate(today()) + ' 10:00:00',
    pickupCode: '8322', feeCent: 4500, status: 3, statusDesc: '已就诊', statusGroup: 'VISITED',
    canCancel: false, canReview: true, source: 1, createdAt: fmtDate(today()) + ' 08:20:00'
  },
  {
    id: 9003, appointmentNo: 'A20261119003', hospitalId: 2, hospitalName: HOSPITAL.hospitalName,
    deptId: 23, deptName: '皮肤科', doctorId: 1006, doctorName: '马敏', doctorTitle: '主任医师',
    visitPersonId: 303, visitPersonName: '赵**', visitDate: fmtDate(today()), weekday: weekdayName(today()),
    period: 1, periodDesc: '上午', timeSlot: '10:00-10:30', queueNo: 3,
    slotStartAt: fmtDate(today()) + ' 10:00:00', slotEndAt: fmtDate(today()) + ' 10:30:00',
    pickupCode: '8323', feeCent: 4500, status: 2, statusDesc: '已取号', statusGroup: 'PENDING',
    canCancel: true, canReview: false, source: 1, createdAt: fmtDate(today()) + ' 08:31:00'
  },
  {
    id: 9004, appointmentNo: 'A20261119004', hospitalId: 2, hospitalName: HOSPITAL.hospitalName,
    deptId: 23, deptName: '皮肤科', doctorId: 1006, doctorName: '马敏', doctorTitle: '主任医师',
    visitPersonId: 304, visitPersonName: '陈**', visitDate: fmtDate(today()), weekday: weekdayName(today()),
    period: 1, periodDesc: '上午', timeSlot: '10:30-11:00', queueNo: 4,
    slotStartAt: fmtDate(today()) + ' 10:30:00', slotEndAt: fmtDate(today()) + ' 11:00:00',
    pickupCode: '8324', feeCent: 4500, status: 1, statusDesc: '待就诊', statusGroup: 'PENDING',
    canCancel: true, canReview: false, source: 1, createdAt: fmtDate(today()) + ' 08:45:00'
  },
  {
    id: 9005, appointmentNo: 'A20261119005', hospitalId: 2, hospitalName: HOSPITAL.hospitalName,
    deptId: 23, deptName: '皮肤科', doctorId: 1006, doctorName: '马敏', doctorTitle: '主任医师',
    visitPersonId: 305, visitPersonName: '刘**', visitDate: fmtDate(today()), weekday: weekdayName(today()),
    period: 2, periodDesc: '下午', timeSlot: '14:00-14:30', queueNo: 5,
    slotStartAt: fmtDate(today()) + ' 14:00:00', slotEndAt: fmtDate(today()) + ' 14:30:00',
    pickupCode: '8325', feeCent: 4500, status: 1, statusDesc: '待就诊', statusGroup: 'PENDING',
    canCancel: true, canReview: false, source: 1, createdAt: fmtDate(today()) + ' 09:02:00'
  },
  {
    id: 9006, appointmentNo: 'A20261119006', hospitalId: 2, hospitalName: HOSPITAL.hospitalName,
    deptId: 23, deptName: '皮肤科', doctorId: 1006, doctorName: '马敏', doctorTitle: '主任医师',
    visitPersonId: 306, visitPersonName: '孙**', visitDate: fmtDate(today()), weekday: weekdayName(today()),
    period: 2, periodDesc: '下午', timeSlot: '14:30-15:00', queueNo: 6,
    slotStartAt: fmtDate(today()) + ' 14:30:00', slotEndAt: fmtDate(today()) + ' 15:00:00',
    pickupCode: '8326', feeCent: 4500, status: 1, statusDesc: '待就诊', statusGroup: 'PENDING',
    canCancel: true, canReview: false, source: 1, createdAt: fmtDate(today()) + ' 09:15:00'
  }
]

db.appointments = APPOINTMENT_SEED.map(function (item) { return Object.assign({}, item) })

// 替诊冲突示例：徐倩在 +5 下午已有自己的放号排班，不能替诊
scheduleRows.push({
  id: nextId('schedule'),
  hospitalId: HOSPITAL.id,
  deptId: db.profile.deptId,
  doctorId: 1014,
  workDate: fmtDate(addDays(today(), 5)),
  period: 2,
  regFeeCent: 3500,
  totalQuota: 15,
  bookedCount: 9,
  status: 1,
  source: 2,
  auditRemark: null,
  auditAt: null,
  remark: null,
  createdAt: fmtDateTime(new Date()),
  slots: buildSlots(15, 2)
})

/** 停诊申请种子，引用真实存在的排班 */
function seedStopApplies() {
  const target1 = scheduleRows.filter(function (r) { return r.workDate === fmtDate(addDays(today(), 3)) })[0]
  const target2 = scheduleRows.filter(function (r) { return r.workDate === fmtDate(addDays(today(), 5)) })[0]
  const target3 = scheduleRows.filter(function (r) { return r.workDate === fmtDate(addDays(today(), 4)) })[0]

  if (target1) {
    // 已通过：排班已停诊，预约已迁移给替诊医生
    db.stopApplies.push({
      id: nextId('apply'), scheduleId: target1.id, workDate: target1.workDate, period: target1.period,
      periodName: periodName(target1.period), doctorId: db.profile.id, doctorName: db.profile.doctorName,
      stopReason: '参加省级皮肤科学术会议，全天无法出诊', stopType: 2, stopTypeName: '停诊并替诊',
      replaceDoctorId: 1014, replaceDoctorName: '徐倩', affectedCount: 6, replacedCount: 6,
      applyStatus: 1, applyStatusName: '已通过', auditRemark: '已安排徐倩医生替诊，患者已收到变更通知',
      auditAt: fmtDateTime(addDays(new Date(), -1)), createdAt: fmtDateTime(addDays(new Date(), -2)),
      cancelAt: null, canCancel: false
    })
  }
  if (target2) {
    db.stopApplies.push({
      id: nextId('apply'), scheduleId: target2.id, workDate: target2.workDate, period: target2.period,
      periodName: periodName(target2.period), doctorId: db.profile.id, doctorName: db.profile.doctorName,
      stopReason: '个人身体原因需要休整，申请停诊一次', stopType: 1, stopTypeName: '停诊不替诊',
      replaceDoctorId: null, replaceDoctorName: null, affectedCount: 0, replacedCount: 0,
      applyStatus: 2, applyStatusName: '已驳回', auditRemark: '当日号源已约满 12 人，请改约或指定替诊医生后重新提交',
      auditAt: fmtDateTime(addDays(new Date(), -1)), createdAt: fmtDateTime(addDays(new Date(), -3)),
      cancelAt: null, canCancel: false
    })
  }
  if (target3) {
    db.stopApplies.push({
      id: nextId('apply'), scheduleId: target3.id, workDate: target3.workDate, period: target3.period,
      periodName: periodName(target3.period), doctorId: db.profile.id, doctorName: db.profile.doctorName,
      stopReason: '临时出差，无法按时出诊，请审批', stopType: 1, stopTypeName: '停诊不替诊',
      replaceDoctorId: null, replaceDoctorName: null, affectedCount: 0, replacedCount: 0,
      applyStatus: 0, applyStatusName: '待审批', auditRemark: null,
      auditAt: null, createdAt: fmtDateTime(new Date()), cancelAt: null, canCancel: true
    })
  }
}

seedStopApplies()

/* ============================ 内部转换 ============================ */

function toScheduleVO(row) {
  const total = row.totalQuota || 0
  const booked = row.bookedCount || 0
  return {
    id: row.id,
    hospitalId: row.hospitalId,
    deptId: row.deptId,
    workDate: row.workDate,
    period: row.period,
    periodName: periodName(row.period),
    status: row.status,
    statusName: (SCHEDULE_STATUS[row.status] || {}).name || '',
    regFeeCent: row.regFeeCent,
    totalQuota: total,
    bookedCount: booked,
    remainCount: Math.max(total - booked, 0),
    source: row.source,
    auditRemark: row.auditRemark,
    auditAt: row.auditAt,
    createdAt: row.createdAt,
    remark: row.remark,
    slots: clone(row.slots || []),
    canResubmit: row.status === 4,
    canStop: row.status === 1
  }
}

/** 后端返回按日期分组：DoctorScheduleDayVO[] */
function groupByDay(rows) {
  const days = []
  const indexMap = {}
  rows.forEach(function (row) {
    if (!indexMap[row.workDate]) {
      indexMap[row.workDate] = { date: row.workDate, weekday: weekdayName(parseDate(row.workDate)), schedules: [] }
      days.push(indexMap[row.workDate])
    }
    indexMap[row.workDate].schedules.push(toScheduleVO(row))
  })
  days.sort(function (a, b) { return a.date < b.date ? -1 : a.date > b.date ? 1 : 0 })
  days.forEach(function (day) {
    day.schedules.sort(function (a, b) { return a.period - b.period })
  })
  return days
}

function pageResult(records, total, current, size) {
  return {
    records: clone(records),
    total: total,
    current: current,
    size: size,
    pages: size <= 0 ? 0 : Math.ceil(total / size)
  }
}

/* ============================ 工作台 ============================ */

/** 当日概览，结构同 DoctorWorkbenchVO */
export function fetchWorkbench(params) {
  const p = params || {}
  const date = p.date || fmtDate(today())
  const rows = db.appointments.filter(function (row) { return row.visitDate === date })
  const result = {
    date: date,
    total: rows.length,
    waiting: rows.filter(function (row) { return row.status === 1 }).length,
    checkedIn: rows.filter(function (row) { return row.status === 2 }).length,
    visited: rows.filter(function (row) { return row.status === 3 }).length
  }
  return delay(result)
}

/** 医生端预约列表，返回 PageResult<AppointmentListItemVO> */
export function fetchDoctorAppointments(params) {
  const p = params || {}
  const pageNum = Math.max(Number(p.pageNum) || 1, 1)
  const pageSize = Math.min(Math.max(Number(p.pageSize) || 10, 1), 50)

  let rows = db.appointments.slice()
  if (p.date) rows = rows.filter(function (row) { return row.visitDate === p.date })
  if (p.status !== undefined && p.status !== null && p.status !== '') {
    rows = rows.filter(function (row) { return row.status === Number(p.status) })
  }
  rows.sort(function (a, b) {
    if (a.visitDate !== b.visitDate) return a.visitDate < b.visitDate ? -1 : 1
    if (a.period !== b.period) return a.period - b.period
    return (a.timeSlot || '').localeCompare(b.timeSlot || '')
  })

  const total = rows.length
  const start = (pageNum - 1) * pageSize
  return delay(pageResult(rows.slice(start, start + pageSize), total, pageNum, pageSize))
}

/** 完成接诊：只有已取号(status=2)的预约可以标记就诊完成 */
export function completeAppointment(id) {
  const row = db.appointments.filter(function (item) { return item.id === Number(id) })[0]
  if (!row) return Promise.reject(new Error('预约不存在'))
  if (row.status === 3) return delay({ ok: true, message: '该预约已完成接诊' })
  if (row.status !== 2) {
    return Promise.reject(new Error('只有已取号的预约才能标记就诊完成'))
  }
  row.status = 3
  row.statusDesc = '已就诊'
  row.statusGroup = 'VISITED'
  row.canCancel = false
  row.canReview = true
  return delay({ ok: true, data: row })
}

/* ============================ 我的排班 ============================ */

/**
 * 查看本人排班，返回 DoctorScheduleDayVO[]
 * 支持 startDate / endDate / status，默认今天起 30 天，区间不超过 92 天
 */
export function fetchMySchedules(params) {
  const p = params || {}
  const start = p.startDate || fmtDate(today())
  const end = p.endDate || fmtDate(addDays(today(), CONTRACT.maxAdvanceDays))

  const startDate = parseDate(start)
  const endDate = parseDate(end)
  if (startDate && endDate) {
    if (startDate > endDate) return Promise.reject(new Error('开始日期不能晚于结束日期'))
    const span = Math.round((endDate - startDate) / 86400000)
    if (span > CONTRACT.maxRangeDays) {
      return Promise.reject(new Error('查询区间不能超过 ' + CONTRACT.maxRangeDays + ' 天'))
    }
  }

  let rows = scheduleRows.filter(function (row) {
    return row.workDate >= start && row.workDate <= end
  })
  if (p.status !== undefined && p.status !== null && p.status !== '') {
    rows = rows.filter(function (row) { return row.status === Number(p.status) })
  }
  return delay(groupByDay(rows))
}

/** 单条排班详情，结构同 DoctorSelfScheduleVO */
export function fetchMyScheduleDetail(scheduleId) {
  const row = scheduleRows.filter(function (item) { return item.id === Number(scheduleId) })[0]
  if (!row) return Promise.reject(new Error('排班不存在'))
  return delay(toScheduleVO(row))
}

/**
 * 批量提交排班计划，返回 DoctorScheduleSubmitResultVO
 * 逐条校验、允许部分成功，与后端规则一致
 */
export function submitSchedules(items) {
  const list = Array.isArray(items) ? items : []
  if (list.length === 0) return Promise.reject(new Error('请至少提交一条排班'))
  if (list.length > CONTRACT.maxBatch) {
    return Promise.reject(new Error('单次最多提交 ' + CONTRACT.maxBatch + ' 条排班'))
  }

  const result = { total: list.length, successCount: 0, failCount: 0, errors: [] }
  const lower = fmtDate(today())
  const upper = fmtDate(addDays(today(), CONTRACT.maxAdvanceDays))

  list.forEach(function (item, index) {
    const message = validateScheduleItem(item, lower, upper)
    if (message) {
      result.failCount = result.failCount + 1
      result.errors.push({
        index: index + 1,
        workDate: item.workDate || null,
        period: item.period || null,
        message: message
      })
      return
    }

    const exist = scheduleRows.filter(function (row) {
      return row.workDate === item.workDate && row.period === Number(item.period)
    })[0]

    if (!exist) {
      const row = {
        id: nextId('schedule'),
        hospitalId: HOSPITAL.id,
        deptId: Number(item.deptId) || db.profile.deptId,
        doctorId: db.profile.id,
        workDate: item.workDate,
        period: Number(item.period),
        regFeeCent: Number(item.regFeeCent) || 0,
        totalQuota: Number(item.totalQuota),
        bookedCount: 0,
        status: 0,
        source: 1,
        auditRemark: null,
        auditAt: null,
        remark: item.remark || null,
        createdAt: fmtDateTime(new Date()),
        slots: []
      }
      scheduleRows.push(row)
      result.successCount = result.successCount + 1
      return
    }

    // 已被驳回的排班：修改后重提，回到待复核
    exist.deptId = Number(item.deptId) || exist.deptId
    exist.regFeeCent = Number(item.regFeeCent) || 0
    exist.totalQuota = Number(item.totalQuota)
    exist.remark = item.remark || null
    exist.status = 0
    exist.source = 1
    exist.auditRemark = null
    exist.auditAt = null
    exist.slots = []
    result.successCount = result.successCount + 1
  })

  return delay(result, 320)
}

function validateScheduleItem(item, lower, upper) {
  if (!item.workDate) return '出诊日期不能为空'
  if (item.workDate < lower) return '排班日期不能早于今天'
  if (item.workDate > upper) return '最多只能提前 ' + CONTRACT.maxAdvanceDays + ' 天排班'
  const period = Number(item.period)
  if (period !== 1 && period !== 2) return '时段只能是上午或下午'
  const quota = Number(item.totalQuota)
  if (!quota || quota < 1) return '号源数至少为 1'
  if (quota > CONTRACT.maxQuota) return '单条排班号源数不能超过 ' + CONTRACT.maxQuota
  const fee = Number(item.regFeeCent) || 0
  if (fee < 0) return '挂号费不能为负数'
  if (fee > CONTRACT.maxFeeCent) return '挂号费超出上限'

  const deptId = Number(item.deptId) || db.profile.deptId
  if (deptId !== db.profile.deptId) return '只能选择本人所属科室'

  const exist = scheduleRows.filter(function (row) {
    return row.workDate === item.workDate && row.period === period
  })[0]
  if (exist) {
    if (exist.status === 0) return '该时段已提交，正在等待医院复核'
    if (exist.status === 1) return '该时段已经放号，如需停诊请提交停诊申请'
    if (exist.status === 2) return '该时段已停诊，不能重复提交'
    if (exist.status === 3) return '该时段排班已过期，不能重复提交'
  }

  const limit = Number(db.profile.maxDailyLimit) || 0
  if (limit > 0) {
    const used = scheduleRows
      .filter(function (row) { return row.workDate === item.workDate && (!exist || row.id !== exist.id) })
      .reduce(function (sum, row) { return sum + (row.totalQuota || 0) }, 0)
    if (used + quota > limit) {
      return '当日号源合计不能超过 ' + limit + '，已排 ' + used
    }
  }
  return ''
}

/* ============================ 停诊与替诊 ============================ */

/** 可选替诊医生，结构同 ReplaceDoctorVO[] */
export function fetchReplaceDoctors(scheduleId) {
  const row = scheduleRows.filter(function (item) { return item.id === Number(scheduleId) })[0]
  if (!row) return Promise.reject(new Error('排班不存在'))

  const list = COLLEAGUES.map(function (doctor) {
    // 同院同科、状态正常、该时段没有自己的排班才可以替诊
    const conflict = scheduleRows.filter(function (item) {
      return item.doctorId === doctor.doctorId &&
        item.workDate === row.workDate &&
        item.period === row.period &&
        (item.status === 0 || item.status === 1)
    })[0]
    let reason = null
    if (conflict) {
      reason = conflict.status === 1
        ? '该医生此时段已有放号排班，需剩余号源足够才能替诊'
        : '该医生此时段已有待复核排班'
    }
    return {
      doctorId: doctor.doctorId,
      doctorName: doctor.doctorName,
      titleName: doctor.titleName,
      deptId: doctor.deptId,
      deptName: doctor.deptName,
      available: reason === null,
      unavailableReason: reason
    }
  })
  return delay(list)
}

/** 提交停诊申请，返回 DoctorStopApplyVO */
export function submitStopApply(param) {
  const p = param || {}
  const row = scheduleRows.filter(function (item) { return item.id === Number(p.scheduleId) })[0]
  if (!row) return Promise.reject(new Error('排班不存在，请刷新后重试'))
  if (row.status !== 1) return Promise.reject(new Error('只有已放号的排班才能申请停诊'))

  const start = startTimeOf(row.workDate, row.period)
  const deadline = new Date(Date.now() + CONTRACT.stopMinHours * 3600 * 1000)
  if (!start || start <= deadline) {
    return Promise.reject(new Error('距开诊不足 ' + CONTRACT.stopMinHours + ' 小时，不能申请停诊'))
  }

  const reason = (p.stopReason || '').trim()
  if (reason.length < 2) return Promise.reject(new Error('停诊原因需在 2 到 255 字之间'))
  if (reason.length > 255) return Promise.reject(new Error('停诊原因不能超过 255 字'))

  const stopType = Number(p.stopType)
  if (stopType !== 1 && stopType !== 2) return Promise.reject(new Error('停诊类型只能是 1 或 2'))

  let replaceDoctorName = null
  if (stopType === 2) {
    if (!p.replaceDoctorId) return Promise.reject(new Error('请选择替诊医生'))
    const target = COLLEAGUES.filter(function (item) { return item.doctorId === Number(p.replaceDoctorId) })[0]
    if (!target) return Promise.reject(new Error('替诊医生不符合要求'))
    replaceDoctorName = target.doctorName
  }

  const pending = db.stopApplies.filter(function (item) {
    return item.scheduleId === row.id && item.applyStatus === 0
  })[0]
  if (pending) return Promise.reject(new Error('该排班已有待审批的停诊申请，请勿重复提交'))

  const apply = {
    id: nextId('apply'),
    scheduleId: row.id,
    workDate: row.workDate,
    period: row.period,
    periodName: periodName(row.period),
    doctorId: db.profile.id,
    doctorName: db.profile.doctorName,
    stopReason: reason,
    stopType: stopType,
    stopTypeName: stopType === 2 ? '停诊并替诊' : '停诊不替诊',
    replaceDoctorId: stopType === 2 ? Number(p.replaceDoctorId) : null,
    replaceDoctorName: replaceDoctorName,
    affectedCount: 0,
    replacedCount: 0,
    applyStatus: 0,
    applyStatusName: '待审批',
    auditRemark: null,
    auditAt: null,
    createdAt: fmtDateTime(new Date()),
    cancelAt: null,
    canCancel: true
  }
  db.stopApplies.unshift(apply)
  return delay(apply, 300)
}

/** 我的停诊申请分页，返回 PageResult<DoctorStopApplyVO> */
export function fetchStopApplies(params) {
  const p = params || {}
  const pageNum = Math.max(Number(p.pageNum) || 1, 1)
  const pageSize = Math.min(Math.max(Number(p.pageSize) || 20, 1), 100)

  let rows = db.stopApplies.slice()
  if (p.applyStatus !== undefined && p.applyStatus !== null && p.applyStatus !== '') {
    rows = rows.filter(function (row) { return row.applyStatus === Number(p.applyStatus) })
  }
  rows.sort(function (a, b) {
    return (b.createdAt || '').localeCompare(a.createdAt || '')
  })

  const total = rows.length
  const start = (pageNum - 1) * pageSize
  const pageRows = rows.slice(start, start + pageSize).map(function (row) {
    return Object.assign({}, row, { canCancel: row.applyStatus === 0 })
  })
  return delay(pageResult(pageRows, total, pageNum, pageSize))
}

/** 停诊申请详情 */
export function fetchStopApplyDetail(applyId) {
  const row = db.stopApplies.filter(function (item) { return item.id === Number(applyId) })[0]
  if (!row) return Promise.reject(new Error('停诊申请不存在'))
  return delay(Object.assign({}, row, { canCancel: row.applyStatus === 0 }))
}

/** 撤销申请：仅待审批状态可撤销 */
export function cancelStopApply(applyId) {
  const row = db.stopApplies.filter(function (item) { return item.id === Number(applyId) })[0]
  if (!row) return Promise.reject(new Error('停诊申请不存在'))
  if (row.applyStatus !== 0) return Promise.reject(new Error('只有待审批的申请可以撤销'))
  row.applyStatus = 3
  row.applyStatusName = '已撤销'
  row.cancelAt = fmtDateTime(new Date())
  row.canCancel = false
  return delay({ ok: true })
}

/* ============================ 个人资料 ============================ */

/** 查看个人资料，结构同 DoctorDTO */
export function fetchMyProfile() {
  return delay(db.profile)
}

/** 维护资料：只能改后端 DoctorMeUpdateDto 里的字段 */
export function updateMyProfile(patch) {
  const p = patch || {}
  const errors = []
  if (p.doctorName !== undefined && String(p.doctorName).length > 50) errors.push('姓名不能超过 50 个字符')
  if (p.avatarUrl !== undefined && String(p.avatarUrl).length > 255) errors.push('头像地址不能超过 255 个字符')
  if (p.specialty !== undefined && String(p.specialty).length > 255) errors.push('擅长疾病不能超过 255 个字符')
  if (p.intro !== undefined && String(p.intro).length > 5000) errors.push('个人简介不能超过 5000 个字符')
  if (p.licenseNo !== undefined && String(p.licenseNo).length > 64) errors.push('执业证编号不能超过 64 个字符')
  if (p.licenseUrl !== undefined && String(p.licenseUrl).length > 255) errors.push('执业证地址不能超过 255 个字符')
  if (p.certImages !== undefined && String(p.certImages).length > 5000) errors.push('资质材料不能超过 5000 个字符')
  if (errors.length) return Promise.reject(new Error(errors[0]))

  if (p.doctorName !== undefined) db.profile.doctorName = String(p.doctorName).trim()
  if (p.titleCode !== undefined) {
    db.profile.titleCode = String(p.titleCode)
    db.profile.titleName = titleName(p.titleCode)
  }
  if (p.avatarUrl !== undefined) db.profile.avatarUrl = String(p.avatarUrl).trim()
  if (p.specialty !== undefined) db.profile.specialty = String(p.specialty).trim()
  if (p.intro !== undefined) db.profile.intro = String(p.intro).trim()
  if (p.licenseNo !== undefined) db.profile.licenseNo = String(p.licenseNo).trim()
  if (p.licenseUrl !== undefined) db.profile.licenseUrl = String(p.licenseUrl).trim()
  if (p.certImages !== undefined) db.profile.certImages = String(p.certImages).trim()
  db.profile.updatedAt = fmtDateTime(new Date())
  return delay(db.profile)
}

/** 提交医院管理员复核：审核状态回到待审核，状态置为正常 */
export function submitMyAudit() {
  db.profile.auditStatus = 0
  db.profile.auditStatusName = auditStatusName(0)
  db.profile.status = 1
  db.profile.statusName = statusName(1)
  db.profile.updatedAt = fmtDateTime(new Date())
  return delay({ ok: true })
}

/* ============================ 展示用字典 ============================ */

/** 排班可申请停诊的时间判断，页面用来提示“距开诊不足 24 小时” */
export function canApplyStopByTime(workDate, period) {
  const start = startTimeOf(workDate, period)
  if (!start) return false
  return start.getTime() > Date.now() + CONTRACT.stopMinHours * 3600 * 1000
}

/** 医院名 / 科室名，后端只返回 id，页面用它翻译 */
export function hospitalName(id) {
  return Number(id) === HOSPITAL.id ? HOSPITAL.hospitalName : '未知医院'
}

export function deptName(id) {
  const hit = DEPARTMENTS.filter(function (item) { return item.id === Number(id) })[0]
  return hit ? hit.deptName : '未知科室'
}

/** 分转元，用于展示 */
export function centToYuan(cent) {
  const value = Number(cent) || 0
  return (value / 100).toFixed(2)
}

export { fmtDate as formatDate, weekdayName as formatWeekday, periodName as formatPeriod }