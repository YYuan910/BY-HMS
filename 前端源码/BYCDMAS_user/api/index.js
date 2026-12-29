import { request, BASE_URL } from '@/utils/request'

/** ===== 认证 ===== */
export const sendSms = (phone, scene) =>
	request({ url: '/auth/sms/send', method: 'POST', data: { phone, scene }, auth: false })

export const login = (phone, password) =>
	request({ url: '/auth/login', method: 'POST', data: { phone, password }, auth: false })

export const register = (phone, code, password) =>
	request({ url: '/auth/register', method: 'POST', data: { phone, code, password }, auth: false })

export const resetPassword = (phone, code, newPassword) =>
	request({ url: '/auth/password/reset', method: 'POST', data: { phone, code, newPassword }, auth: false })

export const logout = () => request({ url: '/auth/logout', method: 'POST' })

/** 当前登录账号资料（昵称、头像、手机号），个人中心和设置页刷新用 */
export const getAccount = () => request({ url: '/auth/account' })

/** 修改昵称 */
export const updateProfile = (nickname) =>
	request({ url: '/auth/profile', method: 'PUT', data: { nickname } })

/** ===== 医院 / 号源 ===== */
export const listHospitals = (keyword, pageNum, pageSize) =>
	request({
		url: '/hospital/query/hospitals?keyword=' + encodeURIComponent(keyword || '') +
			'&pageNum=' + (pageNum || 1) + '&pageSize=' + (pageSize || 20),
		auth: false
	})

export const listDepartments = (hospitalId) =>
	request({ url: '/hospital/query/hospitals/' + hospitalId + '/departments', auth: false })

export const listDoctorsByHospital = (hospitalId, deptId, keyword, pageNum, pageSize) => {
	let url = '/hospital/query/hospitals/' + hospitalId + '/doctors?pageNum=' +
		(pageNum || 1) + '&pageSize=' + (pageSize || 20)
	if (deptId) url += '&deptId=' + deptId
	if (keyword) url += '&keyword=' + encodeURIComponent(keyword)
	return request({ url: url, auth: false })
}

export const searchSchedules = (params) => {
	const p = []
	Object.keys(params || {}).forEach(function(k) {
		if (params[k] !== undefined && params[k] !== null && params[k] !== '') {
			p.push(k + '=' + encodeURIComponent(params[k]))
		}
	})
	return request({ url: '/hospital/query/schedules?' + p.join('&'), auth: false })
}

export const scheduleSlots = (scheduleId) =>
	request({ url: '/hospital/query/schedules/' + scheduleId + '/slots', auth: false })

/** ===== 医生 ===== */
export const searchDoctors = (params) =>
	request({ url: '/doctor/search', method: 'POST', data: params || {}, auth: false })

/** 医生主页：基本信息 */
export const getDoctor = (doctorId) =>
	request({ url: '/doctor/' + doctorId, auth: false })

/** 医生未来排班（按日期分组） */
export const doctorSchedules = (doctorId, startDate, endDate) => {
	let url = '/hospital/query/doctors/' + doctorId + '/schedules'
	const p = []
	if (startDate) p.push('startDate=' + startDate)
	if (endDate) p.push('endDate=' + endDate)
	if (p.length) url += '?' + p.join('&')
	return request({ url: url, auth: false })
}

/** 医生评价 */
export const doctorReviews = (doctorId, pageNum, pageSize) =>
	request({
		url: '/review/doctor/' + doctorId + '?pageNum=' + (pageNum || 1) + '&pageSize=' + (pageSize || 5)
	})

/** 医院评价 */
export const hospitalReviews = (hospitalId, pageNum, pageSize) =>
	request({
		url: '/review/hospital/' + hospitalId + '?pageNum=' + (pageNum || 1) + '&pageSize=' + (pageSize || 5)
	})

/** 评分汇总：doctorId 和 hospitalId 二选一 */
export const reviewSummary = (params) => {
	const p = []
	Object.keys(params || {}).forEach(function(k) {
		if (params[k] !== undefined && params[k] !== null && params[k] !== '') {
			p.push(k + '=' + encodeURIComponent(params[k]))
		}
	})
	return request({ url: '/review/summary?' + p.join('&') })
}

/** ===== 评价 ===== */
/** 评价上下文：能否评价、预约快照、标签、已有评价 */
export const reviewContext = (appointmentId) =>
	request({ url: '/review/context?appointmentId=' + appointmentId })

/** 提交评价 */
export const submitReview = (data) =>
	request({ url: '/review', method: 'POST', data })

/** 我的评价 */
export const myReviews = (pageNum, pageSize) =>
	request({ url: '/review/my?pageNum=' + (pageNum || 1) + '&pageSize=' + (pageSize || 10) })

