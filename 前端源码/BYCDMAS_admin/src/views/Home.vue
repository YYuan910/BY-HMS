<template>
  <div class="home">

    <!-- 欢迎横幅 -->
    <div class="welcome-card">
      <div>
        <div class="welcome-title">你好，{{ displayName }}（{{ roleLabel }}）</div>
        <div class="welcome-sub">{{ welcomeText }}</div>
      </div>
      <div class="welcome-date">{{ todayText }}</div>
    </div>

    <!-- 统计卡 -->
    <el-row :gutter="16" class="mt16">
      <el-col :span="6" v-for="s in statList" :key="s.label">
        <div class="stat-card">
          <div class="stat-top">
            <span class="stat-label">{{ s.label }}</span>
            <span class="stat-icon" :style="{ background: s.bg }">{{ s.icon }}</span>
          </div>
          <div class="stat-value">{{ s.value }}</div>
          <div class="stat-sub">{{ s.sub }}</div>
        </div>
      </el-col>
    </el-row>

    <!-- ============ 医院管理员板块 ============ -->
    <el-row :gutter="16" class="mt16" v-if="role === 'hospital'">
      <!-- 左边：待审核医生 + 今日预约 -->
      <el-col :span="16">
        <div class="panel">
          <div class="panel-head">
            <span class="panel-title">🩺 今日出诊医生（{{ todayDoctors.length }}）</span>
            <el-button link type="primary" @click="goPage('/schedule')">排班管理 →</el-button>
          </div>
          <el-table :data="todayDoctors" size="small" v-if="todayDoctors.length > 0">
            <el-table-column prop="doctorName" label="医生" width="110" />
            <el-table-column prop="deptName" label="科室" width="120" />
            <el-table-column prop="periodDesc" label="时段" width="80" />
            <el-table-column label="号源" width="100">
              <template #default="scope">{{ scope.row.bookedCount || 0 }} / {{ scope.row.totalQuota || 0 }}</template>
            </el-table-column>
            <el-table-column prop="statusDesc" label="状态" width="90" />
          </el-table>
          <el-empty description="今天没有排班出诊的医生" :image-size="60" v-else />
        </div>

        <div class="panel">
          <div class="panel-head">
            <span class="panel-title">📅 {{ hospitalRange === 'week' ? '近一周预约' : '今日预约' }}（{{ todayBookings.length }}）</span>
            <div>
              <el-radio-group v-model="hospitalRange" size="small" style="margin-right: 8px" @change="loadHospitalSide">
                <el-radio-button value="today">今天</el-radio-button>
                <el-radio-button value="week">一周</el-radio-button>
              </el-radio-group>
              <el-button link type="primary" @click="goPage('/schedule')">排班管理 →</el-button>
            </div>
          </div>
          <el-table :data="todayBookings" size="small">
            <el-table-column prop="patient" label="患者" width="90" />
            <el-table-column prop="doctor" label="医生" width="90" />
            <el-table-column prop="dept" label="科室" width="110" />
            <el-table-column prop="time" label="时段" width="110" />
            <el-table-column label="状态">
              <template #default="scope">
                <el-tag :type="scope.row.status === '待就诊' ? 'warning' : 'success'" size="small">
                  {{ scope.row.status }}
                </el-tag>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-col>

      <!-- 右边：快捷操作 + 最新评价 + 排班提醒 -->
      <el-col :span="8">
        <div class="panel">
          <div class="panel-head"><span class="panel-title">⚡ 快捷操作</span></div>
          <div class="quick-grid">
            <div class="quick-item" v-for="q in quickActions" :key="q.name" @click="handleQuick(q)">
              <span class="quick-icon">{{ q.icon }}</span>
              <span>{{ q.name }}</span>
            </div>
          </div>
        </div>

        <div class="panel">
          <div class="panel-head">
            <span class="panel-title">💬 最新评价</span>
            <el-button link type="primary" @click="goPage('/review')">全部 →</el-button>
          </div>
          <div class="review-item" v-for="r in latestReviews" :key="r.id">
            <div class="review-top">
              <span class="review-name">{{ r.patient }} 评价了 {{ r.doctor }}</span>
              <span class="review-stars">{{ r.stars }} ⭐</span>
            </div>
            <div class="review-content">{{ r.content }}</div>
          </div>
        </div>

        <div class="panel">
          <div class="panel-head"><span class="panel-title">🔔 排班提醒</span></div>
          <div class="notice-item" v-for="(n, i) in hospitalNotices" :key="i">
            <span class="notice-dot"></span>{{ n }}
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- ============ 平台管理员板块 ============ -->
    <el-row :gutter="16" class="mt16" v-if="role === 'admin'">
      <el-col :span="16">
        <div class="panel">
          <div class="panel-head"><span class="panel-title">📋 待处理事项（{{ adminTodos.length }}）</span></div>
          <el-table :data="adminTodos" size="small">
            <el-table-column prop="type" label="类型" width="110">
              <template #default="scope">
                <el-tag size="small" :type="scope.row.level">{{ scope.row.type }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="content" label="内容" />
            <el-table-column prop="time" label="时间" width="120" />
            <el-table-column label="操作" width="100">
              <template #default="scope">
                <el-button size="small" type="primary" plain @click="goPage(scope.row.path)">去处理</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
        
      </el-col>
      <el-col :span="8">
        <div class="panel">
          <div class="panel-head"><span class="panel-title">⚡ 快捷操作</span></div>
          <div class="quick-grid">
            <div class="quick-item" v-for="q in quickActions" :key="q.name" @click="handleQuick(q)">
              <span class="quick-icon">{{ q.icon }}</span>
              <span>{{ q.name }}</span>
            </div>
          </div>
        </div>
        <div class="panel">
          <div class="panel-head"><span class="panel-title">📢 系统公告</span></div>
          <div class="notice-item" v-for="(n, i) in sysNotices" :key="i">
            <span class="notice-dot"></span>{{ n }}
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- ============ 医生板块 ============ -->
    <el-row :gutter="16" class="mt16" v-if="role === 'doctor'">
      <el-col :span="16">
        <div class="panel">
          <div class="panel-head">
            <span class="panel-title">📅 我的{{ doctorRange === 'week' ? '近一周' : '今日' }}预约（{{ myAppointments.length }}）</span>
            <div>
              <el-radio-group v-model="doctorRange" size="small" style="margin-right: 8px" @change="loadMyAppointments">
                <el-radio-button value="today">今天</el-radio-button>
                <el-radio-button value="week">一周</el-radio-button>
              </el-radio-group>
              <el-select v-model="doctorQuery.status" placeholder="全部状态" clearable size="small"
                         style="width: 120px; margin-right: 8px" @change="loadMyAppointments">
                <el-option label="待就诊" :value="1" />
                <el-option label="已取号" :value="2" />
                <el-option label="已就诊" :value="3" />
              </el-select>
              <el-button link type="primary" @click="goPage('/doctor/workbench')">工作台 →</el-button>
            </div>
          </div>
          <el-table :data="myAppointments" size="small">
            <el-table-column prop="timeSlot" label="时段" width="120" />
            <el-table-column label="就诊人" width="100">
              <template #default="scope">{{ scope.row.visitPersonName }}</template>
            </el-table-column>
            <el-table-column label="序位" width="80">
              <template #default="scope">号 {{ scope.row.queueNo }}</template>
            </el-table-column>
            <el-table-column label="挂号费" width="100">
              <template #default="scope">¥{{ (scope.row.feeCent / 100).toFixed(2) }}</template>
            </el-table-column>
            <el-table-column label="状态">
              <template #default="scope">
                <el-tag size="small" :type="apptTagType(scope.row.status)">{{ scope.row.statusDesc }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="100" align="center">
              <template #default="scope">
                <el-button v-if="scope.row.status === 2" link type="primary" size="small"
                           @click="completeVisit(scope.row)">完成接诊</el-button>
                <span v-else class="muted-text">—</span>
              </template>
            </el-table-column>
            <template #empty>
              <el-empty description="今天暂无预约" :image-size="60" />
            </template>
          </el-table>
        </div>
      </el-col>
      <el-col :span="8">
        <div class="panel">
          <div class="panel-head">
            <span class="panel-title">📌 待办事项</span>
            <el-button link type="primary" @click="goPage('/doctor/schedule')">我的排班 →</el-button>
          </div>
          <div class="notice-item" v-for="todo in doctorTodos" :key="todo.key" @click="goPage(todo.path)"
               style="cursor: pointer">
            <span class="notice-dot" :style="{ background: todo.color }"></span>
            <span style="flex: 1">{{ todo.text }}</span>
            <b style="color: #16a34a">{{ todo.count }}</b>
          </div>
          <el-empty v-if="doctorTodos.length === 0" description="暂无待办" :image-size="60" />
        </div>
        <div class="panel">
          <div class="panel-head">
            <span class="panel-title">🗓️ 近期排班</span>
            <el-button link type="primary" @click="goPage('/doctor/schedule')">全部 →</el-button>
          </div>
          <div class="notice-item" v-for="item in recentSchedules" :key="item.id">
            <span class="notice-dot"></span>
            <span style="flex: 1">{{ item.workDate }} · {{ item.periodName }}</span>
            <el-tag :type="scheduleTagType(item.status)" size="small">{{ item.statusName }}</el-tag>
          </div>
          <el-empty v-if="recentSchedules.length === 0" description="暂无排班" :image-size="60" />
        </div>
        <div class="panel">
          <div class="panel-head">
            <span class="panel-title">🩺 我的档案</span>
            <el-button link type="primary" @click="goPage('/doctor/profile')">维护 →</el-button>
          </div>
          <div class="notice-item">
            <span style="flex: 1">审核状态</span>
            <el-tag size="small" :type="myProfile.auditStatus === 1 ? 'success' : 'warning'">
              {{ myProfile.auditStatusName || '—' }}
            </el-tag>
          </div>
          <div class="notice-item">
            <span style="flex: 1">出诊状态</span>
            <el-tag size="small" :type="myProfile.status === 1 ? 'success' : 'info'">
              {{ myProfile.statusName || '—' }}
            </el-tag>
          </div>
          <div class="notice-item">
            <span style="flex: 1">每日号源上限</span>
            <b>{{ myProfile.maxDailyLimit > 0 ? myProfile.maxDailyLimit : '不限' }}</b>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 新增医生弹窗 -->
    <el-dialog v-model="addDialogShow" title="新增医生" width="520px">
      <el-form :model="addForm" label-width="90px">
        <el-form-item label="医生姓名">
          <el-input v-model="addForm.name" placeholder="请输入医生姓名" maxlength="20" />
        </el-form-item>
        <el-form-item label="性别">
          <el-radio-group v-model="addForm.gender">
            <el-radio value="男">男</el-radio>
            <el-radio value="女">女</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="年龄">
          <el-input-number v-model="addForm.age" :min="22" :max="80" style="width: 160px" />
        </el-form-item>
        <el-form-item label="科室">
          <el-select v-model="addForm.dept" placeholder="请选择科室" style="width: 100%">
            <el-option v-for="d in deptOptions" :key="d" :label="d" :value="d" />
          </el-select>
        </el-form-item>
        <el-form-item label="职称">
          <el-select v-model="addForm.title" placeholder="请选择职称" style="width: 100%">
            <el-option v-for="t in titleOptions" :key="t" :label="t" :value="t" />
          </el-select>
        </el-form-item>
        <el-form-item label="执业证号">
          <el-input v-model="addForm.licenseNo" placeholder="如 1102****0031" />
        </el-form-item>
        <el-form-item label="挂号费">
          <el-input-number v-model="addForm.fee" :min="0" :max="500" :step="5" style="width: 160px" />
        </el-form-item>
        <el-form-item label="擅长">
          <el-input v-model="addForm.goodAt" type="textarea" :rows="2" placeholder="多个擅长用顿号分隔，选填" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addDialogShow = false">取消</el-button>
        <el-button type="primary" @click="saveAddDoctor">保存</el-button>
      </template>
    </el-dialog>

  </div>
</template>

<script setup>
import { ElMessage, ElMessageBox } from 'element-plus'
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import http from '../utils/request'
import { fetchDoctorPage, auditDoctor } from '../api/doctor.js'
import {
  fetchWorkbench,
  fetchDoctorAppointments,
  completeAppointment,
  fetchMySchedules,
  fetchStopApplies,
  fetchMyProfile,
  formatDate
} from '../api/doctorSelf.js'

const appRouter = useRouter()

// ================== 当前登录人信息 ==================
const role = ref(localStorage.getItem('adminRole') || 'admin')
const displayName = ref(localStorage.getItem('adminName') || '管理员')

// TODO: 以后换成接口获取
const roleLabelMap = {
  admin: '平台管理员',
  hospital: '医院管理员',
  doctor: '医生'
}
const roleLabel = computed(function () {
  return roleLabelMap[role.value] || '用户'
})

const welcomeMap = {
  admin: '记得及时处理平台待办事项，关注医院入驻与用户反馈。',
  hospital: '记住及时审核本院新入驻的医生，并维护科室排班。',
  doctor: '今天也有门诊安排，记得按时出诊、查看患者评价哦。'
}
const welcomeText = computed(function () {
  return welcomeMap[role.value]
})

// 日期显示
function getTodayText() {
  const d = new Date()
  const weekArr = ['日', '一', '二', '三', '四', '五', '六']
  const m = d.getMonth() + 1
  const day = d.getDate()
  return d.getFullYear() + ' 年 ' + m + ' 月 ' + day + ' 日 · 星期' + weekArr[d.getDay()]
}
const todayText = ref(getTodayText())

// ================== 统计卡（三种角色各一套） ==================
// TODO: 以后换成接口统计
const statMap = {
  admin: [
    { label: '入驻医院', value: 28, icon: '🏥', bg: '#e0f2fe', sub: '本月新增 3 家' },
    { label: '注册医生', value: 356, icon: '🧑‍⚕️', bg: '#dcfce7', sub: '较上周 +12' },
    { label: '今日预约', value: 512, icon: '📅', bg: '#fef3c7', sub: '峰值时段 9:00' },
    { label: '待审核', value: 7, icon: '📝', bg: '#fce7f3', sub: '点击下方去处理' }
  ],
  hospital: [
    { label: '本院医生', value: 12, icon: '🧑‍⚕️', bg: '#dcfce7', sub: '在职 11 · 停诊 1' },
    { label: '科室数量', value: 6, icon: '🏥', bg: '#e0f2fe', sub: '覆盖 6 个门诊科室' },
    { label: '今日预约', value: 45, icon: '📅', bg: '#fef3c7', sub: '较昨日 +8' },
    { label: '待审核医生', value: 3, icon: '📝', bg: '#fce7f3', sub: '记得及时处理' }
  ],
  doctor: []
}

// 医生身份的四张卡全部来自后端数据：工作台当日概览 + 本人排班
const doctorStatList = computed(function () {
  const wb = myWorkbench.value || {}
  const schedules = mySchedules.value
  const upcoming = schedules.filter(function (i) { return i.workDate >= formatDate(new Date()) })
  const pending = schedules.filter(function (i) { return i.status === 0 }).length
  const rejected = schedules.filter(function (i) { return i.status === 4 }).length
  return [
    {
      label: '当日预约',
      value: wb.total || 0,
      icon: '📅',
      bg: '#dcfce7',
      sub: '待就诊 ' + (wb.waiting || 0) + ' · 已取号 ' + (wb.checkedIn || 0)
    },
    {
      label: '已接诊',
      value: wb.visited || 0,
      icon: '✅',
      bg: '#e0f2fe',
      sub: '当日已完成接诊'
    },
    {
      label: '近期排班',
      value: upcoming.length,
      icon: '🗓️',
      bg: '#fef3c7',
      sub: '待复核 ' + pending + ' 条'
    },
    {
      label: '待办事项',
      value: pending + rejected + pendingStopCount.value,
      icon: '📝',
      bg: '#fce7f3',
      sub: rejected > 0 ? '有 ' + rejected + ' 条排班被驳回' : '暂无驳回排班'
    }
  ]
})

const hospitalOverview = ref({ doctorTotal: 0, pendingTotal: 0, deptTotal: 0, todayTotal: 0 })
const hospitalRange = ref('today')
const doctorRange = ref('today')

function todayStr() {
  return formatDate(new Date())
}

function weekEndStr() {
  const d = new Date()
  d.setDate(d.getDate() + 6)
  return formatDate(d)
}

const hospitalStatList = computed(function () {
  const o = hospitalOverview.value
  return [
    { label: '本院医生', value: o.doctorTotal, icon: '🧑‍⚕️', bg: '#dcfce7', sub: '仅统计本院医生' },
    { label: '科室数量', value: o.deptTotal, icon: '🏥', bg: '#e0f2fe', sub: '本院已建科室' },
    { label: '今日预约', value: o.todayTotal, icon: '📅', bg: '#fef3c7', sub: '本院今日预约' },
    { label: '待审核医生', value: o.pendingTotal, icon: '📝', bg: '#fce7f3', sub: '记得及时处理' }
  ]
})

const statList = computed(function () {
  if (role.value === 'doctor') return doctorStatList.value
  if (role.value === 'hospital') return hospitalStatList.value
  return statMap[role.value]
})

// ================== 快捷操作 ==================
const quickMap = {
  admin: [
    { name: '医生审核', icon: '✅', path: '/doctor' },
    { name: '医院管理', icon: '🏥', path: '/hospital' },
    { name: '黑名单管理', icon: '🚫', path: '/blacklist' },
    { name: '全平台监控', icon: '📊', path: '/platform/monitor' },
    { name: '系统配置', icon: '⚙️', path: '/platform/config' },
    { name: '评价反馈', icon: '💬', path: '/review' }
  ],
  hospital: [
    { name: '医生管理', icon: '🧑‍⚕️', path: '/doctor' },
    { name: '新增医生', icon: '➕', path: 'add-doctor' },
    { name: '科室排班', icon: '🗓️', path: '/schedule' },
    { name: '科室管理', icon: '🏥', path: '/dept' },
    { name: '查看评价', icon: '💬', path: '/review' }
  ],
  doctor: [
    { name: '我的排班', icon: '🗓️', path: '/doctor/schedule' },
    { name: '停诊与替诊', icon: '🚑', path: '/doctor/stop-apply' },
    { name: '修改资料', icon: '👤', path: '/doctor/profile' }
  ]
}
const quickActions = computed(function () {
  return quickMap[role.value]
})

function goPage(path) {
  appRouter.push(path)
}

// 点击快捷操作：新增医生走弹窗，其他走页面跳转
function handleQuick(q) {
  if (q.path === 'add-doctor') {
    openAddDoctor()
  } else {
    goPage(q.path)
  }
}

// ================== 新增医生弹窗 ==================
const deptOptions = ['内科', '外科', '妇科', '产科', '儿科', '精神心理', '皮肤科', '骨科', '中医科', '心血管内科']
const titleOptions = ['住院医师', '主治医师', '副主任医师', '主任医师']

const addDialogShow = ref(false)
function blankDoctorForm() {
  return {
    name: '',
    gender: '男',
    age: 35,
    dept: '',
    title: '',
    licenseNo: '',
    fee: 30,
    goodAt: ''
  }
}
const addForm = ref(blankDoctorForm())

function openAddDoctor() {
  addForm.value = blankDoctorForm()
  addDialogShow.value = true
}

function saveAddDoctor() {
  if (addForm.value.name.trim() === '') {
    ElMessage.warning('请输入医生姓名')
    return
  }
  if (addForm.value.dept === '') {
    ElMessage.warning('请选择科室')
    return
  }
  if (addForm.value.title === '') {
    ElMessage.warning('请选择职称')
    return
  }
  if (addForm.value.licenseNo.trim() === '') {
    ElMessage.warning('请输入执业证号')
    return
  }
  // TODO: 以后换成接口提交，例如 http.post('/hospital/doctor', addForm.value)
  ElMessage.success('已提交「' + addForm.value.name + '」的入驻申请，等待平台审核')
  addDialogShow.value = false
}

// ================== 医院管理员：待审核医生 ==================
// TODO: 以后换成接口 /hospital/doctor/audit
const pendingDoctors = ref([])
const todayDoctors = ref([])

function passDoctor(index) {
  const doc = pendingDoctors.value[index]
  ElMessageBox.confirm('确定通过「' + doc.name + '」的审核吗？', '审核确认', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'success'
  }).then(function () {
    auditDoctor(doc.id, 'approved').then(function () {
      ElMessage.success('已通过「' + doc.name + '」')
      loadHospitalSide()
    }).catch(function () {})
  }).catch(function () {})
}

function rejectDoctor(index) {
  const doc = pendingDoctors.value[index]
  ElMessageBox.prompt('请填写驳回原因', '拒绝「' + doc.name + '」', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    inputPattern: /\S+/,
    inputErrorMessage: '驳回原因不能为空'
  }).then(function (res) {
    auditDoctor(doc.id, 'rejected', res.value).then(function () {
      ElMessage.success('已驳回「' + doc.name + '」')
      loadHospitalSide()
    }).catch(function () {})
  }).catch(function () {})
}

