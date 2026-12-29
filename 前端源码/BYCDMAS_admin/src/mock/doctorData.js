/**
 * ============================================================
 *  医生管理 - 假数据文件（页面唯一的假数据来源）
 * ============================================================
 *  页面里没有写死任何医生数据，全部来自本文件。
 *  后端接口做好之后：
 *    1. 删除本文件（src/mock 整个目录可删）
 *    2. 打开 src/api/doctor.js，把转发改成真实请求
 *    3. 页面 DoctorManage.vue 不需要改动
 * ============================================================
 */

// ---------- 下拉选项 ----------
export const HOSPITALS = [
  '四川大学华西医院',
  '成都市第四人民医院',
  '成都锦欣脑科医院',
  '成都军大医院',
  '四川省人民医院',
  '北京协和医院',
  '上海瑞金医院',
  '广州中山一院'
]

export const DEPTS = [
  '神经内科', '神经外科', '精神心理科', '皮肤科', '骨科',
  '心内科', '儿科', '妇科', '呼吸内科', '消化内科', '眼科', '耳鼻喉科'
]

export const TITLES = ['主任医师', '副主任医师', '主治医师', '住院医师']

// ---------- 医生名单 ----------
const DOCTOR_SEED = [
  {
    id: 1001, name: '张明华', gender: '男', age: 58, licenseNo: '1102****0031',
    hospital: '成都锦欣脑科医院', dept: '神经内科', title: '主任医师',
    years: 30, fee: 50, goodRate: 98, todayAppt: 32,
    goodAt: '脑血管病、帕金森病、癫痫',
    intro: '从事神经内科临床工作 30 年，擅长脑血管病的规范化诊疗与帕金森病全程管理，主持省级课题 3 项。',
    auditStatus: 'approved', onlineStatus: 'online', blacklisted: false,
    createTime: '2025-03-12 09:20', auditTime: '2025-03-14 10:05', rejectReason: ''
  },
  {
    id: 1002, name: '李雪梅', gender: '女', age: 46, licenseNo: '1103****0147',
    hospital: '四川省建筑医院', dept: '神经外科', title: '副主任医师',
    years: 20, fee: 40, goodRate: 97, todayAppt: 18,
    goodAt: '颅脑创伤、颅内肿瘤、三叉神经痛',
    intro: '主攻颅脑创伤急救与颅内肿瘤显微手术，年完成手术 200 余台。',
    auditStatus: 'approved', onlineStatus: 'online', blacklisted: false,
    createTime: '2025-06-08 14:30', auditTime: '2025-06-10 09:00', rejectReason: ''
  },
  {
    id: 1003, name: '王建国', gender: '男', age: 39, licenseNo: '1101****0266',
    hospital: '成都军大医院', dept: '精神心理科', title: '主治医师',
    years: 15, fee: 25, goodRate: 94, todayAppt: 0,
    goodAt: '抑郁症、焦虑障碍、睡眠障碍',
    intro: '专注成人情绪障碍的药物治疗与心理干预，累计接诊八千余人次。',
    auditStatus: 'pending', onlineStatus: 'offline', blacklisted: false,
    createTime: '2026-11-16 10:12', auditTime: '', rejectReason: ''
  },
  {
    id: 1004, name: '赵芳', gender: '女', age: 52, licenseNo: '1104****0092',
    hospital: '四川大学华西医院', dept: '皮肤科', title: '主任医师',
    years: 28, fee: 60, goodRate: 99, todayAppt: 40,
    goodAt: '银屑病、白癜风、特应性皮炎',
    intro: '皮肤科教研室副主任，长期从事免疫性皮肤病的基础与临床研究。',
    auditStatus: 'approved', onlineStatus: 'offline', blacklisted: false,
    createTime: '2025-01-20 15:40', auditTime: '2025-01-22 11:20', rejectReason: ''
  },
  {
    id: 1005, name: '孙伟', gender: '男', age: 36, licenseNo: '1105****0318',
    hospital: '四川省人民医院', dept: '骨科', title: '主治医师',
    years: 12, fee: 30, goodRate: 92, todayAppt: 12,
    goodAt: '关节镜微创、运动损伤、半月板修复',
    intro: '擅长膝关节、肩关节镜微创手术，曾赴德国进修运动医学。',
    auditStatus: 'pending', onlineStatus: 'offline', blacklisted: false,
    createTime: '2026-11-17 08:50', auditTime: '', rejectReason: ''
  },
  {
    id: 1006, name: '马敏', gender: '女', age: 44, licenseNo: '1106****0075',
    hospital: '成都市第四人民医院', dept: '皮肤科', title: '主任医师',
    years: 22, fee: 45, goodRate: 98, todayAppt: 26,
    goodAt: '痤疮、湿疹、敏感性皮肤修复',
    intro: '皮肤科主任，擅长慢性湿疹与敏感性皮肤的阶梯式治疗，门诊量常年居院内前列。',
    auditStatus: 'approved', onlineStatus: 'online', blacklisted: false,
    createTime: '2025-02-18 09:10', auditTime: '2025-02-20 16:00', rejectReason: ''
  },
  {
    id: 1007, name: '周文斌', gender: '男', age: 48, licenseNo: '1107****0183',
    hospital: '上海瑞金医院', dept: '心内科', title: '副主任医师',
    years: 24, fee: 50, goodRate: 96, todayAppt: 20,
    goodAt: '冠心病介入、高血压、高脂血症',
    intro: '年完成冠脉介入手术三百余例，参与多项国家级心血管队列研究。',
    auditStatus: 'approved', onlineStatus: 'online', blacklisted: false,
    createTime: '2025-04-02 11:00', auditTime: '2025-04-05 09:30', rejectReason: ''
  },
  {
    id: 1008, name: '陈静怡', gender: '女', age: 34, licenseNo: '1108****0244',
    hospital: '成都市第四人民医院', dept: '精神心理科', title: '主治医师',
    years: 9, fee: 20, goodRate: 95, todayAppt: 8,
    goodAt: '青少年情绪障碍、双相情感障碍',
    intro: '专注青少年心理健康，擅长家庭治疗与学校适应问题的联合干预。',
    auditStatus: 'approved', onlineStatus: 'online', blacklisted: false,
    createTime: '2025-09-11 16:25', auditTime: '2025-09-13 10:10', rejectReason: ''
  },
  {
    id: 1009, name: '刘建国', gender: '男', age: 55, licenseNo: '1109****0057',
    hospital: '北京协和医院', dept: '心内科', title: '主任医师',
    years: 31, fee: 80, goodRate: 99, todayAppt: 45,
    goodAt: '心律失常、心力衰竭、心脏起搏',
    intro: '心内科教授、博士生导师，擅长复杂心律失常的射频消融与器械治疗。',
    auditStatus: 'approved', onlineStatus: 'online', blacklisted: false,
    createTime: '2024-11-25 10:00', auditTime: '2024-11-27 14:00', rejectReason: ''
  },
  {
    id: 1010, name: '林美玲', gender: '女', age: 41, licenseNo: '1110****0116',
    hospital: '成都市第四人民医院', dept: '儿科', title: '副主任医师',
    years: 17, fee: 35, goodRate: 97, todayAppt: 22,
    goodAt: '小儿哮喘、反复呼吸道感染、过敏性疾病',
    intro: '从事儿科临床十七年，擅长儿童哮喘的长期管理与过敏原干预。',
    auditStatus: 'approved', onlineStatus: 'offline', blacklisted: false,
    createTime: '2025-05-19 09:45', auditTime: '2025-05-21 15:10', rejectReason: ''
  },
  {
    id: 1011, name: '郑海涛', gender: '男', age: 37, licenseNo: '1111****0298',
    hospital: '广州中山一院', dept: '骨科', title: '主治医师',
    years: 13, fee: 30, goodRate: 90, todayAppt: 6,
    goodAt: '脊柱侧弯、腰椎间盘突出',
    intro: '专注脊柱退行性疾病的阶梯化治疗，熟悉椎间孔镜技术。',
    auditStatus: 'rejected', onlineStatus: 'offline', blacklisted: false,
    createTime: '2026-11-08 13:15', auditTime: '2026-11-10 09:40',
    rejectReason: '执业医师资格证照片模糊，无法核验，请重新上传清晰证件照'
  },
  {
    id: 1012, name: '何雨桐', gender: '女', age: 29, licenseNo: '1112****0061',
    hospital: '成都市第四人民医院', dept: '妇科', title: '住院医师',
    years: 4, fee: 15, goodRate: 91, todayAppt: 0,
    goodAt: '妇科炎症、月经不调、孕期保健',
    intro: '硕士毕业于四川大学，主攻妇科常见病的规范化门诊诊疗。',
    auditStatus: 'pending', onlineStatus: 'offline', blacklisted: false,
    createTime: '2026-11-16 17:40', auditTime: '', rejectReason: ''
  },
  {
    id: 1013, name: '吴天成', gender: '男', age: 45, licenseNo: '1113****0330',
    hospital: '成都军大医院', dept: '精神心理科', title: '副主任医师',
    years: 19, fee: 30, goodRate: 88, todayAppt: 5,
    goodAt: '物质依赖、睡眠障碍、情绪管理',
    intro: '长期从事成瘾医学与睡眠障碍诊疗，主持社区心理干预项目。',
    auditStatus: 'approved', onlineStatus: 'online', blacklisted: true,
    createTime: '2025-07-30 10:30', auditTime: '2025-08-02 11:00', rejectReason: ''
    },
  {
    id: 1014, name: '徐倩', gender: '女', age: 38, licenseNo: '1114****0169',
    hospital: '四川大学华西医院', dept: '皮肤科', title: '主治医师',
    years: 11, fee: 25, goodRate: 96, todayAppt: 15,
    goodAt: '色素性皮肤病、激光美容、痤疮瘢痕',
    intro: '擅长光电治疗与皮肤屏障修复，参与编写科室激光操作规范。',
    auditStatus: 'approved', onlineStatus: 'online', blacklisted: false,
    createTime: '2025-10-14 14:00', auditTime: '2025-10-16 09:20', rejectReason: ''
  },
  {
    id: 1015, name: '罗志强', gender: '男', age: 50, licenseNo: '1115****0241',
    hospital: '四川省人民医院', dept: '呼吸内科', title: '主任医师',
    years: 26, fee: 55, goodRate: 97, todayAppt: 18,
    goodAt: '慢阻肺、肺结节、肺部感染',
    intro: '呼吸内科主任医师，擅长慢阻肺全程管理与肺结节随访策略制定。',
    auditStatus: 'approved', onlineStatus: 'offline', blacklisted: false,
    createTime: '2025-03-28 08:30', auditTime: '2025-03-30 10:40', rejectReason: ''
  },
  {
    id: 1016, name: '高雪', gender: '女', age: 32, licenseNo: '1116****0088',
    hospital: '成都市第四人民医院', dept: '儿科', title: '住院医师',
    years: 6, fee: 15, goodRate: 93, todayAppt: 3,
    goodAt: '新生儿黄疸、儿童保健、生长发育评估',
    intro: '擅长新生儿常见问题处理与儿童生长发育的定期评估指导。',
    auditStatus: 'pending', onlineStatus: 'offline', blacklisted: false,
    createTime: '2026-11-18 08:10', auditTime: '', rejectReason: ''
  }
]