/** ===== 预约 ===== */
export const createAppointment = (slotId, visitPersonId) =>
	request({ url: '/appointment', method: 'POST', data: { slotId, visitPersonId } })

export const myAppointments = (status, page, size) => {
	let url = '/appointment/list?page=' + (page || 1) + '&size=' + (size || 10)
	if (status) url += '&status=' + status
	return request({ url: url })
}

export const cancelAppointment = (id, reason) =>
	request({ url: '/appointment/' + id + '/cancel', method: 'POST', data: { reason: reason || '' } })

export const appointmentLogs = (id) =>
	request({ url: '/appointment/' + id + '/logs' })

/** 预约详情（含医院/医生/就诊人快照、取号密码、可操作标记） */
export const appointmentDetail = (id) =>
	request({ url: '/appointment/' + id })

/** 预约进度节点（时间轴） */
export const appointmentProgress = (id) =>
	request({ url: '/appointment/' + id + '/progress' })

/** 各状态预约数量统计 */
export const appointmentStat = () =>
	request({ url: '/appointment/stat' })

/** 当前账号的黑名单状态（是否被限制、解封时间、违约记录） */
export const getBlacklistStatus = () =>
	request({ url: '/appointment/blacklist' })

/** 取号：把预约从"待就诊"改成"已取号" */
export const checkinAppointment = (id) =>
	request({ url: '/appointment/' + id + '/checkin', method: 'POST' })

/** ===== 用户 / 就诊人 ===== */
export const getMyPatient = () => request({ url: '/user/patient' })

/** 个人中心聚合信息：实名 + 就诊人列表 + 默认就诊人 */
export const getProfile = () => request({ url: '/user/profile' })

export const verifyRealName = (realName, idCard) =>
	request({ url: '/user/patient/verify', method: 'POST', data: { realName, idCard } })

export const listVisitPersons = () => request({ url: '/user/persons' })

export const addVisitPerson = (data) =>
	request({ url: '/user/persons', method: 'POST', data: data })

export const updateVisitPerson = (id, data) =>
	request({ url: '/user/persons/' + id, method: 'PUT', data: data })

export const deleteVisitPerson = (id) =>
	request({ url: '/user/persons/' + id, method: 'DELETE' })

export const setDefaultVisitPerson = (id) =>
	request({ url: '/user/persons/' + id + '/default', method: 'PUT' })

/** ===== 文件上传 ===== */

/**
 * 上传图片或 PDF，成功后返回 { objectKey, url, contentType, size }
 * uni.uploadFile 和 uni.request 是两套接口，不能走 utils/request.js 的 request()，
 * 所以这里单独实现一遍 token 和错误处理。
 * @param {String} filePath 本地临时路径，来自 uni.chooseImage 的 tempFilePaths
 * @param {String} biz avatar / review / license / report / common
 * @param {String} visibility public 默认，隐私文件传 private
 */
export function uploadFile(filePath, biz, visibility) {
	return new Promise(function(resolve, reject) {
		uni.uploadFile({
			url: BASE_URL + '/file/upload?biz=' + (biz || 'common') +
				'&visibility=' + (visibility || 'public'),
			filePath: filePath,
			// 必须和 @RequestPart("file") 的名字一致，否则后端收不到文件
			name: 'file',
			header: { satoken: uni.getStorageSync('satoken') || '' },
			timeout: 30000,
			success: function(res) {
				let body = {}
				try {
					body = JSON.parse(res.data)
				} catch (e) {
					// 网关 401 时返回的可能不是 JSON，下面统一按登录失效处理
				}
				if (res.statusCode === 401 || body.code === '401') {
					uni.removeStorageSync('satoken')
					uni.showToast({ title: '请先登录', icon: 'none' })
					reject(body)
					return
				}
				if (body.code === '200') {
					resolve(body.data)
					return
				}
				uni.showToast({ title: body.message || '上传失败', icon: 'none' })
				reject(body)
			},
			fail: function(err) {
				uni.showToast({ title: '上传失败，请检查网络', icon: 'none' })
				reject(err)
			}
		})
	})
}

/**
 * 修改头像。先 uploadFile 拿到 url，再调这里保存。
 */
export const updateAvatar = (avatarUrl) =>
	request({ url: '/auth/avatar', method: 'PUT', data: { avatarUrl } })

/**
 * 删除已上传的文件
 */
export const deleteFile = (objectKey) =>
	request({ url: '/file?objectKey=' + encodeURIComponent(objectKey), method: 'DELETE' })

/**
 * 私有文件的临时地址，默认 15 分钟有效
 */
export const presignedUrl = (objectKey, expireSeconds) => {
	let url = '/file/presigned?objectKey=' + encodeURIComponent(objectKey)
	if (expireSeconds) url += '&expireSeconds=' + expireSeconds
	return request({ url: url })
}