// ================== 医院管理员：今日预约 ==================
// TODO: 以后换成接口
const todayBookings = ref([])

// ================== 医院管理员：排班提醒 ==================
const hospitalNotices = computed(function () {
  const list = []
  if (hospitalOverview.value.pendingTotal > 0) {
    list.push('有 ' + hospitalOverview.value.pendingTotal + ' 位医生待审核，请到医生管理处理')
  }
  return list
})

// ================== 平台管理员：待处理事项 ==================
const adminTodos = ref([
  { type: '医院入驻', content: '成都市第五人民医院 提交入驻申请', time: '10:12', level: 'warning', path: '/hospital' },
  { type: '医生审核', content: '3 名新医生待平台审核', time: '09:40', level: 'warning', path: '/doctor' },
  { type: '用户举报', content: '用户 138****5678 被举报恶意挂号', time: '09:15', level: 'danger', path: '/blacklist' },
  { type: '差评申诉', content: '李强 医生对一条差评发起申诉', time: '08:50', level: 'info', path: '/review' }
])

const sysNotices = ref([
  'v2.3 版本已发布：新增用户黑名单功能',
  '端午节放假通知：5 月 31 日全平台停诊维护',
  '请各医院管理员及时处理待审核医生'
])

// ================== 医生：今日预约 + 待办 + 近期排班 ==================
// 对应后端 /appointment/doctor/list、/doctor/self/schedules、/doctor/self/stop-applies
const myAppointments = ref([])
const myWorkbench = ref({})
const myProfile = ref({})
const mySchedules = ref([])
const pendingStopCount = ref(0)
const doctorQuery = ref({ status: '' })

