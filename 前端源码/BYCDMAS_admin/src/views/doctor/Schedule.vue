<template>
  <div class="sch-page">

    <!-- 查询条件：对应 DoctorScheduleQueryParam -->
    <section class="panel filter-panel">
      <el-form :inline="true" @submit.prevent>
        <el-form-item label="日期区间">
          <el-date-picker
            v-model="range"
            type="daterange"
            value-format="YYYY-MM-DD"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            :clearable="false"
            style="width: 260px"
          />
        </el-form-item>
        <el-form-item label="排班状态">
          <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 140px">
            <el-option v-for="(item, code) in SCHEDULE_STATUS" :key="code" :label="item.name" :value="Number(code)" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="loading" @click="loadSchedules">查询</el-button>
          <el-button @click="resetQuery">重置</el-button>
          <el-button type="success" @click="openSubmit">提交排班计划</el-button>
        </el-form-item>
      </el-form>
      <div class="filter-tip">
        最多提前 {{ CONTRACT.maxAdvanceDays }} 天排班；单次最多提交 {{ CONTRACT.maxBatch }} 条；
        单条号源 1 - {{ CONTRACT.maxQuota }}；日期已过的排班会自动变成「已过期」。
      </div>
    </section>

    <!-- 概览 -->
    <section class="stat-grid">
      <article class="stat-card" v-for="item in statCards" :key="item.label">
        <p class="stat-label">{{ item.label }}</p>
        <p class="stat-value" :style="{ color: item.color }">{{ item.value }}</p>
        <p class="stat-foot">{{ item.foot }}</p>
      </article>
    </section>

    <!-- 按日期分组的排班 -->
    <section class="panel" v-loading="loading">
      <div class="panel-head">
        <span class="panel-title">我的排班（{{ days.length }} 天 / {{ flatSchedules.length }} 条）</span>
        <span class="panel-sub">号源剩余 = 总号源 - 已约</span>
      </div>

      <div v-if="days.length === 0 && !loading" class="empty-box">
        <el-empty description="该区间还没有排班，点击「提交排班计划」开始排班" :image-size="80" />
      </div>

      <div class="day-block" v-for="day in days" :key="day.date">
        <div class="day-head">
          <span class="day-date">{{ day.date }}</span>
          <span class="day-week">{{ day.weekday }}</span>
          <el-tag v-if="isToday(day.date)" type="success" size="small" effect="plain">今天</el-tag>
        </div>

        <div class="day-cols">
          <div class="period-col">
            <div class="period-head">上午</div>
            <div v-for="item in day.schedules.filter(function(x){ return x.period === 1 })" :key="item.id" class="period-cards">
                        <div class="sch-card">
                          <div class="sch-main">
                            <div class="sch-row1">
                              <span class="sch-period">{{ item.periodName }}</span>
                              <el-tag :type="scheduleTagType(item.status)" size="small">{{ item.statusName }}</el-tag>
                              <el-tag v-if="item.source === 1" size="small" effect="plain" type="info">医生提交</el-tag>
                              <el-tag v-if="item.source === 2" size="small" effect="plain" type="info">医院导入</el-tag>
                              <el-tag v-if="item.source === 3" size="small" effect="plain" type="info">医院代排</el-tag>
                            </div>
                            <div class="sch-row2">
                              <span>号源 {{ item.bookedCount }} / {{ item.totalQuota }}</span>
                              <span>剩余 <b :class="{ danger: item.remainCount === 0 }">{{ item.remainCount }}</b></span>
                              <span>挂号费 ¥{{ centToYuan(item.regFeeCent) }}</span>
                              <span>{{ item.deptName || deptNameResolved(item.deptId) }}</span>
                            </div>
                            <div class="sch-row3" v-if="item.status === 4 && item.auditRemark">
                              <span class="remark-label">驳回原因：</span>{{ item.auditRemark }}
                            </div>
                          </div>
              
                          <div class="sch-side">
                            <el-button link type="primary" size="small" @click="openDetail(item)">详情</el-button>
                            <el-button
                              v-if="item.canResubmit"
                              link
                              type="warning"
                              size="small"
                              @click="openResubmit(item)"
                            >修改重提</el-button>
                            <el-button
                              v-if="item.canStop"
                              link
                              type="danger"
                              size="small"
                              @click="goStopApply(item)"
                            >申请停诊</el-button>
                          </div>
                        </div>
            </div>
            <div class="period-empty" v-if="day.schedules.filter(function(x){ return x.period === 1 }).length === 0">上午暂无排班</div>
          </div>

          <div class="period-col">
            <div class="period-head">下午</div>
            <div v-for="item in day.schedules.filter(function(x){ return x.period === 2 })" :key="item.id" class="period-cards">
                        <div class="sch-card">
                          <div class="sch-main">
                            <div class="sch-row1">
                              <span class="sch-period">{{ item.periodName }}</span>
                              <el-tag :type="scheduleTagType(item.status)" size="small">{{ item.statusName }}</el-tag>
                              <el-tag v-if="item.source === 1" size="small" effect="plain" type="info">医生提交</el-tag>
                              <el-tag v-if="item.source === 2" size="small" effect="plain" type="info">医院导入</el-tag>
                              <el-tag v-if="item.source === 3" size="small" effect="plain" type="info">医院代排</el-tag>
                            </div>
                            <div class="sch-row2">
                              <span>号源 {{ item.bookedCount }} / {{ item.totalQuota }}</span>
                              <span>剩余 <b :class="{ danger: item.remainCount === 0 }">{{ item.remainCount }}</b></span>
                              <span>挂号费 ¥{{ centToYuan(item.regFeeCent) }}</span>
                              <span>{{ item.deptName || deptNameResolved(item.deptId) }}</span>
                            </div>
                            <div class="sch-row3" v-if="item.status === 4 && item.auditRemark">
                              <span class="remark-label">驳回原因：</span>{{ item.auditRemark }}
                            </div>
                          </div>
              
                          <div class="sch-side">
                            <el-button link type="primary" size="small" @click="openDetail(item)">详情</el-button>
                            <el-button
                              v-if="item.canResubmit"
                              link
                              type="warning"
                              size="small"
                              @click="openResubmit(item)"
                            >修改重提</el-button>
                            <el-button
                              v-if="item.canStop"
                              link
                              type="danger"
                              size="small"
                              @click="goStopApply(item)"
                            >申请停诊</el-button>
                          </div>
                        </div>
            </div>
            <div class="period-empty" v-if="day.schedules.filter(function(x){ return x.period === 2 }).length === 0">下午暂无排班</div>
          </div>
        </div>
      </div>
    </section>

    <!-- 提交排班计划：POST /doctor/self/schedules -->
    <el-dialog v-model="submitVisible" title="提交排班计划" width="820px" top="6vh">
      <el-alert
        type="info"
        :closable="false"
        show-icon
        title="号源规则"
        description="科室固定为本人所属科室；同一天同一时段只能有一条排班；当日号源合计不能超过档案里配置的每日上限。"
        style="margin-bottom: 14px"
      />

      <el-form label-width="86px">
        <el-form-item label="快速生成">
          <el-date-picker
            v-model="quickForm.startDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="开始日期"
            style="width: 160px"
          />
          <span class="range-sep">至</span>
          <el-date-picker
            v-model="quickForm.endDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="结束日期"
            style="width: 160px"
          />
          <el-checkbox-group v-model="quickForm.periods" style="margin-left: 12px">
            <el-checkbox :value="1">上午</el-checkbox>
            <el-checkbox :value="2">下午</el-checkbox>
          </el-checkbox-group>
          <el-button plain size="small" style="margin-left: 10px" @click="generateRows">生成</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="submitRows" size="small" max-height="340" v-if="submitRows.length">
        <el-table-column label="#" width="46">
          <template #default="{ $index }">{{ $index + 1 }}</template>
        </el-table-column>
        <el-table-column label="出诊日期" width="160">
          <template #default="{ row }">
            <el-date-picker
              v-model="row.workDate"
              type="date"
              value-format="YYYY-MM-DD"
              size="small"
              style="width: 140px"
            />
          </template>
        </el-table-column>
        <el-table-column label="时段" width="100">
          <template #default="{ row }">
            <el-select v-model="row.period" size="small">
              <el-option label="上午" :value="1" />
              <el-option label="下午" :value="2" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="号源数" width="120">
          <template #default="{ row }">
            <el-input-number v-model="row.totalQuota" :min="1" :max="CONTRACT.maxQuota" size="small" controls-position="right" style="width: 100px" />
          </template>
        </el-table-column>
        <el-table-column label="挂号费(元)" width="130">
          <template #default="{ row }">
            <el-input-number v-model="row.feeYuan" :min="0" :max="10000" :step="5" size="small" controls-position="right" style="width: 110px" />
          </template>
        </el-table-column>
        <el-table-column label="备注" min-width="150">
          <template #default="{ row }">
            <el-input v-model="row.remark" size="small" maxlength="255" placeholder="选填" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="70" align="center">
          <template #default="{ $index }">
            <el-button link type="danger" size="small" @click="submitRows.splice($index, 1)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="先设置日期区间并生成，或手动添加" :image-size="60" />
        </template>
      </el-table>

      <el-empty v-else description="还没有待提交的排班，先用上方「快速生成」" :image-size="70" />

      <div class="submit-foot">
        <span class="submit-count">
          共 {{ submitRows.length }} 条，合计号源 {{ totalQuotaOfRows }} 个
          <span v-if="dailyLimit > 0" class="submit-limit">（每日上限 {{ dailyLimit }}）</span>
        </span>
        <el-button plain size="small" @click="addRow">手动添加一行</el-button>
      </div>

      <template #footer>
        <el-button @click="submitVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" :disabled="submitRows.length === 0" @click="doSubmit">
          提交 {{ submitRows.length }} 条
        </el-button>
      </template>
    </el-dialog>

    <!-- 提交结果：允许部分成功 -->
    <el-dialog v-model="resultVisible" title="提交结果" width="560px">
      <el-result
        :icon="result.failCount > 0 ? 'warning' : 'success'"
        :title="result.failCount > 0 ? '部分提交成功' : '提交成功'"
        :sub-title="'共 ' + result.total + ' 条，成功 ' + result.successCount + ' 条，失败 ' + result.failCount + ' 条'"
      />
      <el-table :data="result.errors" size="small" v-if="result.errors && result.errors.length">
        <el-table-column prop="index" label="序号" width="66" />
        <el-table-column prop="workDate" label="日期" width="110" />
        <el-table-column label="时段" width="70">
          <template #default="{ row }">{{ row.period === 1 ? '上午' : '下午' }}</template>
        </el-table-column>
        <el-table-column prop="message" label="失败原因" />
      </el-table>
      <template #footer>
        <el-button type="primary" @click="resultVisible = false">知道了</el-button>
      </template>
    </el-dialog>

    <!-- 排班详情：GET /doctor/self/schedules/{id} -->
    <el-dialog v-model="detailVisible" title="排班详情" width="620px">
      <el-descriptions :column="2" border v-if="detail">
        <el-descriptions-item label="出诊日期">{{ detail.workDate }} {{ detail.periodName }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="scheduleTagType(detail.status)" size="small">{{ detail.statusName }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="科室">{{ detail.deptName || deptNameResolved(detail.deptId) }}</el-descriptions-item>
        <el-descriptions-item label="挂号费">¥{{ centToYuan(detail.regFeeCent) }}</el-descriptions-item>
        <el-descriptions-item label="总号源">{{ detail.totalQuota }}</el-descriptions-item>
        <el-descriptions-item label="已约 / 剩余">{{ detail.bookedCount }} / {{ detail.remainCount }}</el-descriptions-item>
        <el-descriptions-item label="来源">{{ sourceName(detail.source) }}</el-descriptions-item>
        <el-descriptions-item label="提交时间">{{ detail.createdAt || '—' }}</el-descriptions-item>
        <el-descriptions-item label="审核意见" :span="2" v-if="detail.auditRemark">
          {{ detail.auditRemark }}
        </el-descriptions-item>
        <el-descriptions-item label="备注" :span="2" v-if="detail.remark">{{ detail.remark }}</el-descriptions-item>
      </el-descriptions>

      <div class="slot-block" v-if="detail && detail.slots && detail.slots.length">
        <p class="slot-title">时段号源（放号后由医院生成）</p>
        <div class="slot-grid">
          <div class="slot-item" v-for="s in detail.slots" :key="s.id" :class="{ disabled: !s.available }">
            <span class="slot-time">{{ s.timeRange }}</span>
            <span class="slot-num">{{ s.usedCount }} / {{ s.quota }}</span>
          </div>
        </div>
      </div>
      <el-alert
        v-else-if="detail && detail.status !== 1"
        type="info"
        :closable="false"
        title="尚未放号，医院复核通过后才会生成具体时段"
        style="margin-top: 14px"
      />

      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../../utils/request'
import {
  fetchMySchedules,
  fetchMyScheduleDetail,
  submitSchedules,
  fetchMyProfile,
  SCHEDULE_STATUS,
  CONTRACT,
  deptName,
  centToYuan,
  formatDate
} from '../../api/doctorSelf.js'

const appRouter = useRouter()

const loading = ref(false)
const days = ref([])
const range = ref([formatDate(new Date()), formatDate(addDays(new Date(), 30))])
const query = reactive({ status: '' })
const profile = ref({})

const submitVisible = ref(false)
const submitting = ref(false)
const submitRows = ref([])
const quickForm = reactive({
  startDate: formatDate(addDays(new Date(), 1)),
  endDate: formatDate(addDays(new Date(), 7)),
  periods: [1]
})

const resultVisible = ref(false)
const result = reactive({ total: 0, successCount: 0, failCount: 0, errors: [] })

const detailVisible = ref(false)
const detail = ref(null)

const dailyLimit = computed(function () {
  return Number(profile.value.maxDailyLimit) || 0
})

const flatSchedules = computed(function () {
  const list = []
  days.value.forEach(function (day) {
    (day.schedules || []).forEach(function (item) { list.push(item) })
  })
  return list
})

const statCards = computed(function () {
  const all = flatSchedules.value
  const booked = all.reduce(function (sum, item) { return sum + (item.bookedCount || 0) }, 0)
  const quota = all.reduce(function (sum, item) { return sum + (item.totalQuota || 0) }, 0)
  return [
    { label: '排班条数', value: all.length, foot: '当前查询区间', color: '#1f2937' },
    { label: '待复核', value: all.filter(function (i) { return i.status === 0 }).length, foot: '等待医院审批', color: '#f59e0b' },
    { label: '已放号', value: all.filter(function (i) { return i.status === 1 }).length, foot: '患者可预约', color: '#16a34a' },
    { label: '已约 / 总号源', value: booked + ' / ' + quota, foot: '号源使用情况', color: '#3b82f6' }
  ]
})

const totalQuotaOfRows = computed(function () {
  return submitRows.value.reduce(function (sum, row) { return sum + (Number(row.totalQuota) || 0) }, 0)
})

function addDays(date, days) {
  const d = new Date(date.getTime())
  d.setDate(d.getDate() + days)
  return d
}

function isToday(date) {
  return date === formatDate(new Date())
}

function scheduleTagType(status) {
  if (status === 1) return 'success'
  if (status === 0) return 'warning'
  if (status === 4) return 'danger'
  return 'info'
}

function sourceName(source) {
  if (source === 1) return '医生提交'
  if (source === 2) return '医院导入'
  if (source === 3) return '医院代排'
  return '—'
}

const deptNameMap = ref({})

function deptNameResolved(id) {
  return deptNameMap.value[id] || deptName(id)
}

async function loadDeptNames() {
  try {
    const profile = await fetchMyProfile()
    if (!profile || !profile.hospitalId) return
    const list = await http.get('/hospital/query/hospitals/' + profile.hospitalId + '/departments')
    const map = {}
    const walk = function (arr) {
      (arr || []).forEach(function (d) {
        map[d.id] = d.deptName
        if (d.children && d.children.length) walk(d.children)
      })
    }
    walk(list)
    deptNameMap.value = map
  } catch (e) {
    // 忽略
  }
}

function loadSchedules() {
  loading.value = true
  const params = { startDate: range.value[0], endDate: range.value[1] }
  if (query.status !== '' && query.status !== null) params.status = query.status
  fetchMySchedules(params).then(function (list) {
    days.value = list || []
  }).catch(function (err) {
    ElMessage.error(err.message || '排班加载失败')
  }).finally(function () {
    loading.value = false
  })
}

function resetQuery() {
  range.value = [formatDate(new Date()), formatDate(addDays(new Date(), 30))]
  query.status = ''
  loadSchedules()
}

/* ---------- 提交排班 ---------- */

function openSubmit() {
  submitRows.value = []
  submitVisible.value = true
}

function generateRows() {
  const start = quickForm.startDate
  const end = quickForm.endDate
  if (!start || !end) {
    ElMessage.warning('请选择生成区间')
    return
  }
  if (start > end) {
    ElMessage.warning('开始日期不能晚于结束日期')
    return
  }
  if (quickForm.periods.length === 0) {
    ElMessage.warning('请至少选择一个时段')
    return
  }

  const rows = []
  let cursor = new Date(start.replace(/-/g, '/'))
  const endDate = new Date(end.replace(/-/g, '/'))
  let guard = 0
  while (cursor <= endDate && guard < 60) {
    const date = formatDate(cursor)
    quickForm.periods.forEach(function (period) {
      rows.push(blankRow(date, period))
    })
    cursor = addDays(cursor, 1)
    guard = guard + 1
  }

  if (rows.length > CONTRACT.maxBatch) {
    ElMessage.warning('单次最多提交 ' + CONTRACT.maxBatch + ' 条，已截取前 ' + CONTRACT.maxBatch + ' 条')
    submitRows.value = rows.slice(0, CONTRACT.maxBatch)
    return
  }
  submitRows.value = rows
  ElMessage.success('已生成 ' + rows.length + ' 条待提交排班')
}

function blankRow(workDate, period) {
  return {
    workDate: workDate,
    period: period,
    deptId: profile.value.deptId,
    totalQuota: period === 1 ? 20 : 15,
    feeYuan: Number(((profile.value.regFeeCent || 0) / 100).toFixed(0)),
    remark: ''
  }
}

function addRow() {
  if (submitRows.value.length >= CONTRACT.maxBatch) {
    ElMessage.warning('单次最多提交 ' + CONTRACT.maxBatch + ' 条')
    return
  }
  submitRows.value.push(blankRow(formatDate(addDays(new Date(), 1)), 1))
}

function doSubmit() {
  if (submitRows.value.length === 0) return
  const items = submitRows.value.map(function (row) {
    return {
      workDate: row.workDate,
      period: Number(row.period),
      deptId: Number(row.deptId) || profile.value.deptId,
      totalQuota: Number(row.totalQuota),
      regFeeCent: Math.round((Number(row.feeYuan) || 0) * 100),
      remark: row.remark || ''
    }
  })

  submitting.value = true
  submitSchedules(items).then(function (res) {
    result.total = res.total
    result.successCount = res.successCount
    result.failCount = res.failCount
    result.errors = res.errors || []
    submitVisible.value = false
    resultVisible.value = true
    loadSchedules()
  }).catch(function (err) {
    ElMessage.error(err.message || '提交失败')
  }).finally(function () {
    submitting.value = false
  })
}

/* ---------- 详情 / 重提 / 停诊 ---------- */

function openDetail(item) {
  fetchMyScheduleDetail(item.id).then(function (data) {
    detail.value = data
    detailVisible.value = true
  }).catch(function (err) {
    ElMessage.error(err.message || '详情加载失败')
  })
}

/** 被驳回的排班：把原值带回提交弹窗，提交后状态回到待复核 */
function openResubmit(item) {
  submitRows.value = [{
    workDate: item.workDate,
    period: item.period,
    deptId: item.deptId,
    totalQuota: item.totalQuota,
    feeYuan: Number(((item.regFeeCent || 0) / 100).toFixed(0)),
    remark: item.remark || ''
  }]
  submitVisible.value = true
  ElMessage.info('已带回被驳回的排班，修改后提交会重新进入待复核')
}

function goStopApply(item) {
  appRouter.push({ path: '/doctor/stop-apply', query: { scheduleId: String(item.id) } })
}

onMounted(function () {
  loadDeptNames()
  fetchMyProfile().then(function (data) {
    profile.value = data || {}
  }).catch(function () {})
  loadSchedules()
})
</script>

<style scoped>
.sch-page { padding-bottom: 8px; }

.panel {
  background: #fff; border-radius: 10px; padding: 16px;
  margin-bottom: 16px; box-shadow: 0 2px 8px rgba(0, 0, 0, .05);
}
.panel-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.panel-title { font-size: 15px; font-weight: bold; color: #1f2937; }
.panel-sub { font-size: 12px; color: #9ca3af; }

.filter-panel .filter-tip {
  font-size: 12px; color: #9ca3af; line-height: 1.8;
  background: #f9fafb; border-radius: 8px; padding: 8px 12px;
}

/* 概览 */
.stat-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 14px; margin-bottom: 16px; }
.stat-card {
  background: #fff; border-radius: 10px; padding: 14px 18px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, .05);
}
.stat-label { font-size: 13px; color: #6b7280; }
.stat-value { font-size: 24px; font-weight: bold; margin-top: 6px; }
.stat-foot { font-size: 12px; color: #9ca3af; margin-top: 2px; }

/* 日期分组 */
.day-block { margin-bottom: 18px; }
.day-head { display: flex; align-items: center; gap: 10px; margin-bottom: 10px; }
.day-date { font-size: 14px; font-weight: bold; color: #1f2937; }
.day-week { font-size: 12px; color: #6b7280; }

.day-cols { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; }
.period-col { min-width: 0; }
.period-head {
  font-size: 14px; font-weight: 600; color: #1f2937; margin-bottom: 8px;
  padding-left: 10px; border-left: 3px solid #22c55e;
}
.period-cards + .period-cards { margin-top: 10px; }
.period-empty {
  color: #9ca3af; font-size: 13px; padding: 18px; text-align: center;
  border: 1px dashed #e5e7eb; border-radius: 10px; background: #fafafa;
}
.sch-card {
  border: 1px solid #eef2f0; border-radius: 10px; padding: 14px;
  display: flex; justify-content: space-between; gap: 10px;
  transition: all .2s; background: #fff;
}
.sch-card:hover { border-color: #bbf7d0; box-shadow: 0 4px 12px rgba(34, 197, 94, .1); }
.sch-main { flex: 1; min-width: 0; }
.sch-row1 { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; }
.sch-period { font-size: 15px; font-weight: bold; color: #1f2937; }
.sch-row2 {
  display: flex; flex-wrap: wrap; gap: 14px;
  font-size: 12px; color: #6b7280;
}
.sch-row2 b { color: #16a34a; }
.sch-row2 b.danger { color: #ef4444; }
.sch-row3 {
  margin-top: 8px; font-size: 12px; color: #b45309;
  background: #fffbeb; border-radius: 6px; padding: 6px 8px; line-height: 1.6;
}
.remark-label { font-weight: bold; }
.sch-side { display: flex; flex-direction: column; align-items: flex-end; gap: 2px; }

.empty-box { padding: 20px 0; }

/* 提交弹窗 */
.range-sep { margin: 0 8px; color: #9ca3af; }
.submit-foot {
  display: flex; justify-content: space-between; align-items: center;
  margin-top: 12px; padding-top: 12px; border-top: 1px dashed #f0f0f0;
}
.submit-count { font-size: 13px; color: #4b5563; }
.submit-limit { color: #9ca3af; }

/* 详情里的时段 */
.slot-block { margin-top: 16px; }
.slot-title { font-size: 13px; font-weight: bold; color: #374151; margin-bottom: 8px; }
.slot-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 8px; }
.slot-item {
  border: 1px solid #d1fae5; background: #f0fdf4; border-radius: 8px;
  padding: 8px 10px; display: flex; justify-content: space-between;
  font-size: 12px; color: #166534;
}
.slot-item.disabled { border-color: #f3f4f6; background: #f9fafb; color: #9ca3af; }
.slot-time { font-family: 'Consolas', monospace; }
</style>