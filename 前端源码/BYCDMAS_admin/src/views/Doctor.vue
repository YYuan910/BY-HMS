<template>
  <el-config-provider :locale="zhCn">
  <div class="doctor-page">
    <!-- 数据概览 -->
    <section class="stat-grid">
      <article v-for="item in statCards" :key="item.label" class="stat-card">
        <div class="stat-top">
          <div class="stat-main">
            <p class="stat-label">{{ item.label }}</p>
            <p class="stat-value">{{ formatNum(item.value) }}</p>
          </div>
          <div class="stat-icon" v-html="item.icon"></div>
        </div>
        <p class="stat-foot" :class="'is-' + item.tone">{{ item.foot }}</p>
      </article>
    </section>

    <!-- 筛选条件 -->
    <section class="panel filter-panel">
      <el-form class="filter-form" :inline="true" :model="query" label-width="auto" @submit.prevent>
        <el-form-item label="关键字">
          <el-input
            v-model="query.keyword"
            class="filter-input"
            placeholder="姓名 / 执业证号 / 医院"
            clearable
            @keyup.enter="handleSearch"
            @clear="handleSearch"
          />
        </el-form-item>

        <el-form-item label="科室">
          <el-select v-model="query.dept" class="filter-select" placeholder="全部科室" clearable>
            <el-option v-for="d in DEPTS" :key="d" :label="d" :value="d" />
          </el-select>
        </el-form-item>

        <el-form-item label="职称">
          <el-select v-model="query.title" class="filter-select" placeholder="全部职称" clearable>
            <el-option v-for="t in TITLES" :key="t" :label="t" :value="t" />
          </el-select>
        </el-form-item>

        <el-form-item label="审核状态">
          <el-select v-model="query.auditStatus" class="filter-select" placeholder="全部状态" clearable>
            <el-option label="待审核" value="pending" />
            <el-option label="已通过" value="approved" />
            <el-option label="已驳回" value="rejected" />
          </el-select>
        </el-form-item>

        <el-form-item v-if="false" label="接诊状态">
          <el-select v-model="query.onlineStatus" class="filter-select" placeholder="全部状态" clearable>
            <el-option label="接诊中" value="online" />
            <el-option label="已停诊" value="offline" />
          </el-select>
        </el-form-item>

        <el-form-item class="filter-actions">
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </section>

    <!-- 医生列表 -->
    <section class="panel table-panel">
      <div class="panel-head">
        <h3 class="panel-title">
          {{ isAdmin ? '医生审核列表' : '本院医生' }}
          <span class="panel-count">共 {{ total }} 位</span>
        </h3>
        <div class="panel-actions">
          <el-button class="btn-plain" @click="refreshAll">刷新</el-button>
          <el-button type="primary" @click="openCreate">新增医生</el-button>
        </div>
      </div>

      <el-table
        v-loading="loading"
        :data="list"
        row-key="id"
        class="doctor-table"
        :border="false"
      >
        <el-table-column label="医生" min-width="196">
          <template #default="{ row }">
            <div class="doctor-cell">
              <div class="avatar" :style="avatarStyle(row)">{{ firstChar(row.name) }}</div>
              <div class="doctor-meta">
                <p class="doctor-name">
                  {{ row.name }}
                  <span v-if="row.blacklisted" class="doctor-flag">已拉黑</span>
                </p>
                <p class="doctor-sub">{{ row.gender }} · {{ row.age }} 岁 · {{ row.licenseNo }}</p>
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column v-if="isAdmin" prop="hospital" label="所属医院" min-width="150" show-overflow-tooltip />

        <el-table-column prop="dept" label="科室" width="98" />
        <el-table-column prop="title" label="职称" width="104" />

        <el-table-column v-if="false" label="从业年限" width="86" align="center">
          <template #default="{ row }">
            <span class="cell-text">{{ row.years }} 年</span>
          </template>
        </el-table-column>

        <el-table-column label="挂号费" width="82" align="right">
          <template #default="{ row }">
            <span class="fee">¥{{ row.fee }}</span>
          </template>
        </el-table-column>

        <el-table-column label="审核状态" width="92" align="center">
          <template #default="{ row }">
            <span class="pill" :class="auditClass(row.auditStatus)">{{ auditLabel(row.auditStatus) }}</span>
          </template>
        </el-table-column>

        <el-table-column v-if="false" label="接诊状态" width="92" align="center">
          <template #default="{ row }">
            <span class="pill" :class="onlineClass(row)">{{ onlineLabel(row) }}</span>
          </template>
        </el-table-column>

        <el-table-column v-if="false" label="排班状态" width="104" align="center">
          <template #default="{ row }">
            <span class="pill" :class="scheduleClass(row)">{{ scheduleLabel(row) }}</span>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="182" fixed="right">
          <template #default="{ row }">
            <div class="row-actions">
              <button class="link-btn is-success" @click="openEdit(row)">编辑</button>
              <button
                v-if="row.auditStatus === 'approved'"
                class="link-btn"
                @click="goSchedule(row)"
              >排班</button>
              <button class="link-btn is-muted" @click="openDetail(row)">详情</button>
            </div>
          </template>
        </el-table-column>

        <template #empty>
          <div class="empty">
            <div class="empty-icon">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round">
                <circle cx="10.5" cy="10.5" r="6.5" />
                <path d="M15.5 15.5L21 21" />
              </svg>
            </div>
            <p class="empty-title">没有找到符合条件的医生</p>
            <p class="empty-sub">换个筛选条件试试，或者直接新增一位医生</p>
          </div>
        </template>
      </el-table>

      <div class="panel-foot">
        <el-pagination
          v-model:current-page="pagination.page"
          v-model:page-size="pagination.pageSize"
          :page-sizes="[10, 20, 50]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          background
          @current-change="loadList"
          @size-change="handleSizeChange"
        />
      </div>
    </section>

    <!-- 新增 / 编辑 -->
    <el-dialog
      v-model="dialog.visible"
      :title="dialog.title"
      width="680px"
      class="doctor-dialog"
      :close-on-click-modal="false"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="86px" class="doctor-form">
        <div class="form-grid">
          <el-form-item label="医生姓名" prop="name">
            <el-input v-model="form.name" placeholder="请输入医生姓名" maxlength="20" />
          </el-form-item>

          <el-form-item label="性别" prop="gender">
            <el-radio-group v-model="form.gender">
              <el-radio value="男">男</el-radio>
              <el-radio value="女">女</el-radio>
            </el-radio-group>
          </el-form-item>

          <el-form-item v-if="false" label="年龄" prop="age">
            <el-input-number v-model="form.age" :min="22" :max="80" controls-position="right" style="width: 100%" />
          </el-form-item>

          <el-form-item label="手机号" prop="phone">
            <el-input v-model="form.phone" :placeholder="form.id ? '医生端登录手机号' : '用于登录医生端'" maxlength="11" />
          </el-form-item>

          <el-form-item v-if="!form.id" label="初始密码" prop="initialPassword">
            <el-input v-model="form.initialPassword" type="password" show-password autocomplete="new-password" maxlength="20" placeholder="设置 8-20 位密码，通过安全渠道告知医生" />
          </el-form-item>

          <el-form-item label="执业证号" prop="licenseNo">
            <el-input v-model="form.licenseNo" placeholder="如 1102****0031" maxlength="24" />
          </el-form-item>

          <el-form-item v-if="!isHospital" label="所属医院" prop="hospital" class="span-2">
            <el-select v-model="form.hospital" filterable placeholder="请选择所属医院" :disabled="isHospital" style="width: 100%">
              <el-option v-for="h in HOSPITALS" :key="h" :label="h" :value="h" />
            </el-select>
          </el-form-item>

          <el-form-item label="科室" prop="dept">
            <el-select
              v-model="form.dept"
              filterable
              allow-create
              default-first-option
              placeholder="选择或输入科室"
              style="width: 100%"
            >
              <el-option v-for="d in DEPTS" :key="d" :label="d" :value="d" />
            </el-select>
          </el-form-item>

          <el-form-item label="职称" prop="title">
            <el-select v-model="form.title" placeholder="请选择职称" style="width: 100%">
              <el-option v-for="t in TITLES" :key="t" :label="t" :value="t" />
            </el-select>
          </el-form-item>

          <el-form-item v-if="false" label="从业年限" prop="years">
            <el-input-number v-model="form.years" :min="0" :max="60" controls-position="right" style="width: 100%" />
          </el-form-item>

          <el-form-item label="挂号费" prop="fee">
            <el-input-number v-model="form.fee" :min="0" :max="500" :step="5" controls-position="right" style="width: 100%" />
          </el-form-item>

          <el-form-item label="擅长" prop="goodAt" class="span-2">
            <el-input v-model="form.goodAt" placeholder="多个擅长用顿号分隔，如：痤疮、湿疹、敏感肌修复" maxlength="60" show-word-limit />
          </el-form-item>

          <el-form-item label="医生简介" prop="intro" class="span-2">
            <el-input
              v-model="form.intro"
              type="textarea"
              :rows="3"
              maxlength="200"
              show-word-limit
              placeholder="简单介绍从业经历与诊疗特色，会展示在医生详情页"
            />
          </el-form-item>
        </div>

        <p v-if="!form.id" class="form-tip">
          提交后医生进入「待审核」状态，需平台审核通过并上线后才可被患者预约。
        </p>
      </el-form>

      <template #footer>
        <el-button @click="dialog.visible = false">取消</el-button>
        <el-button type="primary" :loading="dialog.saving" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>

    <!-- 医生详情 -->
    <el-drawer v-model="drawer.visible" title="医生详情" size="480px" class="doctor-drawer">
      <div v-if="drawer.row.id" class="detail">
        <div class="detail-head">
          <div class="detail-avatar" :style="avatarStyle(drawer.row)">{{ firstChar(drawer.row.name) }}</div>
          <div class="detail-main">
            <p class="detail-name">{{ drawer.row.name }}</p>
            <p class="detail-sub">{{ drawer.row.hospital }} · {{ drawer.row.dept }} · {{ drawer.row.title }}</p>
            <div class="detail-tags">
              <span class="pill" :class="auditClass(drawer.row.auditStatus)">{{ auditLabel(drawer.row.auditStatus) }}</span>
              <span class="pill" :class="onlineClass(drawer.row)">{{ onlineLabel(drawer.row) }}</span>