function apptTagType(status) {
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

// 待办只统计医生本人能处理的事项
const doctorTodos = computed(function () {
  const list = []
  const pending = mySchedules.value.filter(function (i) { return i.status === 0 }).length
  const rejected = mySchedules.value.filter(function (i) { return i.status === 4 }).length
  if (pending > 0) list.push({ key: 'p', text: '排班等待医院复核', count: pending, color: '#f59e0b', path: '/doctor/schedule' })
  if (rejected > 0) list.push({ key: 'r', text: '排班被驳回，可修改重提', count: rejected, color: '#ef4444', path: '/doctor/schedule' })
  if (pendingStopCount.value > 0) list.push({ key: 's', text: '停诊申请待审批', count: pendingStopCount.value, color: '#3b82f6', path: '/doctor/stop-apply' })
  if (myProfile.value.auditStatus === 2) list.push({ key: 'a', text: '资料被驳回，请维护后重提', count: 1, color: '#ef4444', path: '/doctor/profile' })
  return list
})

const recentSchedules = computed(function () {
  const today = formatDate(new Date())
  return mySchedules.value.filter(function (i) { return i.workDate >= today }).slice(0, 5)
})

function loadMyAppointments() {
  const params = { pageNum: 1, pageSize: 20 }
  if (doctorRange.value === 'week') {
    params.startDate = todayStr()
    params.endDate = weekEndStr()
  } else {
    params.date = todayStr()
  }
  if (doctorQuery.value.status !== '' && doctorQuery.value.status !== null) {
    params.status = doctorQuery.value.status
  }
  fetchDoctorAppointments(params).then(function (page) {
    myAppointments.value = (page && page.records) || []
  }).catch(function () {})
}

// 后端只允许「已取号」的预约标记就诊完成
function completeVisit(row) {
  ElMessageBox.confirm('确认「' + row.visitPersonName + '」已完成接诊？', '完成接诊', {
    confirmButtonText: '确认完成',
    cancelButtonText: '取消',
    type: 'success'
  }).then(function () {
    completeAppointment(row.id).then(function () {
      ElMessage.success('已标记就诊完成')
      loadMyAppointments()
    }).catch(function (err) {
      ElMessage.error(err.message || '操作失败')
    })
  }).catch(function () {})
}

function loadDoctorSide() {
  fetchMySchedules({}).then(function (days) {
    const flat = []
    ;(days || []).forEach(function (day) {
      (day.schedules || []).forEach(function (item) { flat.push(item) })
    })
    mySchedules.value = flat
  }).catch(function () {})

  fetchStopApplies({ applyStatus: 0, pageNum: 1, pageSize: 100 }).then(function (page) {
    pendingStopCount.value = (page && page.total) || 0
  }).catch(function () {})
}

const doctorTips = ref([
  '排班被驳回后可以修改号源与备注后重新提交，不必重新建一条',
  '距开诊不足 24 小时的排班不能在线申请停诊，请直接联系医院管理员',
  '患者评价可在「评价反馈」中查看'
])

// ================== 最新评价（医院/医生共用） ==================
// TODO: 以后换成接口
const latestReviews = ref([])

async function loadHospitalSide() {
  try {
    const pendingPage = await fetchDoctorPage({ auditStatus: 'pending', page: 1, pageSize: 50 })
    pendingDoctors.value = (pendingPage.list || []).map(function (d) {
      return { id: d.id, name: d.name, dept: d.dept, title: d.title, time: d.createTime || '' }
    })
    hospitalOverview.value.pendingTotal = pendingPage.total || 0
  } catch (e) {
    pendingDoctors.value = []
  }
  try {
    const allPage = await fetchDoctorPage({ page: 1, pageSize: 1 })
    hospitalOverview.value.doctorTotal = allPage.total || 0
  } catch (e) {}
  try {
    const deptRes = await http.get('/hospital/manage/departments', { params: { pageNum: 1, pageSize: 1 } })
    hospitalOverview.value.deptTotal = (deptRes && deptRes.total) || 0
  } catch (e) {}
  try {
    const apptParams = { pageNum: 1, pageSize: 50 }
    if (hospitalRange.value === 'week') {
      apptParams.startDate = todayStr()
      apptParams.endDate = weekEndStr()
    } else {
      apptParams.date = todayStr()
    }
    const apptRes = await http.get('/appointment/manage/list', { params: apptParams })
    todayBookings.value = ((apptRes && apptRes.records) || []).map(function (a) {
      return {
        patient: a.visitPersonName || a.patientName || '',
        doctor: a.doctorName || '',
        dept: a.deptName || '',
        time: a.timeSlot || a.slotTime || '',
        status: a.statusDesc || '',
        raw: a
      }
    })
  } catch (e) {
    todayBookings.value = []
  }
  try {
    const today = todayStr()
    const schRes = await http.get('/hospital/manage/schedules', {
      params: { status: 1, workDate: today, pageNum: 1, pageSize: 50 }
    })
    todayDoctors.value = ((schRes && schRes.records) || []).map(function (r) {
      return {
        doctorId: r.doctorId,
        doctorName: r.doctorName,
        deptName: r.deptName,
        periodDesc: r.periodDesc || (r.period === 1 ? '上午' : '下午'),
        bookedCount: r.bookedCount,
        totalQuota: r.totalQuota,
        statusDesc: r.statusDesc
      }
    })
  } catch (e) {
    todayDoctors.value = []
  }
  try {
    const cnt = await http.get('/appointment/manage/count', { params: { date: todayStr() } })
    hospitalOverview.value.todayTotal = cnt || 0
  } catch (e) {
    hospitalOverview.value.todayTotal = 0
  }
  try {
    const reviewRes = await http.post('/review/admin/search', { pageNum: 1, pageSize: 5 })
    latestReviews.value = ((reviewRes && reviewRes.records) || []).map(function (r) {
      return {
        id: r.id,
        patient: r.patientMasked || r.patientName || '患者',
        doctor: r.doctorName || '',
        stars: r.score || r.stars || 0,
        content: r.content || '',
        time: String(r.createdAt || '').substring(0, 16)
      }
    })
  } catch (e) {}
}

onMounted(function () {
  // 医生身份：拉取本人预约、排班、停诊申请与档案
  if (role.value === 'hospital') {
    loadHospitalSide()
  }
  if (role.value === 'doctor') {
    loadMyAppointments()
    loadDoctorSide()
    fetchWorkbench({ date: formatDate(new Date()) }).then(function (data) {
      myWorkbench.value = data || {}
    }).catch(function () {})
    fetchMyProfile().then(function (data) {
      myProfile.value = data || {}
    }).catch(function () {})
  }
})
</script>

<style scoped>
.mt16 { margin-top: 16px; }

/* 欢迎横幅 */
.welcome-card {
  background: linear-gradient(135deg, #22c55e 0%, #16a34a 100%);
  border-radius: 12px;
  padding: 22px 26px;
  color: #fff;
  display: flex;
  justify-content: space-between;
  align-items: center;
  box-shadow: 0 4px 14px rgba(34, 197, 94, 0.3);
}
.welcome-title { font-size: 20px; font-weight: bold; }
.welcome-sub { margin-top: 8px; font-size: 13px; opacity: 0.9; }
.welcome-date { font-size: 13px; opacity: 0.9; white-space: nowrap; }

/* 统计卡 */
.stat-card {
  background: #fff;
  border-radius: 10px;
  padding: 16px 18px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
  transition: all 0.25s;
}
.stat-card:hover { transform: translateY(-3px); box-shadow: 0 6px 16px rgba(34, 197, 94, 0.18); }
.stat-top { display: flex; justify-content: space-between; align-items: center; }
.stat-label { color: #6b7280; font-size: 13px; }
.stat-icon {
  width: 36px; height: 36px; border-radius: 8px;
  display: flex; align-items: center; justify-content: center; font-size: 18px;
}
.stat-value { font-size: 26px; font-weight: bold; margin-top: 6px; }
.stat-sub { font-size: 12px; color: #9ca3af; margin-top: 4px; }

/* 内容面板 */
.panel {
  background: #fff;
  border-radius: 10px;
  padding: 16px;
  margin-bottom: 16px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
}
.panel-head {
  display: flex; justify-content: space-between; align-items: center;
  margin-bottom: 12px;
}
.panel-title { font-size: 15px; font-weight: bold; color: #1f2937; }

/* 快捷操作 */
.quick-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }
.quick-item {
  background: #f0fdf4; border: 1px solid #bbf7d0; border-radius: 8px;
  padding: 14px 10px; display: flex; align-items: center; gap: 8px;
  font-size: 13px; color: #166534; cursor: pointer;
  transition: all 0.2s;
}
.quick-item:hover { background: #dcfce7; transform: translateY(-2px); }
.quick-icon { font-size: 18px; }

/* 评价列表 */
.review-item { padding: 8px 0; border-bottom: 1px dashed #f3f4f6; }
.review-item:last-child { border-bottom: none; }
.review-top { display: flex; justify-content: space-between; }
.review-name { font-size: 13px; color: #374151; font-weight: bold; }
.review-stars { font-size: 12px; color: #f59e0b; }
.review-content { font-size: 13px; color: #6b7280; margin-top: 4px; }

/* 提醒列表 */
.notice-item {
  display: flex; align-items: center; gap: 8px;
  font-size: 13px; color: #4b5563; padding: 7px 0;
}
.notice-dot {
  width: 6px; height: 6px; border-radius: 50%;
  background: var(--el-color-primary); flex-shrink: 0;
}
.muted-text { color: #c0c4cc; }

</style>
