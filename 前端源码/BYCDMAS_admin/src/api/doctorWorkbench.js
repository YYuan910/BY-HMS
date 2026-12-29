/**
 * 医生工作台 · 接口层
 * ------------------------------------------------------------------
 * 页面只从这里取数据，不直接引用 mock。
 *
 * 【接后端时改这里，页面零改动】
 *   1. 删除 src/mock 目录
 *   2. 把下面第一行 export * 注释掉
 *   3. 打开文件末尾的真实请求写法，按后端实际路径调整
 * ------------------------------------------------------------------
 */

export * from '../mock/doctorWorkbench.js'

/* ==================================================================
   接后端时的写法示例（当前被注释掉，不影响运行）

   import http from './http'   // 你项目里的 axios 实例

   export const fetchWorkbench = () => http.get('/doctor/workbench')
   export const fetchAppointmentDetail = (id) => http.get(`/doctor/appointments/${id}`)
   export const takeAppointment = (id) => http.post(`/doctor/appointments/${id}/take`)
   export const fetchSchedule = (month) => http.get('/doctor/schedule', { params: { month } })
   export const fetchPatientStats = () => http.get('/doctor/patient-stats')
   export const fetchPatients = (keyword) => http.get('/doctor/patients', { params: { keyword } })
   export const fetchPatientRecords = (patientId) => http.get(`/doctor/patients/${patientId}/records`)
   export const fetchIncome = () => http.get('/doctor/income')
   export const fetchProfile = () => http.get('/doctor/profile')
   export const saveProfile = (patch) => http.put('/doctor/profile', patch)

   注意：mock 里的函数返回的是「数据本身」，真实接口通常返回 { code, data }，
   如果两边结构不一致，在 http 拦截器里统一 return response.data.data 即可。
   ================================================================== */
