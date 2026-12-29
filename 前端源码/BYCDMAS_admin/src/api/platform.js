import http from '../utils/request'

export function fetchBlacklistPage(params) {
  return http.get('/platform/blacklist/page', { params })
}

export function fetchBlacklistStats() {
  return http.get('/platform/blacklist/stats')
}

export function addBlacklist(data) {
  return http.post('/platform/blacklist/add', data)
}

export function releaseBlacklist(id, reason) {
  return http.post('/platform/blacklist/' + id + '/release', null, { params: { reason } })
}

export function fetchViolationPage(params) {
  return http.get('/platform/blacklist/violations/page', { params })
}

export function fetchMonitorOverview(days, hospitalId) {
  const params = { days }
  if (hospitalId) params.hospitalId = hospitalId
  return http.get('/platform/monitor/overview', { params })
}

export function fetchConfigList(params) {
  return http.get('/platform/config/list', { params })
}

export function updateConfig(configKey, data) {
  return http.put('/platform/config/' + encodeURIComponent(configKey), data)
}

export function fetchDictTypes(keyword) {
  return http.get('/platform/dict/types', { params: { keyword } })
}

export function saveDictType(data) {
  if (data.id) {
    return http.put('/platform/dict/types/' + data.id, data)
  }
  return http.post('/platform/dict/types', data)
}

export function deleteDictType(id) {
  return http.delete('/platform/dict/types/' + id)
}

export function fetchDictItems(dictType) {
  return http.get('/platform/dict/items', { params: { dictType } })
}

export function saveDictItem(data) {
  if (data.id) {
    return http.put('/platform/dict/items/' + data.id, data)
  }
  return http.post('/platform/dict/items', data)
}

export function deleteDictItem(id) {
  return http.delete('/platform/dict/items/' + id)
}

export function fetchSmsTemplates() {
  return http.get('/platform/sms-template/list')
}

export function saveSmsTemplate(data) {
  return http.post('/platform/sms-template/save', data)
}
