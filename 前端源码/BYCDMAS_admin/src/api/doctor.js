/**
 * 医生管理 - 接口层（对接真实后端）
 *
 * 页面只从这里取数据；后端字段与页面字段的差异在本文件内消化。
 */
import { reactive } from 'vue'
import http from '../utils/request'

export const HOSPITALS = reactive([])
export const DEPTS = reactive([])
export const TITLES = ['主任医师', '副主任医师', '主治医师', '住院医师']

const TITLE_CODE = { '主任医师': '1', '副主任医师': '2', '主治医师': '3', '住院医师': '4' }
const TITLE_NAME = { '1': '主任医师', '2': '副主任医师', '3': '主治医师', '4': '住院医师' }

const hospitalMap = {} // name -> id
const deptMap = {}     // name -> id

function fmt(value) {
  if (!value) return ''
  return String(value).replace('T', ' ').substring(0, 16)
}

function auditText(code) {
  if (code === 1) return 'approved'
  if (code === 2) return 'rejected'
  return 'pending'
}

function auditCode(text) {
  if (text === 'approved') return 1
  if (text === 'rejected') return 2
  return 0
}

function toRow(d) {
  return {
    id: d.id,
    accountId: d.accountId,
    name: d.doctorName,
    gender: d.gender === 1 ? '男' : d.gender === 2 ? '女' : '未知',
    age: '—',
    licenseNo: d.licenseNo || '—',
    hospital: d.hospitalName || hospitalNameOf(d.hospitalId),
    dept: d.deptName || deptNameOf(d.deptId),
    title: d.titleName || TITLE_NAME[d.titleCode] || '',
    years: '—',
    fee: d.regFeeCent ? d.regFeeCent / 100 : 0,
    goodRate: '—',
    todayAppt: 0,
    goodAt: d.specialty || '',
    intro: d.intro || '',
    auditStatus: auditText(d.auditStatus),
    onlineStatus: d.status === 1 ? 'online' : 'offline',
    blacklisted: false,
    createTime: fmt(d.createdAt),
    auditTime: '',
    rejectReason: d.auditRemark || ''
  }
}

function hospitalNameOf(id) {
  const keys = Object.keys(hospitalMap)
  for (let i = 0; i < keys.length; i++) {
    if (hospitalMap[keys[i]] === id) return keys[i]
  }
  return id ? '医院#' + id : ''
}

function deptNameOf(id) {
  const keys = Object.keys(deptMap)
  for (let i = 0; i < keys.length; i++) {
    if (deptMap[keys[i]] === id) return keys[i]
  }
  return id ? '科室#' + id : ''
}

/* ==================== 字典 ==================== */

