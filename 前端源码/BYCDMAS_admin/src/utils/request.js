import axios from 'axios'
import { ElMessage } from 'element-plus'

/**
 * 统一请求封装
 * 开发环境走 vite proxy：/api -> http://127.0.0.1:9527
 * 请求头使用网关约定的 satoken
 */
const http = axios.create({ baseURL: '/api', timeout: 30000 })

/** 错误提示节流，避免并发失败刷屏 */
let lastToastAt = 0
function toast(message) {
  const now = Date.now()
  if (now - lastToastAt < 2000) return
  lastToastAt = now
  ElMessage.error(message)
}

http.interceptors.request.use(function (config) {
  const token = localStorage.getItem('adminToken')
  if (token) {
    config.headers['satoken'] = token
  }
  return config
})

http.interceptors.response.use(
  function (res) {
    const body = res.data || {}
    if (body.code === '401' || res.status === 401) {
      localStorage.removeItem('adminToken')
      localStorage.removeItem('adminRole')
      location.hash = '#/login'
      return Promise.reject(body)
    }
    if (String(body.code) === '200') {
      return body.data
    }
    if (res.config && res.config.silent) {
      return Promise.reject(body)
    }
    toast(body.message || '请求失败')
    return Promise.reject(body)
  },
  async function (err) {
    const status = err && err.response && err.response.status
    if (status === 401) {
      localStorage.removeItem('adminToken')
      localStorage.removeItem('adminRole')
      location.hash = '#/login'
      return Promise.reject(err)
    }

    // 首次请求网关慢/超时：自动重试一次，第二次通常已预热
    const cfg = err && err.config
    const isTimeout = err && (err.code === 'ECONNABORTED' || /timeout/i.test(err.message || ''))
    const is503 = status === 503
    if (cfg && !cfg.__retried && (isTimeout || is503 || !err.response)) {
      cfg.__retried = true
      await new Promise(function (resolve) { setTimeout(resolve, 500) })
      return http(cfg)
    }

    if (cfg && cfg.silent) {
      return Promise.reject(err)
    }
    const message = (err && err.response && err.response.data && err.response.data.message) ||
      (err && err.message) || '网络错误'
    toast(message)
    return Promise.reject(err)
  }
)

export default http