// ---------- 运行时数据（不直接改动上面的名单） ----------
let db = DOCTOR_SEED.map(function (item) { return Object.assign({}, item) })

const clone = function (data) {
  return JSON.parse(JSON.stringify(data === undefined ? null : data))
}

const delay = function (data, ms) {
  return new Promise(function (resolve) {
    setTimeout(function () { resolve(clone(data)) }, ms === undefined ? 260 : ms)
  })
}

// 平台管理员看全部，医院管理员只看本院
function scopeRows(params) {
  const p = params || {}
  const role = p.role || 'admin'
  const hospital = p.hospital || ''
  if (role === 'hospital' && hospital) {
    return db.filter(function (row) { return row.hospital === hospital })
  }
  return db.slice()
}

function matchKeyword(row, keyword) {
  if (!keyword) return true
  const kw = keyword.toLowerCase()
  const fields = [row.name, row.licenseNo, row.hospital, row.dept, row.title, row.goodAt]
  for (let i = 0; i < fields.length; i++) {
    if (String(fields[i] || '').toLowerCase().indexOf(kw) !== -1) return true
  }
  return false
}

function parseTime(text) {
  if (!text) return 0
  const t = new Date(String(text).replace(/-/g, '/')).getTime()
  return isNaN(t) ? 0 : t
}