<span v-if="false" class="pill is-plain">好评率 {{ drawer.row.goodRate }}%</span>
            </div>
          </div>
        </div>

        <el-alert
          v-if="drawer.row.rejectReason"
          class="detail-alert"
          type="error"
          :closable="false"
          show-icon
          :title="'驳回原因：' + drawer.row.rejectReason"
        />

        <el-descriptions :column="1" border size="small" class="detail-desc">
          <el-descriptions-item label="医生编号">{{ drawer.row.id }}</el-descriptions-item>
          <el-descriptions-item v-if="false" label="性别 / 年龄">{{ drawer.row.gender }} · {{ drawer.row.age }} 岁</el-descriptions-item>
          <el-descriptions-item label="执业证号">{{ drawer.row.licenseNo }}</el-descriptions-item>
          <el-descriptions-item label="所属医院">{{ drawer.row.hospital }}</el-descriptions-item>
          <el-descriptions-item label="科室 / 职称">{{ drawer.row.dept }} · {{ drawer.row.title }}</el-descriptions-item>
          <el-descriptions-item v-if="false" label="从业年限">{{ drawer.row.years }} 年</el-descriptions-item>
          <el-descriptions-item label="挂号费">¥{{ drawer.row.fee }}</el-descriptions-item>
          <el-descriptions-item v-if="false" label="今日预约">{{ drawer.row.todayAppt }} 人</el-descriptions-item>
          <el-descriptions-item label="擅长">{{ drawer.row.goodAt || '未填写' }}</el-descriptions-item>
          <el-descriptions-item label="简介">{{ drawer.row.intro || '未填写' }}</el-descriptions-item>
          <el-descriptions-item label="注册时间">{{ drawer.row.createTime || '—' }}</el-descriptions-item>
          <el-descriptions-item label="审核时间">{{ drawer.row.auditTime || '—' }}</el-descriptions-item>
        </el-descriptions>

        <!-- 出诊排班 -->
        <div class="detail-section">
          <div class="detail-section-head">
            <span>出诊排班</span>
            <el-button
              v-if="isHospital && drawer.row.auditStatus === 'approved'"
              link
              type="primary"
              @click="scheduleFromDetail"
            >去排班 →</el-button>
          </div>
          <div class="week-strip">
            <div class="week-cell" v-for="(d, i) in drawerWeek" :key="i" :class="{ on: d.on }">
              <span class="wc-day">{{ d.label }}</span>
              <span class="wc-date">{{ d.date }}</span>
              <span class="wc-state">{{ d.on ? '出诊' : '停诊' }}</span>
            </div>
          </div>
          <p class="detail-hint">
            本周出诊 {{ drawerWeekCount }} 天 · 排班状态：{{ scheduleLabel(drawer.row) }}
          </p>
        </div>

        <!-- 停诊与替诊 -->
        <div class="detail-section">
          <div class="detail-section-head">
            <span>停诊与替诊</span>
            <el-button v-if="isHospital" size="small" plain @click="openStopRequest">提交停诊申请</el-button>
          </div>
          <p v-if="stopRecordsOf(drawer.row.id).length === 0" class="detail-hint">
            暂无停诊 / 替诊记录
          </p>
          <div v-else class="stop-list">
            <div class="stop-item" v-for="(r, i) in stopRecordsOf(drawer.row.id)" :key="i">
              <div class="stop-top">
                <span class="stop-range">{{ r.range }}</span>
                <span class="pill is-pending">{{ r.status }}</span>
              </div>
              <div class="stop-sub">原因：{{ r.reason }} · 替诊医生：{{ r.cover || '未指定' }}</div>
            </div>
          </div>
        </div>
      </div>

      <template #footer>
        <el-button @click="drawer.visible = false">关闭</el-button>
        <el-button type="primary" @click="editFromDetail">编辑</el-button>

        <!-- 待审核：平台管理员可通过 / 驳回 -->
        <el-button
          v-if="isAdmin && drawer.row.auditStatus === 'pending'"
          type="success"
          @click="approveFromDetail"
        >通过</el-button>
        <el-button
          v-if="isAdmin && drawer.row.auditStatus === 'pending'"
          type="warning"
          plain
          @click="rejectFromDetail"
        >驳回</el-button>

        <!-- 已通过：上线/下线、停诊/恢复坐诊 -->
        <el-button
          v-if="drawer.row.auditStatus === 'approved'"
          :type="drawer.row.onlineStatus === 'online' ? 'warning' : 'success'"
          plain
          @click="toggleFromDetail"
        >
          {{ drawer.row.onlineStatus === 'online' ? (isHospital ? '停诊' : '下线') : (isHospital ? '恢复坐诊' : '上线') }}
        </el-button>

        <!-- 平台管理员可拉黑 / 解除 -->
        <el-button v-if="isAdmin" plain @click="blacklistFromDetail">
          {{ drawer.row.blacklisted ? '解除拉黑' : '拉黑' }}
        </el-button>

        <el-button type="danger" @click="deleteFromDetail">删除</el-button>
      </template>
    </el-drawer>

    <!-- 停诊申请（医院管理员） -->
    <el-dialog
      v-model="stopDialog.visible"
      title="提交停诊申请"
      width="520px"
      class="doctor-dialog"
      :close-on-click-modal="false"
      destroy-on-close
    >
      <el-form label-width="86px" class="doctor-form">
        <el-form-item label="医生">
          <el-input :model-value="stopDialog.doctorName" disabled />
        </el-form-item>
        <el-form-item label="停诊时间">
          <el-date-picker
            v-model="stopDialog.range"
            type="daterange"
            value-format="YYYY-MM-DD"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="停诊原因">
          <el-input
            v-model="stopDialog.reason"
            type="textarea"
            :rows="3"
            maxlength="120"
            show-word-limit
            placeholder="如：外出进修、身体原因等，会同步到平台审核"
          />
        </el-form-item>
        <el-form-item label="替诊医生">
          <el-select v-model="stopDialog.cover" filterable clearable placeholder="可不指定" style="width: 100%">
            <el-option
              v-for="d in coverOptions"
              :key="d.id"
              :label="d.name + '（' + d.dept + ' · ' + d.title + '）'"
              :value="d.name"
            />
          </el-select>
        </el-form-item>
        <p class="form-tip">提交后进入「待平台复核」，复核通过前医生排班保持不变。</p>
      </el-form>
      <template #footer>
        <el-button @click="stopDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="submitStopRequest">提交申请</el-button>
      </template>
    </el-dialog>
  </div>
  </el-config-provider>
