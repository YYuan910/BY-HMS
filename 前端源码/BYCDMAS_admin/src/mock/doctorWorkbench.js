/**
 * 医生工作台 · 假数据 + 模拟接口
 * ------------------------------------------------------------------
 * 这个文件（以及整个 src/mock 目录）只用于本地预览。
 * 接入真实后端时：
 *   1. 删除 src/mock 目录
 *   2. 打开 src/api/doctorWorkbench.js，把 export * 换成 axios 请求
 *   3. 页面不用改（函数名、参数、返回结构都和后端约定保持一致即可）
 * ------------------------------------------------------------------
 * 现有接口（都是 async，返回 Promise）：
 *   fetchWorkbench()                 今日工作台：统计卡 + 今日就诊列表
 *   takeAppointment(id)              接诊（把状态改成已完成）
 *   fetchAppointmentDetail(id)       某条预约的详情
 *   fetchSchedule(month)             月排班：出诊日 + 时段号源
 *   fetchPatientStats()              我的患者：4 个统计
 *   fetchPatients(keyword)           我的患者：列表（可按姓名/科室筛选）
 *   fetchPatientRecords(patientId)   某个患者的病历记录
 *   fetchIncome()                    我的收入：统计 + 近 6 个月趋势 + 明细
 *   fetchProfile()                   个人资料
 *   saveProfile(patch)               保存个人资料（挂号费 / 电话 / 擅长领域）
 */

/* ============================ 医生基本信息 ============================ */

export const DOCTOR_PROFILE = {
  id: 'D2001',
  name: '张明华',
  title: '主任医师',
  dept: '神经内科',
  hospital: '四川大学华西医院',
  years: 30,
  fee: 50,
  phone: '138****8888',
  goodAt: '擅长脑血管疾病、帕金森病、癫痫等神经系统疾病的诊断与治疗。从事神经内科临床工作三十年，具有丰富的临床经验，发表学术论文五十余篇。'
}

/* ============================ 今日工作台 ============================ */

export const TODAY_STATS = {
  appointments: 5,   // 今日预约
  done: 2,           // 已就诊
  waiting: 3,        // 今日待就诊
  monthVisits: 328,  // 本月就诊总数
  monthIncome: 16400 // 本月收入
}

/** 今日就诊患者列表 */
export const TODAY_APPOINTMENTS = [
  {
    id: 9001, time: '09:00', patient: '张三', gender: '男', age: 28,
    patientNo: 'P20261106001', complaint: '头晕头痛',
    status: 'done', visitedAt: '09:12', type: '初诊'
  },
  {
    id: 9002, time: '09:30', patient: '李四', gender: '女', age: 45,
    patientNo: 'P20261105002', complaint: '失眠多梦',
    status: 'done', visitedAt: '09:41', type: '复诊'
  },
  {
    id: 9003, time: '10:00', patient: '王五', gender: '男', age: 60,
    patientNo: 'P20261104003', complaint: '手脚麻木',
    status: 'waiting', visitedAt: '', type: '复诊'
  },
  {
    id: 9004, time: '10:30', patient: '赵六', gender: '女', age: 35,
    patientNo: 'P20261102004', complaint: '记忆力下降',
    status: 'waiting', visitedAt: '', type: '初诊'
  },
  {
    id: 9005, time: '11:00', patient: '钱七', gender: '男', age: 52,
    patientNo: 'P20261101005', complaint: '耳鸣',
    status: 'waiting', visitedAt: '', type: '复诊'
  }
]

/* ============================ 我的排班 ============================ */

/**
 * 排班规则：每周二、四、六出诊，上午 + 下午两个时段。
 * 具体号源数量按日期生成，避免手写一大堆重复数据。
 */
export const SCHEDULE_RULE = {
  clinicWeekdays: [2, 4, 6], // 1 = 周一 …… 7 = 周日
  slots: [
    { name: '上午', time: '08:30 - 11:30', total: 20 },
    { name: '下午', time: '14:00 - 17:00', total: 15 }
  ]
}

/* ============================ 我的患者 ============================ */

export const PATIENT_STATS = {
  total: 1256,     // 我的患者总数
  monthNew: 45,    // 本月新增
  revisit: 386,    // 复诊患者
  avgRevisit: 2.3  // 平均复诊次数
}

