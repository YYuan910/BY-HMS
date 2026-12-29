/**
 * 医生端工作台 · 接口层
 * ------------------------------------------------------------------
 * 页面只从这里取数据，不直接引用 mock，方便以后替换成真实请求。
 *
 * 当前：全部转发到 src/mock/doctorSelf.js 的模拟接口。
 * 后端联调时：注释掉下面的 re-export，打开文件末尾的真实请求写法，
 * 页面零改动（函数名、入参、返回结构与后端一致）。
 * ------------------------------------------------------------------
 */

export * from '../mock/doctorSelf.js'

// ===== 个人资料：已接真实后端，其余仍用 mock =====
import http from '../utils/request'

export function fetchMyProfile() {
  return http.get('/doctor/me/profile')
}

export function updateMyProfile(patch) {
  return http.put('/doctor/me/profile', patch)
}

export function submitMyAudit() {
  return http.post('/doctor/me/submit')
}

// ===== 工作台 / 排班 / 停诊：真实后端 =====
function pageParams(p) {
  const q = p || {}
  return {
    date: q.date,
    status: q.status,
    pageNum: q.pageNum || q.page || 1,
    pageSize: q.pageSize || q.size || 10
  }
}

export function fetchWorkbench(params) {
  return http.get('/appointment/doctor/workbench', { params: { date: params && params.date } })
}

export function fetchDoctorAppointments(params) {
  return http.get('/appointment/doctor/list', { params: pageParams(params) })
}

export function completeAppointment(id) {
  return http.post('/appointment/doctor/' + id + '/complete')
}

export function fetchMySchedules(params) {
  const q = params || {}
  return http.get('/doctor/self/schedules', {
    params: {
      startDate: q.startDate,
      endDate: q.endDate,
      status: q.status,
      pageNum: q.pageNum || 1,
      pageSize: q.pageSize || 100
    }
  })
}

export function fetchMyScheduleDetail(id) {
  return http.get('/doctor/self/schedules/' + id)
}

export function submitSchedules(items) {
  // 后端要求 { items: [...] }
  return http.post('/doctor/self/schedules', { items: items })
}

export function fetchStopApplies(params) {
  return http.get('/doctor/self/stop-applies', { params: pageParams(params) })
}

export function submitStopApply(param) {
  return http.post('/doctor/self/stop-applies', param)
}

export function fetchStopApplyDetail(id) {
  return http.get('/doctor/self/stop-applies/' + id)
}

export function cancelStopApply(id) {
  return http.put('/doctor/self/stop-applies/' + id + '/cancel')
}

export function fetchReplaceDoctors(scheduleId) {
  return http.get('/doctor/self/stop-applies/replace-doctors', { params: { scheduleId: scheduleId } })
}

/* ==================================================================
   接后端时的写法示例（当前被注释，不影响运行）

   import request from '../utils/request'

   // ---------- 工作台 ----------
   export const fetchWorkbench = (params) =>
     request.get('/appointment/doctor/workbench', { params })
   export const fetchDoctorAppointments = (params) =>
     request.get('/appointment/doctor/list', { params })
   export const completeAppointment = (id) =>
     request.post(`/appointment/doctor/${id}/complete`)

   // ---------- 我的排班 ----------
   export const fetchMySchedules = (params) =>
     request.get('/doctor/self/schedules', { params })
   export const fetchMyScheduleDetail = (id) =>
     request.get(`/doctor/self/schedules/${id}`)
   export const submitSchedules = (items) =>
     request.post('/doctor/self/schedules', { items })

   // ---------- 停诊与替诊 ----------
   export const submitStopApply = (param) =>
     request.post('/doctor/self/stop-applies', param)
   export const fetchStopApplies = (params) =>
     request.get('/doctor/self/stop-applies', { params })
   export const fetchStopApplyDetail = (id) =>
     request.get(`/doctor/self/stop-applies/${id}`)
   export const cancelStopApply = (id) =>
     request.put(`/doctor/self/stop-applies/${id}/cancel`)
   export const fetchReplaceDoctors = (scheduleId) =>
     request.get('/doctor/self/stop-applies/replace-doctors', { params: { scheduleId } })

   // ---------- 个人资料 ----------
   export const fetchMyProfile = () => request.get('/doctor/me/profile')
   export const updateMyProfile = (patch) => request.put('/doctor/me/profile', patch)
   export const submitMyAudit = () => request.post('/doctor/me/submit')

   注意：后端统一返回 { code, message, data }，分页数据在 data 里，
   结构为 { records, total, current, size, pages }；
   如果拦截器没有统一解包，在这里补 .then(res => res.data.data) 即可。
   ================================================================== */