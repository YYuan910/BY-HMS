<template>
  <div class="wb-page">

    <!-- 顶部：医生信息 + 当日概览 -->
    <section class="hero">
      <div class="hero-left">
        <div class="avatar">{{ firstChar(profile.doctorName) }}</div>
        <div class="hero-meta">
          <p class="hero-name">
            {{ profile.doctorName || '医生' }}
            <span class="hero-title">{{ profile.titleName }}</span>
            <el-tag :type="auditTagType(profile.auditStatus)" size="small" effect="dark">
              {{ profile.auditStatusName }}
            </el-tag>
          </p>
          <p class="hero-sub">
            {{ hospitalName(profile.hospitalId) }} · {{ deptName(profile.deptId) }} ·
            工号 {{ profile.doctorCode }}
          </p>
        </div>
      </div>
      <div class="hero-right">
        <el-radio-group v-model="rangeMode" style="margin-right: 8px" @change="onRangeChange">
          <el-radio-button value="today">今天</el-radio-button>
          <el-radio-button value="week">一周</el-radio-button>
        </el-radio-group>
        <el-date-picker
          v-model="query.date"
          type="date"
          value-format="YYYY-MM-DD"
          placeholder="选择日期"
          :clearable="false"
          :disabled="rangeMode === 'week'"
          @change="loadAppointments"
        />
        <el-button :loading="loading" @click="loadAll">刷新</el-button>
      </div>
    </section>

    <!-- 统计卡：对应 DoctorWorkbenchVO 的四个字段 -->
    <section class="stat-grid" v-loading="loading">
      <article v-for="item in statCards" :key="item.label" class="stat-card">
        <div class="stat-top">
          <span class="stat-label">{{ item.label }}</span>
          <span class="stat-icon" :style="{ background: item.bg }">{{ item.icon }}</span>
        </div>
        <p class="stat-value">{{ item.value }}</p>
        <p class="stat-foot">{{ item.foot }}</p>
      </article>
    </section>

    <el-row :gutter="16">
      <!-- 今日预约 -->
      <el-col :span="16">
        <div class="panel">
          <div class="panel-head">
            <span class="panel-title">📅 我的预约（{{ query.date }}）</span>
            <div class="panel-actions">
              <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 120px" @change="loadAppointments">
                <el-option label="待就诊" :value="1" />
                <el-option label="已取号" :value="2" />
                <el-option label="已就诊" :value="3" />
                <el-option label="已退号" :value="4" />
                <el-option label="已违约" :value="5" />
                <el-option label="已取消" :value="6" />
              </el-select>
            </div>
          </div>

          <el-table :data="appointments" v-loading="loading" size="default">
            <el-table-column label="就诊人" min-width="110">
              <template #default="{ row }">
                <div class="person-cell">
                  <span class="person-name">{{ row.visitPersonName }}</span>
                  <span class="person-no">号 {{ row.queueNo }}</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="timeSlot" label="时段" width="120" />
            <el-table-column label="上下午" width="80">
              <template #default="{ row }">{{ row.periodDesc }}</template>
            </el-table-column>
            <el-table-column label="取号密码" width="100">
              <template #default="{ row }">
                <span class="pickup">{{ row.pickupCode || '—' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="挂号费" width="90" align="right">
              <template #default="{ row }">¥{{ centToYuan(row.feeCent) }}</template>
            </el-table-column>
            <el-table-column label="状态" width="96" align="center">
              <template #default="{ row }">
                <el-tag :type="appointmentTagType(row.status)" size="small">{{ row.statusDesc }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="110" fixed="right" align="center">
              <template #default="{ row }">
                <el-button
                  v-if="row.status === 2"
                  link
                  type="primary"
                  size="small"
                  @click="doComplete(row)"
                >完成接诊</el-button>
                <span v-else class="muted">—</span>
              </template>
            </el-table-column>
            <template #empty>
              <el-empty description="该日期暂无预约" :image-size="70" />
            </template>
          </el-table>

          <el-pagination
            background
            layout="total, prev, pager, next"
            :total="total"
            :page-size="query.pageSize"
            :current-page="query.pageNum"
            @current-change="onPageChange"
          />
        </div>
      </el-col>

      <!-- 右栏：待办 + 近期排班 -->
      <el-col :span="8">
        <div class="panel">
          <div class="panel-head">
            <span class="panel-title">📌 待办事项</span>
            <el-button link type="primary" @click="goPage('/doctor/schedule')">我的排班 →</el-button>
          </div>
          <div class="todo-item" v-for="todo in todoList" :key="todo.key" @click="goPage(todo.path)">
            <span class="todo-dot" :style="{ background: todo.color }"></span>
            <span class="todo-text">{{ todo.text }}</span>
            <span class="todo-count">{{ todo.count }}</span>
          </div>
          <el-empty v-if="todoList.length === 0" description="暂无待办" :image-size="60" />
        </div>

        <div class="panel">
          <div class="panel-head">
            <span class="panel-title">🗓️ 近期排班</span>
            <el-button link type="primary" @click="goPage('/doctor/schedule')">全部 →</el-button>
          </div>
          <div class="mini-schedule" v-for="item in recentSchedules" :key="item.id">
            <div class="mini-left">
              <span class="mini-date">{{ item.workDate }}</span>
              <span class="mini-period">{{ item.periodName }}</span>
            </div>
            <el-tag :type="scheduleTagType(item.status)" size="small">{{ item.statusName }}</el-tag>
          </div>
          <el-empty v-if="recentSchedules.length === 0" description="暂无排班" :image-size="60" />
        </div>

        <div class="panel">
          <div class="panel-head">
            <span class="panel-title">🔔 通知（{{ notifications.length }}）</span>
          </div>
          <div class="notice-item" v-for="n in notifications" :key="n.id">
            <div class="notice-title">{{ n.title }}</div>
            <div class="notice-content">{{ n.content }}</div>
            <div class="notice-time">{{ fmtTime(n.createdAt) }}</div>
          </div>
          <el-empty v-if="notifications.length === 0" description="暂无通知" :image-size="60" />
        </div>

        <div class="panel">
          <div class="panel-head">
            <span class="panel-title">🩺 我的档案</span>
            <el-button link type="primary" @click="goPage('/doctor/profile')">维护资料 →</el-button>
          </div>
          <div class="info-row">
            <span class="info-label">挂号费</span>
            <span class="info-value">¥{{ centToYuan(profile.regFeeCent) }}</span>
          </div>
          <div class="info-row">
            <span class="info-label">每日号源上限</span>
            <span class="info-value">{{ profile.maxDailyLimit > 0 ? profile.maxDailyLimit + ' 个' : '不限制' }}</span>
          </div>
          <div class="info-row">
            <span class="info-label">执业证编号</span>
            <span class="info-value">{{ profile.licenseNo || '未填写' }}</span>
          </div>
          <div class="info-row">
            <span class="info-label">出诊状态</span>
            <el-tag :type="profile.status === 1 ? 'success' : 'info'" size="small">
              {{ profile.statusName }}
            </el-tag>
          </div>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../../utils/request'
import {
  fetchWorkbench,
  fetchDoctorAppointments,
  completeAppointment,
  fetchMySchedules,
  fetchStopApplies,
  fetchMyProfile,
  hospitalName,
  deptName,
  centToYuan,
  formatDate
} from '../../api/doctorSelf.js'

const appRouter = useRouter()

const loading = ref(false)
const profile = ref({})
const workbench = ref({ date: '', total: 0, waiting: 0, checkedIn: 0, visited: 0 })
const notifications = ref([])

function fmtTime(v) {
  return v ? String(v).replace('T', ' ').substring(0, 16) : ''
}

async function loadNotifications() {
  try {
    const res = await http.get('/message/my', { params: { receiverType: 2, pageNum: 1, pageSize: 10 } })
    notifications.value = (res && res.records) || []
  } catch (e) {
    notifications.value = []
  }
}
const rangeMode = ref('today')

function addDays(base, days) {
  const d = new Date(base + 'T00:00:00')
  d.setDate(d.getDate() + days)
  return formatDate(d)
}

function onRangeChange() {
  query.pageNum = 1
  loadAppointments()
}
const appointments = ref([])
const total = ref(0)
const allSchedules = ref([])
const pendingApplies = ref(0)

const query = reactive({
  date: formatDate(new Date()),
  status: '',
  pageNum: 1,
  pageSize: 10
})

const statCards = computed(function () {
  const wb = workbench.value || {}
  return [
    { label: '当日预约', value: wb.total || 0, icon: '📋', bg: '#e0f2fe', foot: '含全部就诊状态' },
    { label: '待就诊', value: wb.waiting || 0, icon: '⏳', bg: '#fef3c7', foot: '尚未到院取号' },
    { label: '已取号候诊', value: wb.checkedIn || 0, icon: '🙋', bg: '#ede9fe', foot: '可标记完成接诊' },
    { label: '已就诊', value: wb.visited || 0, icon: '✅', bg: '#dcfce7', foot: '当日已完成接诊' }
  ]
})

/** 待办只统计医生端能处理的三种：待复核/已驳回排班、待审批停诊申请 */
const todoList = computed(function () {
  const list = []
  const pendingSchedule = allSchedules.value.filter(function (item) { return item.status === 0 }).length
  const rejectedSchedule = allSchedules.value.filter(function (item) { return item.status === 4 }).length
  if (pendingSchedule > 0) {
    list.push({ key: 'pending', text: '排班等待医院复核', count: pendingSchedule, color: '#f59e0b', path: '/doctor/schedule' })
  }
  if (rejectedSchedule > 0) {
    list.push({ key: 'rejected', text: '排班被驳回，可修改重提', count: rejectedSchedule, color: '#ef4444', path: '/doctor/schedule' })
  }
  if (pendingApplies.value > 0) {
    list.push({ key: 'stop', text: '停诊申请待医院审批', count: pendingApplies.value, color: '#3b82f6', path: '/doctor/stop-apply' })
  }
  if (profile.value.auditStatus === 2) {
    list.push({ key: 'audit', text: '资料被驳回，请维护后重新提交', count: 1, color: '#ef4444', path: '/doctor/profile' })
  }
  return list
})

const recentSchedules = computed(function () {
  const today = formatDate(new Date())
  return allSchedules.value
    .filter(function (item) { return item.workDate >= today })
    .slice(0, 5)
})

function firstChar(name) {
  return name ? String(name).charAt(0) : '医'
}

function auditTagType(code) {
  if (code === 1) return 'success'
  if (code === 2) return 'danger'
  return 'warning'
}

function appointmentTagType(status) {
  if (status === 1) return 'warning'
  if (status === 2) return 'primary'
  if (status === 3) return 'success'
  if (status === 5) return 'danger'
  return 'info'
}

function scheduleTagType(status) {
  if (status === 1) return 'success'
  if (status === 0) return 'warning'
  if (status === 4) return 'danger'
  return 'info'
}

function goPage(path) {
  appRouter.push(path)
}

/** 工作台概览 */
function loadWorkbench() {
  loading.value = true
  fetchWorkbench({ date: query.date }).then(function (data) {
    workbench.value = data || {}
  }).catch(function (err) {
    ElMessage.error(err.message || '工作台数据加载失败')
  }).finally(function () {
    loading.value = false
  })
}

/** 预约列表 */
function loadAppointments() {
  loading.value = true
  const params = {
    pageNum: query.pageNum,
    pageSize: query.pageSize
  }
  if (rangeMode.value === 'week') {
    params.startDate = query.date
    params.endDate = addDays(query.date, 6)
  } else {
    params.date = query.date
  }
  if (query.status !== '' && query.status !== null) params.status = query.status

  fetchDoctorAppointments(params).then(function (page) {
    appointments.value = (page && page.records) || []
    total.value = (page && page.total) || 0
  }).catch(function (err) {
    ElMessage.error(err.message || '预约列表加载失败')
  }).finally(function () {
    loading.value = false
  })
}

/** 排班 + 停诊申请，用来算待办和近期排班 */
function loadSideData() {
  fetchMySchedules({}).then(function (days) {
    const flat = []
    ;(days || []).forEach(function (day) {
      (day.schedules || []).forEach(function (item) {
        flat.push(Object.assign({}, item, { weekday: day.weekday }))
      })
    })
    allSchedules.value = flat
  }).catch(function () {})

  fetchStopApplies({ applyStatus: 0, pageNum: 1, pageSize: 100 }).then(function (page) {
    pendingApplies.value = (page && page.total) || 0
  }).catch(function () {})
}

function onPageChange(page) {
  query.pageNum = page
  loadAppointments()
}

function loadAll() {
  if (query.status === '') query.pageNum = 1
  loadWorkbench()
  loadAppointments()
  loadSideData()
}

/** 完成接诊：后端只允许“已取号”的预约标记就诊完成 */
function doComplete(row) {
  ElMessageBox.confirm(
    '确认「' + row.visitPersonName + '」已完成接诊？完成后该预约不可再变更。',
    '完成接诊',
    { confirmButtonText: '确认完成', cancelButtonText: '取消', type: 'success' }
  ).then(function () {
    completeAppointment(row.id).then(function () {
      ElMessage.success('已标记「' + row.visitPersonName + '」就诊完成')
      loadWorkbench()
      loadAppointments()
    }).catch(function (err) {
      ElMessage.error(err.message || '操作失败')
    })
  }).catch(function () {})
}

onMounted(function () {
  loadNotifications()
  fetchMyProfile().then(function (data) {
    profile.value = data || {}
  }).catch(function () {})
  loadAll()
})
</script>

<style scoped>
.wb-page { padding-bottom: 8px; }

/* 顶部信息条 */
.hero {
  background: linear-gradient(135deg, #22c55e 0%, #16a34a 100%);
  border-radius: 12px;
  padding: 18px 22px;
  color: #fff;
  display: flex;
  justify-content: space-between;
  align-items: center;
  box-shadow: 0 4px 14px rgba(34, 197, 94, .3);
  margin-bottom: 16px;
}
.hero-left { display: flex; align-items: center; gap: 14px; }
.avatar {
  width: 52px; height: 52px; border-radius: 50%;
  background: rgba(255, 255, 255, .22);
  display: flex; align-items: center; justify-content: center;
  font-size: 22px; font-weight: bold;
  border: 2px solid rgba(255, 255, 255, .5);
}
.hero-name { font-size: 18px; font-weight: bold; display: flex; align-items: center; gap: 8px; }
.hero-title { font-size: 13px; font-weight: normal; opacity: .92; }
.hero-sub { font-size: 12px; opacity: .88; margin-top: 6px; }
.hero-right { display: flex; align-items: center; gap: 10px; }

/* 统计卡 */
.stat-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 14px; margin-bottom: 16px; }
.stat-card {
  background: #fff; border-radius: 10px; padding: 16px 18px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, .05); transition: all .25s;
}
.stat-card:hover { transform: translateY(-3px); box-shadow: 0 6px 16px rgba(34, 197, 94, .18); }
.stat-top { display: flex; justify-content: space-between; align-items: center; }
.stat-label { font-size: 13px; color: #6b7280; }
.stat-icon {
  width: 34px; height: 34px; border-radius: 8px;
  display: flex; align-items: center; justify-content: center; font-size: 17px;
}
.stat-value { font-size: 26px; font-weight: bold; margin-top: 6px; color: #1f2937; }
.stat-foot { font-size: 12px; color: #9ca3af; margin-top: 2px; }

/* 面板 */
.panel {
  background: #fff; border-radius: 10px; padding: 16px;
  margin-bottom: 16px; box-shadow: 0 2px 8px rgba(0, 0, 0, .05);
}
.panel-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.panel-title { font-size: 15px; font-weight: bold; color: #1f2937; }

/* 表格单元 */
.person-cell { display: flex; flex-direction: column; gap: 2px; }
.person-name { font-weight: bold; color: #1f2937; }
.person-no { font-size: 12px; color: #9ca3af; }
.pickup { font-family: 'Consolas', monospace; letter-spacing: 1px; color: #16a34a; }
.muted { color: #c0c4cc; }

/* 待办 */
.todo-item {
  display: flex; align-items: center; gap: 8px;
  padding: 10px 8px; border-radius: 8px; cursor: pointer; transition: background .2s;
}
.todo-item:hover { background: #f0fdf4; }
.todo-dot { width: 8px; height: 8px; border-radius: 50%; flex-shrink: 0; }
.todo-text { flex: 1; font-size: 13px; color: #4b5563; }
.todo-count { font-size: 14px; font-weight: bold; color: #16a34a; }

/* 近期排班 */
.mini-schedule {
  display: flex; justify-content: space-between; align-items: center;
  padding: 9px 8px; border-radius: 8px; transition: background .2s;
}
.mini-schedule:hover { background: #f9fafb; }
.mini-left { display: flex; align-items: center; gap: 10px; }
.mini-date { font-size: 13px; color: #374151; }
.mini-period { font-size: 12px; color: #9ca3af; }

/* 档案信息 */
.info-row {
  display: flex; justify-content: space-between; align-items: center;
  padding: 9px 0; border-bottom: 1px dashed #f3f4f6; font-size: 13px;
}
.info-row:last-child { border-bottom: none; }
.info-label { color: #6b7280; }
.info-value { color: #1f2937; font-weight: 500; }

.notice-item { border-bottom: 1px solid #f1f5f9; padding: 8px 0; }
.notice-title { font-size: 13px; font-weight: 600; color: #1f2937; }
.notice-content { font-size: 12px; color: #4b5563; margin-top: 4px; line-height: 1.5; }
.notice-time { font-size: 11px; color: #9ca3af; margin-top: 4px; }
</style>