function nextId() {
  let max = 0
  for (let i = 0; i < db.length; i++) {
    if (db[i].id > max) max = db[i].id
  }
  return max + 1
}

function nowText() {
  const d = new Date()
  const pad = function (n) { return n < 10 ? '0' + n : String(n) }
  return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate()) +
    ' ' + pad(d.getHours()) + ':' + pad(d.getMinutes())
}

// ---------- 模拟接口 ----------

/** 概览统计 */
export function fetchDoctorStats(params) {
  const rows = scopeRows(params)
  const pending = rows.filter(function (r) { return r.auditStatus === 'pending' }).length
  const approved = rows.filter(function (r) { return r.auditStatus === 'approved' }).length
  const rejected = rows.filter(function (r) { return r.auditStatus === 'rejected' }).length
  const online = rows.filter(function (r) {
    return r.auditStatus === 'approved' && r.onlineStatus === 'online' && !r.blacklisted
  }).length
  const offline = approved - online
  const passRate = (approved + rejected) === 0
    ? '—'
    : ((approved / (approved + rejected)) * 100).toFixed(1) + '%'

  const threeDaysAgo = Date.now() - 3 * 24 * 60 * 60 * 1000
  let todayNew = 0
  let todayAppt = 0
  for (let i = 0; i < rows.length; i++) {
    if (rows[i].auditStatus === 'pending' && parseTime(rows[i].createTime) >= threeDaysAgo) todayNew++
    todayAppt += Number(rows[i].todayAppt || 0)
  }

  return delay({
    total: rows.length,
    pending: pending,
    approved: approved,
    rejected: rejected,
    online: online,
    offline: offline,
    passRate: passRate,
    todayNew: todayNew,
    todayAppt: todayAppt
  })
}