</template>

<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../utils/request'
import { useRouter } from 'vue-router'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import {
  HOSPITALS,
  DEPTS,
  TITLES,
  fetchDoctorStats,
  fetchDoctorPage,
  saveDoctor,
  auditDoctor,
  setDoctorOnline,
  setDoctorBlacklist,
  deleteDoctor
} from '../api/doctor.js'

/* ---------------- 身份 ---------------- */
const role = localStorage.getItem('adminRole') || 'admin'
const isAdmin = role === 'admin'
const isHospital = role === 'hospital'
const currentHospital = localStorage.getItem('adminName') || '本院'
const appRouter = useRouter()

/* ---------------- 状态 ---------------- */
const loading = ref(false)
const total = ref(0)
const list = ref([])

const query = reactive({ keyword: '', dept: '', title: '', auditStatus: '', onlineStatus: '' })
const pagination = reactive({ page: 1, pageSize: 10 })

const stats = ref({
  total: 0, pending: 0, approved: 0, rejected: 0,
  online: 0, offline: 0, passRate: '—', todayNew: 0, todayAppt: 0
})

/* ---------------- 概览卡片 ---------------- */
const ICONS = {
  clock: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"><circle cx="12" cy="12" r="9"/><path d="M12 7.4v4.8l3.2 1.9"/></svg>',
  user: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"><circle cx="9" cy="7" r="3.2"/><path d="M3.6 19v-1.4a4 4 0 0 1 4-4h2.8a4 4 0 0 1 4 4V19"/><path d="M17.8 11.6l1.7 1.7 3-3.2"/></svg>',
  alert: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"><path d="M12 3.6l8.3 14.3H3.7L12 3.6z"/><path d="M12 9.1v4.1"/><circle cx="12" cy="15.7" r=".95" fill="currentColor" stroke="none"/></svg>',
  chart: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"><path d="M3.8 19.6V5.4"/><path d="M3.8 19.6h16.4"/><path d="M8 16.4v-3.1"/><path d="M12 16.4v-6.3"/><path d="M16 16.4v-4.6"/></svg>',
  pulse: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"><path d="M2.8 12h3.4l1.9-3.2 3.1 6.4 2.3-4.2h6.7"/><circle cx="12" cy="12" r="9.4" opacity=".28"/></svg>'
}

