/**
 * 统一请求封装
 * 后端网关地址：http://127.0.0.1:9527
 * 真机调试时把 BASE_URL 改成电脑的局域网 IP，例如 http://192.168.1.10:9527
 */
export const BASE_URL = 'http://127.0.0.1:9527'

// 错误提示节流：并发请求同时失败时只弹一次，避免刷屏
let lastToastAt = 0
function toastOnce(title) {
	const now = Date.now()
	if (now - lastToastAt < 3000) return
	lastToastAt = now
	uni.showToast({ title: title, icon: 'none' })
}

function getToken() {
	try {
		return uni.getStorageSync('satoken') || ''
	} catch (e) {
		return ''
	}
}

function toLogin() {
	uni.removeStorageSync('satoken')
	uni.removeStorageSync('account')
	uni.showToast({ title: '请先登录', icon: 'none' })
	setTimeout(function() {
		uni.navigateTo({ url: '/pages/login/login' })
	}, 500)
}

/**
 * @param {Object} options { url, method, data, auth }
 * 返回 Promise，resolve 的是 ResultData.data
 */
export function request(options) {
	const method = options.method || 'GET'
	const auth = options.auth !== false
	const header = { 'Content-Type': 'application/json' }
	const token = getToken()
	if (auth && token) {
		header.satoken = token
	}

	return new Promise(function(resolve, reject) {
		uni.request({
			url: BASE_URL + options.url,
			method: method,
			data: options.data || {},
			header: header,
			timeout: 15000,
			success: function(res) {
				const body = res.data || {}
				if (res.statusCode === 401 || body.code === '401') {
					toLogin()
					reject(body)
					return
				}
				if (body.code === '200') {
					resolve(body.data)
					return
				}
				toastOnce(body.message || '请求失败')
				reject(body)
			},
			fail: function(err) {
				const raw = (err && err.errMsg) || ''
				const title = raw.indexOf('timeout') >= 0
					? '请求超时，请稍后重试'
					: '网络异常，请检查后端服务'
				toastOnce(title)
				reject(err)
			}
		})
	})
}

export function isLogin() {
	return !!getToken()
}

export function saveLogin(data) {
	if (!data) return
	uni.setStorageSync('satoken', data.tokenValue)
	uni.setStorageSync('account', data.account || null)
}

export function clearLogin() {
	uni.removeStorageSync('satoken')
	uni.removeStorageSync('account')
}