/** 分页查询 */
export function fetchDoctorPage(params) {
  const p = params || {}
  const page = Number(p.page) || 1
  const pageSize = Number(p.pageSize) || 10

  let rows = scopeRows(p).filter(function (row) {
    if (!matchKeyword(row, (p.keyword || '').trim())) return false
    if (p.dept && row.dept !== p.dept) return false
    if (p.title && row.title !== p.title) return false
    if (p.auditStatus && row.auditStatus !== p.auditStatus) return false
    if (p.onlineStatus && row.onlineStatus !== p.onlineStatus) return false
    return true
  })

  // 待审核的排前面，其余按创建时间倒序
  rows.sort(function (a, b) {
    if (a.auditStatus === 'pending' && b.auditStatus !== 'pending') return -1
    if (b.auditStatus === 'pending' && a.auditStatus !== 'pending') return 1
    return parseTime(b.createTime) - parseTime(a.createTime)
  })

  const total = rows.length
  const start = (page - 1) * pageSize
  return delay({ list: rows.slice(start, start + pageSize), total: total, page: page, pageSize: pageSize })
}

/** 新增 / 编辑 */
export function saveDoctor(payload) {
  const data = payload || {}
  const exist = db.find(function (row) { return row.id === data.id })

  if (exist) {
    exist.name = data.name
    exist.gender = data.gender
    exist.age = data.age
    exist.licenseNo = data.licenseNo
    exist.hospital = data.hospital
    exist.dept = data.dept
    exist.title = data.title
    exist.years = data.years
    exist.fee = data.fee
    exist.goodAt = data.goodAt
    exist.intro = data.intro
    return delay({ id: exist.id, created: false })
  }

  const row = {
    id: nextId(),
    name: data.name,
    gender: data.gender || '男',
    age: Number(data.age) || 30,
    licenseNo: data.licenseNo || '—',
    hospital: data.hospital,
    dept: data.dept,
    title: data.title,
    years: Number(data.years) || 0,
    fee: Number(data.fee) || 0,
    goodRate: 0,
    todayAppt: 0,
    goodAt: data.goodAt || '',
    intro: data.intro || '',
    auditStatus: 'pending',
    onlineStatus: 'offline',
    blacklisted: false,
    createTime: nowText(),
    auditTime: '',
    rejectReason: ''
  }
  db.unshift(row)
  return delay({ id: row.id, created: true })
}

/** 审核：approved 通过 / rejected 驳回 */
export function auditDoctor(id, auditStatus, rejectReason) {
  const row = db.find(function (item) { return item.id === id })
  if (!row) return Promise.reject(new Error('医生不存在'))
  row.auditStatus = auditStatus
  row.auditTime = nowText()
  row.rejectReason = auditStatus === 'rejected' ? (rejectReason || '') : ''
  if (auditStatus !== 'approved') row.onlineStatus = 'offline'
  return delay({ id: id, auditStatus: auditStatus })
}

/** 上线 / 下线 */
export function setDoctorOnline(id, onlineStatus) {
  const row = db.find(function (item) { return item.id === id })
  if (!row) return Promise.reject(new Error('医生不存在'))
  if (row.auditStatus !== 'approved') return Promise.reject(new Error('该医生尚未通过审核'))
  row.onlineStatus = onlineStatus
  return delay({ id: id, onlineStatus: onlineStatus })
}

/** 拉黑 / 解除拉黑 */
export function setDoctorBlacklist(id, blacklisted) {
  const row = db.find(function (item) { return item.id === id })
  if (!row) return Promise.reject(new Error('医生不存在'))
  row.blacklisted = !!blacklisted
  if (row.blacklisted) row.onlineStatus = 'offline'
  return delay({ id: id, blacklisted: row.blacklisted })
}

/** 删除 */
export function deleteDoctor(id) {
  const index = db.findIndex(function (item) { return item.id === id })
  if (index === -1) return Promise.reject(new Error('医生不存在'))
  db.splice(index, 1)
  return delay({ id: id })
}