const statCards = computed(function () {
  const s = stats.value
  if (isHospital) {
    return [
      { label: '本院医生', value: s.total, foot: currentHospital, tone: 'muted', icon: ICONS.user },
      { label: '正在坐诊', value: s.online, foot: '停诊 ' + s.offline + ' 人', tone: 'muted', icon: ICONS.pulse },
      { label: '待平台审核', value: s.pending, foot: '审核通过后才能接诊', tone: 'warn', icon: ICONS.clock },
      { label: '今日预约', value: s.todayAppt, foot: '本院全部医生合计', tone: 'up', icon: ICONS.chart }
    ]
  }
  return [
    { label: '待审核医生', value: s.pending, foot: '近三天新增 ' + s.todayNew + ' 人', tone: 'warn', icon: ICONS.clock },
    { label: '已通过医生', value: s.approved, foot: '其中接诊中 ' + s.online + ' 人', tone: 'up', icon: ICONS.user },
    { label: '已驳回', value: s.rejected, foot: '需医生重新提交材料', tone: 'down', icon: ICONS.alert },
    { label: '审核通过率', value: s.passRate, foot: '按已审核样本计算', tone: 'up', icon: ICONS.chart }
  ]
})

/* ---------------- 展示辅助 ---------------- */
const AUDIT_TEXT = { pending: '待审核', approved: '已通过', rejected: '已驳回' }
const AUDIT_CLASS = { pending: 'is-pending', approved: 'is-approved', rejected: 'is-rejected' }

function auditLabel(status) {
  return AUDIT_TEXT[status] || '—'
}
function auditClass(status) {
  return AUDIT_CLASS[status] || 'is-offline'
}
function onlineLabel(row) {
  if (row.blacklisted) return '已拉黑'
  if (row.auditStatus !== 'approved') return '未开通'
  if (row.onlineStatus === 'online') return isHospital ? '坐诊中' : '接诊中'
  return isHospital ? '已停诊' : '已下线'
}
function onlineClass(row) {
  if (row.blacklisted) return 'is-black'
  if (row.auditStatus !== 'approved') return 'is-offline'
  return row.onlineStatus === 'online' ? 'is-online' : 'is-offline'
}

const AVATAR_COLORS = [
  ['#7BC947', '#95DF62'],
  ['#4FB96A', '#8AD98F'],
  ['#3FA78F', '#7FCDBC'],
  ['#5BA829', '#9BD05A'],
  ['#48B37C', '#8AD9A9']
]
function avatarStyle(row) {
  const name = String(row.name || '医')
  const code = name.charCodeAt(0)
  const pair = AVATAR_COLORS[code % AVATAR_COLORS.length]
  return { background: 'linear-gradient(135deg, ' + pair[0] + ', ' + pair[1] + ')' }
}
function firstChar(name) {
  return String(name || '医').slice(0, 1)
}
function formatNum(value) {
  if (typeof value === 'number') return value.toLocaleString('zh-CN')
  return value === undefined || value === null || value === '' ? '—' : String(value)
}

/* ---------------- 数据加载 ---------------- */
async function loadStats() {
  try {
    const data = await fetchDoctorStats({ role, hospital: currentHospital })
    stats.value = data
  } catch (e) {
    ElMessage.error('概览数据加载失败')
  }
}

async function loadList() {
  loading.value = true
  try {
    const res = await fetchDoctorPage({
      role,
      hospital: currentHospital,
      keyword: query.keyword.trim(),
      dept: query.dept,
      title: query.title,
      auditStatus: query.auditStatus,
      onlineStatus: query.onlineStatus,
      page: pagination.page,
      pageSize: pagination.pageSize
    })
    list.value = res.list
    total.value = res.total
  } catch (e) {
    ElMessage.error('医生列表加载失败，请稍后重试')
  } finally {
    loading.value = false
  }
}

async function refreshAll() {
  await Promise.all([loadList(), loadStats(), loadAllDoctors()])
}

function handleSearch() {
  pagination.page = 1
  loadList()
}

function handleReset() {
  query.keyword = ''
  query.dept = ''
  query.title = ''
  query.auditStatus = ''
  query.onlineStatus = ''
  pagination.page = 1
  loadList()
}

function handleSizeChange() {
  pagination.page = 1
  loadList()
}

/* ---------------- 审核 / 上下线 / 黑名单 / 删除 ---------------- */
async function handleApprove(row) {
  try {
    await ElMessageBox.confirm(
      '通过后「' + row.name + '」获得接诊资格，再上线即可被患者预约。',
      '通过审核',
      { confirmButtonText: '确认通过', cancelButtonText: '再想想', type: 'success' }
    )
  } catch (e) {
    return
  }
  try {
    await auditDoctor(row.id, 'approved')
    ElMessage.success('已通过「' + row.name + '」的入驻审核')
    await refreshAll()
  } catch (e) {
    ElMessage.error(e && e.message ? e.message : '操作失败，请稍后重试')
  }
}