export const PATIENTS = [
  {
    id: 'P20261106001', name: '张三', gender: '男', age: 28, dept: '神经内科',
    visits: 3, lastVisit: '2026-11-06', firstVisit: '2026-05-12',
    records: [
      { date: '2026-11-06', type: '复诊', complaint: '头晕较前缓解，偶有晨起头部胀痛', diagnosis: '紧张型头痛', prescription: '甲钴胺片、氟桂利嗪胶囊' },
      { date: '2026-08-19', type: '复诊', complaint: '头晕频次减少', diagnosis: '紧张型头痛', prescription: '氟桂利嗪胶囊' },
      { date: '2026-05-12', type: '初诊', complaint: '反复头晕头痛两周', diagnosis: '紧张型头痛', prescription: '甲钴胺片、布洛芬缓释胶囊' }
    ]
  },
  {
    id: 'P20261105002', name: '李四', gender: '女', age: 45, dept: '神经内科',
    visits: 2, lastVisit: '2026-11-05', firstVisit: '2026-09-08',
    records: [
      { date: '2026-11-05', type: '复诊', complaint: '入睡困难改善，仍有多梦', diagnosis: '睡眠障碍', prescription: '右佐匹克隆片、乌灵胶囊' },
      { date: '2026-09-08', type: '初诊', complaint: '入睡困难三个月，多梦易醒', diagnosis: '睡眠障碍', prescription: '乌灵胶囊、褪黑素片' }
    ]
  },
  {
    id: 'P20261104003', name: '王五', gender: '男', age: 60, dept: '神经内科',
    visits: 5, lastVisit: '2026-11-04', firstVisit: '2026-03-22',
    records: [
      { date: '2026-11-04', type: '复诊', complaint: '双手麻木较前减轻', diagnosis: '周围神经病', prescription: '甲钴胺片、维生素B1片' },
      { date: '2026-08-14', type: '复诊', complaint: '夜间手麻明显', diagnosis: '周围神经病', prescription: '甲钴胺片' },
      { date: '2026-03-22', type: '初诊', complaint: '双手麻木半年', diagnosis: '周围神经病', prescription: '甲钴胺片、维生素B1片' }
    ]
  },
  {
    id: 'P20261102004', name: '赵六', gender: '女', age: 35, dept: '神经内科',
    visits: 1, lastVisit: '2026-11-02', firstVisit: '2026-11-02',
    records: [
      { date: '2026-11-02', type: '初诊', complaint: '近期记忆力下降，注意力不集中', diagnosis: '记忆力下降待查', prescription: '建议完善头颅影像检查' }
    ]
  },
  {
    id: 'P20261101005', name: '钱七', gender: '男', age: 52, dept: '神经内科',
    visits: 2, lastVisit: '2026-10-29', firstVisit: '2026-07-16',
    records: [
      { date: '2026-10-29', type: '复诊', complaint: '耳鸣持续，伴轻度头晕', diagnosis: '神经性耳鸣', prescription: '甲钴胺片、银杏叶提取物片' },
      { date: '2026-07-16', type: '初诊', complaint: '右耳耳鸣两月', diagnosis: '神经性耳鸣', prescription: '银杏叶提取物片' }
    ]
  },
  {
    id: 'P20261028006', name: '孙八', gender: '女', age: 41, dept: '神经内科',
    visits: 4, lastVisit: '2026-10-28', firstVisit: '2026-02-11',
    records: [
      { date: '2026-10-28', type: '复诊', complaint: '偏头痛发作次数减少', diagnosis: '偏头痛', prescription: '氟桂利嗪胶囊' },
      { date: '2026-06-03', type: '复诊', complaint: '月经前后头痛', diagnosis: '偏头痛', prescription: '氟桂利嗪胶囊、布洛芬缓释胶囊' }
    ]
  },
  {
    id: 'P20261023007', name: '周九', gender: '男', age: 66, dept: '神经内科',
    visits: 6, lastVisit: '2026-10-23', firstVisit: '2025-12-05',
    records: [
      { date: '2026-10-23', type: '复诊', complaint: '手抖幅度减小', diagnosis: '帕金森病', prescription: '多巴丝肼片' },
      { date: '2026-04-18', type: '复诊', complaint: '行走稍稳', diagnosis: '帕金森病', prescription: '多巴丝肼片、普拉克索片' }
    ]
  },
  {
    id: 'P20261018008', name: '吴十', gender: '女', age: 29, dept: '神经内科',
    visits: 2, lastVisit: '2026-10-18', firstVisit: '2026-08-27',
    records: [
      { date: '2026-10-18', type: '复诊', complaint: '情绪波动，睡眠差', diagnosis: '植物神经功能紊乱', prescription: '乌灵胶囊' },
      { date: '2026-08-27', type: '初诊', complaint: '心慌、出汗、睡眠差', diagnosis: '植物神经功能紊乱', prescription: '乌灵胶囊、谷维素片' }
    ]
  },
  {
    id: 'P20261012009', name: '郑一', gender: '男', age: 48, dept: '神经内科',
    visits: 3, lastVisit: '2026-10-12', firstVisit: '2026-05-30',
    records: [
      { date: '2026-10-12', type: '复诊', complaint: '面部麻木减轻', diagnosis: '面神经炎恢复期', prescription: '甲钴胺片' },
      { date: '2026-05-30', type: '初诊', complaint: '右侧面部麻木三天', diagnosis: '面神经炎', prescription: '甲钴胺片、泼尼松片' }
    ]
  },
  {
    id: 'P20261005010', name: '冯二', gender: '女', age: 55, dept: '神经内科',
    visits: 5, lastVisit: '2026-10-05', firstVisit: '2026-01-19',
    records: [
      { date: '2026-10-05', type: '复诊', complaint: '颈部僵硬缓解', diagnosis: '颈椎病', prescription: '甲钴胺片、塞来昔布胶囊' },
      { date: '2026-01-19', type: '初诊', complaint: '颈肩部疼痛伴手指麻木', diagnosis: '颈椎病', prescription: '塞来昔布胶囊' }
    ]
  }
]