function parseId(value) {
  if (value === null || value === undefined) return undefined
  if (typeof value === 'number') return value
  const m = String(value).match(/#(\d+)$/)
  if (m) return Number(m[1])
  if (/^\d+$/.test(String(value))) return Number(value)
  return undefined
}

async function loadHospitals() {
  try {
    const res = await http.get('/hospital/query/hospitals', { params: { pageNum: 1, pageSize: 50 } })
    const records = (res && res.records) || []
    const role = localStorage.getItem('adminRole')
    if (role === 'hospital') {
      // 医院管理员：只加载本院科室（/hospital/manage/departments 按网关医院ID过滤）
      records.forEach(function (h) {
        if (!hospitalMap[h.name]) {
          hospitalMap[h.name] = h.id
          HOSPITALS.push(h.name)
        }
      })
      try {
        const deptRes = await http.get('/hospital/manage/departments', { params: { pageNum: 1, pageSize: 100 } })
        ;((deptRes && deptRes.records) || []).forEach(function (d) {
          if (d.deptName && !deptMap[d.deptName]) {
            deptMap[d.deptName] = d.id
            DEPTS.push(d.deptName)
          }
        })
      } catch (e) {}
      return
    }
    const tasks = []
    records.forEach(function (h) {
      if (!hospitalMap[h.name]) {
        hospitalMap[h.name] = h.id
        HOSPITALS.push(h.name)
      }
      if (tasks.length < 20) tasks.push(loadDepartments(h.id))
    })
    await Promise.all(tasks)
  } catch (e) {
    // 请求层已提示
  }
}

async function loadDepartments(hospitalId) {
  try {
    const list = await http.get('/hospital/query/hospitals/' + hospitalId + '/departments')
    const walk = function (arr) {
      (arr || []).forEach(function (d) {
        if (!deptMap[d.deptName]) {
          deptMap[d.deptName] = d.id
          DEPTS.push(d.deptName)
        }
        if (d.children && d.children.length) walk(d.children)
      })
    }
    walk(list)
  } catch (e) {
    // 忽略
  }
}

loadHospitals()

/* ==================== 医生 ==================== */

export async function fetchDoctorStats(params) {
  const res = await fetchDoctorPage({ page: 1, pageSize: 50, role: params && params.role })
  const rows = res.list || []
  const pending = rows.filter(function (r) { return r.auditStatus === 'pending' }).length
  const approved = rows.filter(function (r) { return r.auditStatus === 'approved' }).length
  const rejected = rows.filter(function (r) { return r.auditStatus === 'rejected' }).length
  const online = rows.filter(function (r) { return r.auditStatus === 'approved' && r.onlineStatus === 'online' }).length
  return {
    total: res.total || rows.length,
    pending: pending,
    approved: approved,
    rejected: rejected,
    online: online,
    offline: approved - online,
    passRate: (approved + rejected) === 0 ? '—' : ((approved / (approved + rejected)) * 100).toFixed(1) + '%',
    todayNew: 0,
    todayAppt: 0
  }
}

export async function fetchDoctorPage(params) {
  const p = params || {}
  const body = {
    keyword: p.keyword || undefined,
    hospitalId: p.hospital ? hospitalMap[p.hospital] : undefined,
    deptId: p.dept ? deptMap[p.dept] : undefined,
    titleCode: p.title ? TITLE_CODE[p.title] : undefined,
    auditStatus: p.auditStatus ? auditCode(p.auditStatus) : undefined,
    status: p.onlineStatus ? (p.onlineStatus === 'online' ? 1 : 0) : undefined,
    pageNum: p.page || 1,
    pageSize: p.pageSize || 10
  }
  const res = await http.post('/doctor/manage/search', body)
  return {
    list: ((res && res.records) || []).map(toRow),
    total: (res && res.total) || 0,
    page: (res && res.current) || 1,
    pageSize: (res && res.size) || 10
  }
}

export async function saveDoctor(payload) {
  const p = payload || {}
  const role = localStorage.getItem('adminRole') || ''
  const body = {
    doctorCode: p.doctorCode || ('D' + String(Date.now()).slice(-8)),
    doctorName: p.name,
    gender: p.gender === '男' ? 1 : p.gender === '女' ? 2 : 0,
    titleCode: TITLE_CODE[p.title],
    // 医院管理员：后端会用网关写入的医院ID强制覆盖，这里不传避免解析失败
    hospitalId: role === 'hospital' ? undefined : (hospitalMap[p.hospital] || parseId(p.hospital)),
    deptId: deptMap[p.dept] || parseId(p.dept),
    specialty: p.goodAt,
    intro: p.intro,
    licenseNo: p.licenseNo === '—' ? null : p.licenseNo,
    regFeeCent: Math.round(Number(p.fee || 0) * 100)
  }
  if (role !== 'hospital' && !body.hospitalId) throw new Error('请选择所属医院')
  if (!body.deptId) throw new Error('请选择科室')
  if (!body.titleCode) throw new Error('请选择职称')

  if (p.id) {
    // 编辑时如改了手机号，同步修改登录账号手机号
    if (p.accountId && p.phone && p.phone !== p.origPhone) {
      await http.put('/auth/admin/accounts/' + p.accountId + '/phone', null, {
        params: { phone: p.phone }
      })
    }
    await http.put('/doctor/' + p.id, body)
    return { id: p.id, created: false }
  }

  // 新增医生：先创建医生端登录账号（手机号 + 由管理员设置初始密码），再建档案并绑定
  if (!p.phone || !/^1[3-9]\d{9}$/.test(p.phone)) {
    throw new Error('请填写正确的 11 位手机号')
  }
  if (typeof p.initialPassword !== 'string' || p.initialPassword.length < 8 || p.initialPassword.length > 20) {
    throw new Error('请设置 8-20 位初始密码')
  }
  const accountId = await http.post('/auth/admin/accounts', {
    phone: p.phone,
    password: p.initialPassword,
    nickname: p.name
  })
  body.accountId = accountId
  const id = await http.post('/doctor', body)
  return { id: id, created: true, accountId: accountId }
}

export async function auditDoctor(id, auditStatus, rejectReason) {
  return http.put('/doctor/' + id + '/audit', {
    auditStatus: auditCode(auditStatus),
    auditRemark: rejectReason || null
  })
}

export async function setDoctorOnline(id, onlineStatus) {
  return http.put('/doctor/' + id + '/status', {
    status: onlineStatus === 'online' ? 1 : 0
  })
}

export async function setDoctorBlacklist() {
  return Promise.reject(new Error('后端暂未提供医生黑名单接口'))
}

export async function deleteDoctor(id) {
  return http.delete('/doctor/' + id)
}