async function handleReject(row) {
  let reason = ''
  try {
    const res = await ElMessageBox.prompt(
      '驳回原因会同步到医生端，请写清楚需要补充的材料。',
      '驳回审核',
      {
        confirmButtonText: '确认驳回',
        cancelButtonText: '取消',
        inputPlaceholder: '如：执业证照片模糊，请重新上传',
        inputValidator: function (val) {
          return val && val.trim() ? true : '请填写驳回原因'
        }
      }
    )
    reason = res.value
  } catch (e) {
    return
  }
  try {
    await auditDoctor(row.id, 'rejected', reason.trim())
    ElMessage.success('已驳回，原因已同步给医生')
    await refreshAll()
  } catch (e) {
    ElMessage.error(e && e.message ? e.message : '操作失败，请稍后重试')
  }
}

async function toggleOnline(row) {
  const goingOnline = row.onlineStatus !== 'online'
  const action = isHospital ? (goingOnline ? '恢复坐诊' : '停诊') : (goingOnline ? '上线' : '下线')
  try {
    await ElMessageBox.confirm(
      goingOnline
        ? '确定要' + action + '「' + row.name + '」吗？' + action + '后患者可以正常预约。'
        : '确定要' + action + '「' + row.name + '」吗？' + action + '后将不再接受新的预约。',
      action,
      { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }
    )
  } catch (e) {
    return
  }
  try {
    await setDoctorOnline(row.id, goingOnline ? 'online' : 'offline')
    ElMessage.success(row.name + ' 已' + action)
    await refreshAll()
  } catch (e) {
    ElMessage.error(e && e.message ? e.message : '操作失败，请稍后重试')
  }
}

async function handleMore(command, row) {
  if (command === 'blacklist') {
    try {
      await ElMessageBox.confirm(
        '拉黑后「' + row.name + '」会立即下线且无法被预约，请谨慎操作。',
        '加入黑名单',
        { confirmButtonText: '确认拉黑', cancelButtonText: '取消', type: 'warning' }
      )
    } catch (e) {
      return
    }
    try {
      await setDoctorBlacklist(row.id, true)
      ElMessage.success('已将「' + row.name + '」加入黑名单')
      await refreshAll()
    } catch (e) {
      ElMessage.error(e && e.message ? e.message : '操作失败，请稍后重试')
    }
    return
  }

  if (command === 'unblacklist') {
    try {
      await ElMessageBox.confirm('解除后该医生可重新上线接诊。', '解除黑名单', {
        confirmButtonText: '确认解除', cancelButtonText: '取消', type: 'warning'
      })
    } catch (e) {
      return
    }
    try {
      await setDoctorBlacklist(row.id, false)
      ElMessage.success('已解除「' + row.name + '」的黑名单')
      await refreshAll()
    } catch (e) {
      ElMessage.error(e && e.message ? e.message : '操作失败，请稍后重试')
    }
    return
  }

  if (command === 'delete') {
    try {
      await ElMessageBox.confirm(
        '删除后该医生的排班与预约记录将无法恢复，确定删除「' + row.name + '」吗？',
        '删除医生',
        { confirmButtonText: '确认删除', cancelButtonText: '取消', type: 'error' }
      )
    } catch (e) {
      return
    }
    try {
      await deleteDoctor(row.id)
      ElMessage.success('已删除「' + row.name + '」')
      if (list.value.length === 1 && pagination.page > 1) pagination.page -= 1
      await refreshAll()
    } catch (e) {
      ElMessage.error(e && e.message ? e.message : '操作失败，请稍后重试')
    }
  }
}

/* ---------------- 新增 / 编辑 ---------------- */
const dialog = reactive({ visible: false, title: '新增医生', saving: false })
const formRef = ref(null)

function blankForm() {
  return {
    id: null,
    accountId: null,
    origPhone: '',
    name: '',
    gender: '男',
    age: 35,
    phone: '',
    initialPassword: '',
    licenseNo: '',
    hospital: isHospital ? currentHospital : '',
    dept: '',
    title: '',
    years: 5,
    fee: 30,
    goodAt: '',
    intro: ''
  }
}

const form = reactive(blankForm())

const rules = {
  initialPassword: [{
    validator: (_rule, value, callback) => {
      if (!form.id && (!value || value.length < 8 || value.length > 20)) {
        callback(new Error('请设置 8-20 位初始密码'))
      } else {
        callback()
      }
    },
    trigger: 'blur'
  }],
  name: [
    { required: true, message: '请输入医生姓名', trigger: 'blur' },
    { min: 2, max: 20, message: '姓名长度为 2-20 个字符', trigger: 'blur' }
  ],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  licenseNo: [{ required: true, message: '请输入执业证号', trigger: 'blur' }],
  hospital: [{ required: true, message: '请选择所属医院', trigger: 'change' }],
  dept: [{ required: true, message: '请选择或输入科室', trigger: 'change' }],
  title: [{ required: true, message: '请选择职称', trigger: 'change' }],
  years: [],
  fee: [{ required: true, message: '请填写挂号费', trigger: 'change' }]
}

function clearValidate() {
  nextTick(function () {
    if (formRef.value) formRef.value.clearValidate()
  })
}

function openCreate() {
  Object.assign(form, blankForm())
  dialog.title = isHospital ? '新增本院医生' : '新增医生'
  dialog.visible = true
  clearValidate()
}

async function openEdit(row) {
  Object.assign(form, {
    id: row.id,
    accountId: row.accountId || null,
    phone: '',
    origPhone: '',
    name: row.name,
    gender: row.gender,
    age: row.age,
    phone: '',
    licenseNo: row.licenseNo,
    hospital: row.hospital,
    dept: row.dept,
    title: row.title,
    years: row.years,
    fee: row.fee,
    goodAt: row.goodAt,
    intro: row.intro
  })
  if (form.accountId) {
    try {
      const phone = await http.get('/auth/admin/accounts/' + form.accountId + '/phone', { silent: true })
      form.phone = phone || ''
    } catch (e) {
      form.phone = ''
    }
  }
  form.origPhone = form.phone
  dialog.title = '编辑医生信息'
  dialog.visible = true
  clearValidate()
}