/* ============================ 我的收入 ============================ */

export const INCOME_STATS = {
  month: 16400,       // 本月收入
  lastMonth: 14200,   // 上月收入
  total: 486000,      // 累计收入
  avgPerOrder: 50     // 平均单笔
}

/** 近 6 个月收入趋势 */
export const INCOME_TREND = [
  { month: '6月', value: 12800 },
  { month: '7月', value: 11900 },
  { month: '8月', value: 13600 },
  { month: '9月', value: 15400 },
  { month: '10月', value: 14200 },
  { month: '11月', value: 16400 }
]

/** 收入明细 */
export const INCOME_DETAILS = [
  { date: '2026-11-06', visits: 15, fee: 750,  rate: 0.8, actual: 600 },
  { date: '2026-11-05', visits: 18, fee: 900,  rate: 0.8, actual: 720 },
  { date: '2026-11-04', visits: 12, fee: 600,  rate: 0.8, actual: 480 },
  { date: '2026-11-03', visits: 16, fee: 800,  rate: 0.8, actual: 640 },
  { date: '2026-11-02', visits: 14, fee: 700,  rate: 0.8, actual: 560 },
  { date: '2026-10-30', visits: 17, fee: 850,  rate: 0.8, actual: 680 },
  { date: '2026-10-29', visits: 13, fee: 650,  rate: 0.8, actual: 520 },
  { date: '2026-10-28', visits: 11, fee: 550,  rate: 0.8, actual: 440 },
  { date: '2026-10-27', visits: 16, fee: 800,  rate: 0.8, actual: 640 },
  { date: '2026-10-26', visits: 15, fee: 750,  rate: 0.8, actual: 600 }
]

/* ============================ 工具 ============================ */

const delay = (ms = 260) => new Promise((resolve) => setTimeout(resolve, ms))

const clone = (data) => JSON.parse(JSON.stringify(data))

/* ============================ 模拟接口 ============================ */

/** 今日工作台：统计卡 + 今日就诊列表 */
export async function fetchWorkbench() {
  await delay()
  const done = TODAY_APPOINTMENTS.filter((item) => item.status === 'done').length
  const waiting = TODAY_APPOINTMENTS.length - done
  return {
    stats: {
      ...TODAY_STATS,
      appointments: TODAY_APPOINTMENTS.length,
      done: done,
      waiting: waiting
    },
    appointments: clone(TODAY_APPOINTMENTS),
    date: new Date().toISOString().slice(0, 10)
  }
}