async function submitForm() {
  if (!formRef.value) return
  let valid = false
  try {
    await formRef.value.validate()
    valid = true
  } catch (e) {
    valid = false
  }
  if (!valid) return

  dialog.saving = true
  try {
    const res = await saveDoctor(Object.assign({}, form))
    form.initialPassword = ''
    dialog.visible = false
    ElMessage.success(res.created ? '已提交，医生进入待审核状态' : '医生信息已更新')
    await refreshAll()
  } catch (e) {
    ElMessage.error(e && e.message ? e.message : '保存失败，请稍后重试')
  } finally {
    dialog.saving = false
  }
}

/* ---------------- 详情 ---------------- */
const drawer = reactive({ visible: false, row: {} })
function openDetail(row) {
  drawer.row = row
  drawer.visible = true
}

/* ---------------- 详情抽屉里的操作：先关抽屉，再调用原方法 ---------------- */
function editFromDetail() {
  const row = drawer.row
  drawer.visible = false
  openEdit(row)
}

function approveFromDetail() {
  const row = drawer.row
  drawer.visible = false
  handleApprove(row)
}

function rejectFromDetail() {
  const row = drawer.row
  drawer.visible = false
  handleReject(row)
}

function toggleFromDetail() {
  const row = drawer.row
  drawer.visible = false
  toggleOnline(row)
}

function blacklistFromDetail() {
  const row = drawer.row
  drawer.visible = false
  handleMore(row.blacklisted ? 'unblacklist' : 'blacklist', row)
}

function deleteFromDetail() {
  const row = drawer.row
  drawer.visible = false
  handleMore('delete', row)
}

/* ---------------- 排班状态 / 跳转排班 ---------------- */
function scheduleLabel(row) {
  if (row.blacklisted) return '已停诊'
  if (row.auditStatus !== 'approved') return '待复核'
  return row.onlineStatus === 'online' ? '已放号' : '已停诊'
}

function scheduleClass(row) {
  if (row.blacklisted) return 'is-black'
  if (row.auditStatus !== 'approved') return 'is-pending'
  return row.onlineStatus === 'online' ? 'is-online' : 'is-offline'
}

function goSchedule(row) {
  appRouter.push({ path: '/schedule', query: { dept: row.dept, doctorId: String(row.id) } })
}

function scheduleFromDetail() {
  const row = drawer.row
  drawer.visible = false
  goSchedule(row)
}

/* ---------------- 出诊排班预览（详情抽屉） ---------------- */
const WEEK_LABELS = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']

const drawerWeek = computed(function () {
  const row = drawer.row
  const seed = Number(row && row.id) || 1
  const today = new Date()
  const result = []
  for (let i = 0; i < 7; i++) {
    const d = new Date(today)
    d.setDate(d.getDate() + i)
    const m = d.getMonth() + 1
    const day = d.getDate()
    const on = row.auditStatus === 'approved' && !row.blacklisted && (seed + i) % 3 !== 0
    result.push({
      label: i === 0 ? '今天' : WEEK_LABELS[d.getDay()],
      date: (m < 10 ? '0' + m : m) + '-' + (day < 10 ? '0' + day : day),
      on: on
    })
  }
  return result
})

const drawerWeekCount = computed(function () {
  return drawerWeek.value.filter(function (d) { return d.on }).length
})

/* ---------------- 停诊与替诊（医院管理员） ---------------- */
const allDoctors = ref([])

async function loadAllDoctors() {
  try {
    const res = await fetchDoctorPage({
      role: role,
      hospital: currentHospital,
      auditStatus: 'approved',
      page: 1,
      pageSize: 100
    })
    allDoctors.value = res.list || []
  } catch (e) {
    /* 仅用于替诊医生下拉，失败不打断页面 */
  }
}

const stopRecords = reactive({})

function stopRecordsOf(id) {
  return stopRecords[id] || []
}

const stopDialog = reactive({
  visible: false,
  doctorId: null,
  doctorName: '',
  doctorDept: '',
  range: [],
  reason: '',
  cover: ''
})

const coverOptions = computed(function () {
  return allDoctors.value.filter(function (d) {
    return d.dept === stopDialog.doctorDept && d.id !== stopDialog.doctorId
  })
})

function openStopRequest() {
  const row = drawer.row
  stopDialog.doctorId = row.id
  stopDialog.doctorName = row.name
  stopDialog.doctorDept = row.dept
  stopDialog.range = []
  stopDialog.reason = ''
  stopDialog.cover = ''
  drawer.visible = false
  stopDialog.visible = true
}

function submitStopRequest() {
  if (!stopDialog.range || stopDialog.range.length !== 2) {
    ElMessage.warning('请选择停诊时间')
    return
  }
  const reason = (stopDialog.reason || '').trim()
  if (!reason) {
    ElMessage.warning('请填写停诊原因')
    return
  }
  const id = stopDialog.doctorId
  if (!stopRecords[id]) stopRecords[id] = []
  stopRecords[id].unshift({
    range: stopDialog.range[0] + ' 至 ' + stopDialog.range[1],
    reason: reason,
    cover: stopDialog.cover || '',
    status: '待平台复核'
  })
  stopDialog.visible = false
  ElMessage.success('停诊申请已提交，等待平台复核')
}

onMounted(function () {
  refreshAll()
})
</script>

<style>
/* 说明：本页样式全部以 .doctor-page / .doctor-dialog / .doctor-drawer 为前缀，
   Element Plus 主题变量也只在 .doctor-page 内生效，不会影响后台其他页面。 */
.doctor-page {
  --el-color-primary: #7BC947;
  --el-color-primary-light-3: #9ed678;
  --el-color-primary-light-5: #bae4a2;
  --el-color-primary-light-7: #d6efc8;
  --el-color-primary-light-8: #e4f5da;
  --el-color-primary-light-9: #f0fdf4;
  --el-color-primary-dark-2: #5BA829;
  --el-border-radius-base: 10px;

  margin: -20px;
  padding: 20px;
  min-height: calc(100vh - 60px);
  box-sizing: border-box;
  background: #F5F7FA;
  color: #1E293B;
  font-family: -apple-system, BlinkMacSystemFont, 'PingFang SC', 'Microsoft YaHei', sans-serif;
}

/* ---------- 概览卡片 ---------- */
.doctor-page .stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
  margin-bottom: 16px;
}

.doctor-page .stat-card {
  background: #FFFFFF;
  border: 1px solid #EAF0F4;
  border-radius: 16px;
  padding: 18px 20px 16px;
  box-shadow: 0 1px 3px rgba(16, 24, 40, 0.04);
  transition: box-shadow 0.2s, transform 0.2s;
}

.doctor-page .stat-card:hover {
  box-shadow: 0 8px 22px rgba(16, 24, 40, 0.08);
  transform: translateY(-1px);
}

.doctor-page .stat-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.doctor-page .stat-main {
  min-width: 0;
}

.doctor-page .stat-label {
  margin: 0;
  font-size: 13px;
  color: #64748B;
}

.doctor-page .stat-value {
  margin: 6px 0 0;
  font-size: 28px;
  font-weight: 700;
  line-height: 1.15;
  color: #0F172A;
  font-variant-numeric: tabular-nums;
}

.doctor-page .stat-icon {
  width: 42px;
  height: 42px;
  flex: 0 0 42px;
  border-radius: 12px;
  background: #F0FDF4;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #5BA829;
}

.doctor-page .stat-icon svg {
  width: 22px;
  height: 22px;
}

.doctor-page .stat-foot {
  margin: 10px 0 0;
  font-size: 12px;
  color: #94A3B8;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.doctor-page .stat-foot.is-up { color: #059669; }
.doctor-page .stat-foot.is-warn { color: #D97706; }
.doctor-page .stat-foot.is-down { color: #DC2626; }

/* ---------- 面板 ---------- */
.doctor-page .panel {
  background: #FFFFFF;
  border: 1px solid #EAF0F4;
  border-radius: 16px;
  box-shadow: 0 1px 3px rgba(16, 24, 40, 0.04);
}

.doctor-page .filter-panel {
  padding: 18px 20px 4px;
  margin-bottom: 16px;
}

.doctor-page .filter-form .el-form-item {
  margin-right: 18px;
  margin-bottom: 14px;
}

.doctor-page .filter-form .el-form-item__label {
  font-size: 13px;
  color: #64748B;
}

.doctor-page .filter-input { width: 230px; }
.doctor-page .filter-select { width: 140px; }

.doctor-page .filter-actions {
  margin-right: 0;
}

.doctor-page .filter-actions .el-button + .el-button {
  margin-left: 8px;
}

/* ---------- 列表 ---------- */
.doctor-page .table-panel {
  overflow: hidden;
}

.doctor-page .panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
  padding: 16px 20px;
  border-bottom: 1px solid #EEF2F6;
}

.doctor-page .panel-title {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: #0F172A;
  white-space: nowrap;
}

.doctor-page .panel-count {
  padding: 2px 10px;
  border-radius: 999px;
  background: #F1F5F9;
  font-size: 12px;
  font-weight: 400;
  color: #94A3B8;
}

.doctor-page .panel-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.doctor-page .panel-actions .el-button + .el-button {
  margin-left: 0;
}

.doctor-page .doctor-table {
  --el-table-border-color: #F1F5F9;
  --el-table-row-hover-bg-color: #FAFEF7;
  width: 100%;
}

.doctor-page .doctor-table th.el-table__cell {
  background: #FAFBFC;
  color: #94A3B8;
  font-size: 12px;
  font-weight: 600;
  height: 44px;
  border-bottom: 1px solid #EEF2F6;
}

.doctor-page .doctor-table td.el-table__cell {
  font-size: 14px;
  color: #334155;
  padding: 12px 0;
}

.doctor-page .doctor-table .el-table__inner-wrapper::before {
  display: none;
}

/* 医生信息单元格 */
.doctor-page .doctor-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.doctor-page .avatar {
  width: 38px;
  height: 38px;
  flex: 0 0 38px;
  border-radius: 12px;
  color: #FFFFFF;
  font-size: 15px;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 4px 10px rgba(123, 201, 71, 0.24);
}

.doctor-page .doctor-meta {
  min-width: 0;
}

.doctor-page .doctor-name {
  display: flex;
  align-items: center;
  gap: 6px;
  margin: 0;
  font-size: 14px;
  font-weight: 600;
  color: #0F172A;
}

.doctor-page .doctor-flag {
  padding: 1px 6px;
  border-radius: 6px;
  background: #1E293B;
  color: #FFFFFF;
  font-size: 11px;
  font-weight: 500;
}

.doctor-page .doctor-sub {
  margin: 3px 0 0;
  font-size: 12px;
  color: #94A3B8;
}

.doctor-page .cell-text {
  color: #475569;
}

.doctor-page .fee {
  font-weight: 600;
  color: #0F172A;
  font-variant-numeric: tabular-nums;
}

/* 状态标签 */
.doctor-page .pill {
  display: inline-block;
  padding: 3px 10px;
  border-radius: 8px;
  font-size: 12px;
  font-weight: 500;
  line-height: 1.6;
  white-space: nowrap;
}

.doctor-page .pill.is-pending { background: #FEF3C7; color: #B45309; }
.doctor-page .pill.is-approved { background: #DCFCE7; color: #15803D; }
.doctor-page .pill.is-rejected { background: #FEE2E2; color: #B91C1C; }
.doctor-page .pill.is-online { background: #DBEAFE; color: #1D4ED8; }
.doctor-page .pill.is-offline { background: #F1F5F9; color: #64748B; }
.doctor-page .pill.is-black { background: #1E293B; color: #FFFFFF; }
.doctor-page .pill.is-plain { background: #F0FDF4; color: #4D7C0F; }

/* 行内操作 */
.doctor-page .row-actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 2px 12px;
}

.doctor-page .link-btn {
  padding: 0;
  border: none;
  background: none;
  color: #5BA829;
  font-size: 13px;
  font-family: inherit;
  line-height: 1.9;
  cursor: pointer;
  white-space: nowrap;
}

.doctor-page .link-btn:hover { text-decoration: underline; }
.doctor-page .link-btn.is-muted { color: #64748B; }
.doctor-page .link-btn.is-success { color: #059669; }
.doctor-page .link-btn.is-danger { color: #DC2626; }

.doctor-page .link-btn.is-muted:hover { color: #5BA829; text-decoration: none; }

/* 空状态 */
.doctor-page .empty {
  padding: 46px 0 40px;
  text-align: center;
}

.doctor-page .empty-icon {
  width: 56px;
  height: 56px;
  margin: 0 auto 14px;
  border-radius: 16px;
  background: #F5F9F2;
  color: #A9C79A;
  display: flex;
  align-items: center;
  justify-content: center;
}

.doctor-page .empty-icon svg {
  width: 26px;
  height: 26px;
}

.doctor-page .empty-title {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
  color: #475569;
}

.doctor-page .empty-sub {
  margin: 6px 0 0;
  font-size: 12px;
  color: #94A3B8;
}

/* 分页 */
.doctor-page .panel-foot {
  display: flex;
  justify-content: flex-end;
  padding: 14px 20px;
  border-top: 1px solid #EEF2F6;
}

/* ---------- 弹窗 ---------- */
.doctor-page .doctor-dialog.el-dialog {
  border-radius: 16px;
  box-shadow: 0 20px 60px rgba(16, 24, 40, 0.16);
}

.doctor-page .doctor-dialog .el-dialog__header {
  padding: 22px 24px 6px;
  margin-right: 0;
}

.doctor-page .doctor-dialog .el-dialog__title {
  font-size: 17px;
  font-weight: 600;
  color: #0F172A;
}

.doctor-page .doctor-dialog .el-dialog__body {
  padding: 14px 24px 4px;
}

.doctor-page .doctor-dialog .el-dialog__footer {
  padding: 8px 24px 20px;
}

.doctor-page .doctor-form .el-form-item {
  margin-bottom: 18px;
}

.doctor-page .doctor-form .el-form-item__label {
  font-size: 13px;
  color: #64748B;
}

.doctor-page .form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 18px;
}

.doctor-page .form-grid .span-2 {
  grid-column: 1 / -1;
}

.doctor-page .form-tip {
  margin: 0 0 4px;
  padding: 10px 14px;
  border-radius: 10px;
  background: #F0FDF4;
  font-size: 12px;
  line-height: 1.7;
  color: #4D7C0F;
}

/* ---------- 详情抽屉 ---------- */
.doctor-page .doctor-drawer .el-drawer__header {
  margin-bottom: 0;
  padding: 20px 24px 16px;
  border-bottom: 1px solid #EEF2F6;
  color: #0F172A;
  font-size: 16px;
  font-weight: 600;
}

.doctor-page .doctor-drawer .el-drawer__body {
  padding: 20px 24px;
}

.doctor-page .doctor-drawer .el-drawer__footer {
  padding: 12px 24px 20px;
  border-top: 1px solid #EEF2F6;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: flex-end;
}

.doctor-page .detail-head {
  display: flex;
  align-items: center;
  gap: 14px;
  padding-bottom: 16px;
  margin-bottom: 16px;
  border-bottom: 1px solid #F1F5F9;
}

.doctor-page .detail-avatar {
  width: 54px;
  height: 54px;
  flex: 0 0 54px;
  border-radius: 16px;
  color: #FFFFFF;
  font-size: 22px;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 6px 14px rgba(123, 201, 71, 0.26);
}

.doctor-page .detail-main { min-width: 0; }

.doctor-page .detail-name {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  color: #0F172A;
}

.doctor-page .detail-sub {
  margin: 4px 0 0;
  font-size: 12px;
  color: #94A3B8;
}

.doctor-page .detail-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 8px;
}

.doctor-page .detail-alert {
  margin-bottom: 16px;
  border-radius: 10px;
}

.doctor-page .detail-desc .el-descriptions__label {
  width: 96px;
  color: #64748B;
  font-size: 12px;
  background: #FAFBFC;
}

.doctor-page .detail-desc .el-descriptions__content {
  font-size: 13px;
  color: #334155;
  line-height: 1.8;
}

/* ---------- 响应式 ---------- */
@media (max-width: 1400px) {
  .doctor-page .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 900px) {
  .doctor-page .stat-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .doctor-page .filter-input,
  .doctor-page .filter-select {
    width: 100%;
  }

  .doctor-page .filter-form .el-form-item {
    margin-right: 0;
    width: 100%;
  }

  .doctor-page .form-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .doctor-page .doctor-dialog.el-dialog {
    width: 92% !important;
  }
}
/* ---------- 详情：出诊排班 / 停诊与替诊 ---------- */
.doctor-page .detail-section {
  margin-top: 18px;
  padding-top: 14px;
  border-top: 1px dashed #E5EAF0;
}

.doctor-page .detail-section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 10px;
  font-size: 14px;
  font-weight: 600;
  color: #1F2937;
}

.doctor-page .detail-hint {
  margin: 8px 0 0;
  font-size: 12px;
  color: #94A3B8;
}

.doctor-page .week-strip {
  display: grid;
  grid-template-columns: repeat(7, minmax(0, 1fr));
  gap: 6px;
}

.doctor-page .week-cell {
  border: 1px solid #E5EAF0;
  border-radius: 10px;
  padding: 7px 2px;
  text-align: center;
  background: #F8FAFC;
}

.doctor-page .week-cell.on {
  border-color: #BBF7D0;
  background: #F0FDF4;
}

.doctor-page .wc-day { display: block; font-size: 12px; color: #475569; }
.doctor-page .wc-date { display: block; font-size: 11px; color: #94A3B8; }
.doctor-page .wc-state { display: block; font-size: 11px; margin-top: 3px; color: #94A3B8; }
.doctor-page .week-cell.on .wc-state { color: #15803D; }

.doctor-page .stop-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.doctor-page .stop-item {
  border: 1px solid #E5EAF0;
  border-radius: 10px;
  padding: 9px 12px;
  background: #F8FAFC;
}

.doctor-page .stop-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.doctor-page .stop-range { font-size: 13px; font-weight: 600; color: #334155; }
.doctor-page .stop-sub { margin-top: 4px; font-size: 12px; color: #64748B; }
</style>