/** 某条预约详情 */
export async function fetchAppointmentDetail(id) {
  await delay(200)
  const item = TODAY_APPOINTMENTS.find((row) => row.id === Number(id))
  return item ? clone(item) : null
}

/** 接诊：把该条改成已完成 */
export async function takeAppointment(id) {
  await delay(260)
  const item = TODAY_APPOINTMENTS.find((row) => row.id === Number(id))
  if (!item) return { ok: false, message: '没有找到该预约' }
  if (item.status === 'done') return { ok: false, message: '该患者已接诊' }
  item.status = 'done'
  const now = new Date()
  item.visitedAt = String(now.getHours()).padStart(2, '0') + ':' + String(now.getMinutes()).padStart(2, '0')
  return { ok: true, data: clone(item) }
}

/** 月排班：传 'YYYY-MM'，返回该月每一天是否有出诊 + 时段号源 */
export async function fetchSchedule(month) {
  await delay()
  const monthKey = month || formatMonth(new Date())
  const [year, mon] = monthKey.split('-').map(Number)
  const daysInMonth = new Date(year, mon, 0).getDate()
  const list = []
  for (let d = 1; d <= daysInMonth; d++) {
    const date = new Date(year, mon - 1, d)
    const weekday = date.getDay() === 0 ? 7 : date.getDay() // 1 周一 …… 7 周日
    const isClinic = SCHEDULE_RULE.clinicWeekdays.indexOf(weekday) !== -1
    const slots = isClinic
      ? SCHEDULE_RULE.slots.map(function (slot, index) {
          // 号源用日期 + 时段做伪随机，保证每次刷新一致
          const booked = ((d * 3 + index * 7) % (slot.total - 4)) + 2
          return {
            name: slot.name,
            time: slot.time,
            total: slot.total,
            booked: booked,
            left: slot.total - booked
          }
        })
      : []
    list.push({
      date: year + '-' + String(mon).padStart(2, '0') + '-' + String(d).padStart(2, '0'),
      day: d,
      weekday: weekday,
      clinic: isClinic,
      slots: slots
    })
  }
  return {
    month: monthKey,
    days: list,
    summary: {
      clinicDays: list.filter((item) => item.clinic).length,
      monthVisits: SCHEDULE_RULE.slots.reduce((sum, slot) => sum + slot.total, 0) * list.filter((item) => item.clinic).length
    }
  }
}

/** 我的患者：统计 */
export async function fetchPatientStats() {
  await delay(200)
  return clone(PATIENT_STATS)
}

/** 我的患者：列表（keyword 匹配姓名 / 科室） */
export async function fetchPatients(keyword) {
  await delay()
  const kw = (keyword || '').trim()
  const list = kw
    ? PATIENTS.filter((item) => item.name.indexOf(kw) !== -1 || item.dept.indexOf(kw) !== -1)
    : PATIENTS
  return clone(list)
}

/** 某个患者的病历记录 */
export async function fetchPatientRecords(patientId) {
  await delay(240)
  const patient = PATIENTS.find((item) => item.id === patientId)
  if (!patient) return null
  return {
    patient: {
      id: patient.id, name: patient.name, gender: patient.gender, age: patient.age,
      dept: patient.dept, visits: patient.visits, lastVisit: patient.lastVisit, firstVisit: patient.firstVisit
    },
    records: clone(patient.records)
  }
}

/** 我的收入：统计 + 趋势 + 明细 */
export async function fetchIncome() {
  await delay()
  return {
    stats: clone(INCOME_STATS),
    trend: clone(INCOME_TREND),
    details: clone(INCOME_DETAILS)
  }
}

/** 个人资料 */
export async function fetchProfile() {
  await delay(200)
  return clone(DOCTOR_PROFILE)
}

/** 保存个人资料：只改这三项，其余是平台维护的只读信息 */
export async function saveProfile(patch) {
  await delay(300)
  if (patch.fee !== undefined) DOCTOR_PROFILE.fee = Number(patch.fee)
  if (patch.phone !== undefined) DOCTOR_PROFILE.phone = patch.phone
  if (patch.goodAt !== undefined) DOCTOR_PROFILE.goodAt = patch.goodAt
  return { ok: true, data: clone(DOCTOR_PROFILE) }
}

/* 内部工具 */
function formatMonth(date) {
  return date.getFullYear() + '-' + String(date.getMonth() + 1).padStart(2, '0')
}
