<template>
  <div class="blacklist-page">
    <el-row :gutter="16" class="stat-row">
      <el-col :span="6" v-for="s in statCards" :key="s.label">
        <el-card :body-style="{ padding: '18px' }">
          <div class="stat-top">
            <span class="stat-label">{{ s.label }}</span>
            <span class="stat-icon" :style="{ background: s.bg }">{{ s.icon }}</span>
          </div>
          <div class="stat-num">{{ s.value }}</div>
          <div class="stat-sub">{{ s.sub }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-card :body-style="{ padding: '8px 20px 16px' }">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="黑名单管理" name="blacklist">
          <div class="filter-bar">
            <span class="f-label">关键字</span>
            <el-input v-model="blackQuery.keyword" placeholder="昵称 / 手机号 / 姓名 / 原因"
                      style="width: 240px" clearable @keyup.enter="searchBlacklist" />
            <span class="f-label">状态</span>
            <el-select v-model="blackQuery.status" placeholder="全部状态" style="width: 130px" clearable>
              <el-option label="生效中" :value="1" />
              <el-option label="已解除" :value="0" />
            </el-select>
            <el-button type="primary" @click="searchBlacklist">查询</el-button>
            <el-button @click="resetBlacklist">重置</el-button>
            <el-button type="danger" class="add-btn" @click="openAdd">添加黑名单</el-button>
          </div>

          <div class="list-head">
            <span class="list-title">黑名单列表
              <el-tag size="small" type="danger">{{ blackTotal }} 条</el-tag>
            </span>
            <el-button @click="loadAll">刷新</el-button>
          </div>

          <el-table :data="blackList" stripe v-loading="blackLoading">
            <el-table-column label="用户" min-width="200">
              <template #default="scope">
                <div class="user-cell">
                  <span class="avatar danger">{{ userInitial(scope.row) }}</span>
                  <span>
                    <b>{{ scope.row.nickname || '未设置昵称' }}</b>
                    <small class="doc-sub">{{ scope.row.phone || '无手机号' }}</small>
                  </span>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="patientName" label="真实姓名" width="100">
              <template #default="scope">{{ scope.row.patientName || '—' }}</template>
            </el-table-column>
            <el-table-column prop="violationCount" label="累计违约" width="90" align="center" />
            <el-table-column prop="reason" label="加入原因" min-width="220" show-overflow-tooltip />
            <el-table-column label="生效时间" width="160">
              <template #default="scope">{{ formatTime(scope.row.startAt) }}</template>
            </el-table-column>
            <el-table-column label="到期时间" width="160">
              <template #default="scope">{{ formatTime(scope.row.endAt) }}</template>
            </el-table-column>
            <el-table-column label="状态" width="100">
              <template #default="scope">
                <el-tag :type="statusTagType(scope.row)" size="small">{{ statusText(scope.row) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="100" fixed="right">
              <template #default="scope">
                <el-button v-if="scope.row.active" link type="success" size="small"
                           @click="onRelease(scope.row)">解除</el-button>
                <span v-else class="muted-text">—</span>
              </template>
            </el-table-column>
            <template #empty>
              <el-empty description="暂无黑名单数据" :image-size="70" />
            </template>
          </el-table>

          <div class="page-wrap">
            <el-pagination background layout="total, prev, pager, next"
                           :total="blackTotal" :page-size="blackQuery.pageSize"
                           v-model:current-page="blackQuery.pageNum"
                           @current-change="loadBlacklist" />
          </div>
        </el-tab-pane>

        <el-tab-pane label="违约记录" name="violation">
          <div class="filter-bar">
            <span class="f-label">关键字</span>
            <el-input v-model="violationQuery.keyword" placeholder="预约单号 / 昵称 / 手机号 / 医院"
                      style="width: 260px" clearable @keyup.enter="searchViolation" />
            <span class="f-label">状态</span>
            <el-select v-model="violationQuery.status" placeholder="全部状态" style="width: 130px" clearable>
              <el-option label="有效" :value="1" />
              <el-option label="已撤销" :value="0" />
            </el-select>
            <el-button type="primary" @click="searchViolation">查询</el-button>
            <el-button @click="resetViolation">重置</el-button>
          </div>

          <div class="list-head">
            <span class="list-title">违约记录
              <el-tag size="small" type="warning">{{ violationTotal }} 条</el-tag>
            </span>
            <el-button @click="loadViolations">刷新</el-button>
          </div>

          <el-table :data="violationList" stripe v-loading="violationLoading">
            <el-table-column prop="appointmentNo" label="预约单号" width="170">
              <template #default="scope">{{ scope.row.appointmentNo || '—' }}</template>
            </el-table-column>
            <el-table-column label="用户" min-width="180">
              <template #default="scope">
                <div class="user-cell">
                  <span class="avatar danger">{{ userInitial(scope.row) }}</span>
                  <span>
                    <b>{{ scope.row.nickname || '未设置昵称' }}</b>
                    <small class="doc-sub">{{ scope.row.phone || '无手机号' }}</small>
                  </span>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="patientName" label="真实姓名" width="100">
              <template #default="scope">{{ scope.row.patientName || '—' }}</template>
            </el-table-column>
            <el-table-column prop="hospitalName" label="医院" min-width="150" show-overflow-tooltip>
              <template #default="scope">{{ scope.row.hospitalName || ('医院#' + scope.row.hospitalId) }}</template>
            </el-table-column>
            <el-table-column prop="visitPersonName" label="就诊人" width="100">
              <template #default="scope">{{ scope.row.visitPersonName || '—' }}</template>
            </el-table-column>
            <el-table-column prop="violationDate" label="违约日期" width="120" />
            <el-table-column label="状态" width="90">
              <template #default="scope">
                <el-tag :type="scope.row.status === 1 ? 'danger' : 'info'" size="small">
                  {{ scope.row.status === 1 ? '有效' : '已撤销' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="revokeReason" label="撤销原因" min-width="140" show-overflow-tooltip>
              <template #default="scope">{{ scope.row.revokeReason || '—' }}</template>
            </el-table-column>
            <el-table-column label="记录时间" width="160">
              <template #default="scope">{{ formatTime(scope.row.createdAt) }}</template>
            </el-table-column>
            <template #empty>
              <el-empty description="暂无违约记录" :image-size="70" />
            </template>
          </el-table>

          <div class="page-wrap">
            <el-pagination background layout="total, prev, pager, next"
                           :total="violationTotal" :page-size="violationQuery.pageSize"
                           v-model:current-page="violationQuery.pageNum"
                           @current-change="loadViolations" />
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-dialog v-model="addVisible" title="添加黑名单" width="480px">
      <el-form :model="addForm" label-width="90px">
        <el-form-item label="手机号">
          <el-input v-model="addForm.phone" placeholder="请输入已实名用户的手机号" maxlength="11" />
        </el-form-item>
        <el-form-item label="封禁时长">
          <el-select v-model="addForm.days" style="width: 100%">
            <el-option v-for="d in dayOptions" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="加入原因">
          <el-input v-model="addForm.reason" type="textarea" :rows="3"
                    placeholder="请填写具体的违规行为" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addVisible = false">取消</el-button>
        <el-button type="danger" @click="submitAdd">确认封禁</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  fetchBlacklistPage,
  fetchBlacklistStats,
  addBlacklist,
  releaseBlacklist,
  fetchViolationPage
} from '../api/platform'

const activeTab = ref('blacklist')
const stats = ref({ activeCount: 0, monthAddedCount: 0, releasedCount: 0, totalCount: 0 })

const statCards = computed(function () {
  return [
    { label: '生效中', value: stats.value.activeCount, icon: '⛔', sub: '当前限制预约的用户', bg: '#fef2f2' },
    { label: '本月新增', value: stats.value.monthAddedCount, icon: '📈', sub: '本月新加入黑名单', bg: '#fff7e6' },
    { label: '已解除', value: stats.value.releasedCount, icon: '🔓', sub: '平台已解除限制', bg: '#eff6ff' },
    { label: '累计记录', value: stats.value.totalCount, icon: '📋', sub: '包含历史与自动加入', bg: '#f0fdf4' }
  ]
})

const blackQuery = ref({ keyword: '', status: null, pageNum: 1, pageSize: 10 })
const blackList = ref([])
const blackTotal = ref(0)
const blackLoading = ref(false)

const violationQuery = ref({ keyword: '', status: null, pageNum: 1, pageSize: 10 })
const violationList = ref([])
const violationTotal = ref(0)
const violationLoading = ref(false)

const addVisible = ref(false)
const addForm = ref({ phone: '', days: 30, reason: '' })
const dayOptions = [
  { label: '7 天', value: 7 },
  { label: '30 天', value: 30 },
  { label: '90 天', value: 90 },
  { label: '180 天', value: 180 },
  { label: '365 天', value: 365 },
  { label: '永久（10 年）', value: 3650 }
]

async function loadStats() {
  try {
    const data = await fetchBlacklistStats()
    stats.value = data || { activeCount: 0, monthAddedCount: 0, releasedCount: 0, totalCount: 0 }
  } catch (e) {
    // 请求层已提示
  }
}

async function loadBlacklist() {
  blackLoading.value = true
  try {
    const data = await fetchBlacklistPage(blackQuery.value)
    blackList.value = (data && data.records) || []
    blackTotal.value = (data && data.total) || 0
  } catch (e) {
    // 请求层已提示
  } finally {
    blackLoading.value = false
  }
}

async function loadViolations() {
  violationLoading.value = true
  try {
    const data = await fetchViolationPage(violationQuery.value)
    violationList.value = (data && data.records) || []
    violationTotal.value = (data && data.total) || 0
  } catch (e) {
    // 请求层已提示
  } finally {
    violationLoading.value = false
  }
}

function loadAll() {
  loadStats()
  if (activeTab.value === 'blacklist') {
    loadBlacklist()
  } else {
    loadViolations()
  }
}

function searchBlacklist() {
  blackQuery.value.pageNum = 1
  loadBlacklist()
}

function resetBlacklist() {
  blackQuery.value = { keyword: '', status: null, pageNum: 1, pageSize: 10 }
  loadBlacklist()
}

function searchViolation() {
  violationQuery.value.pageNum = 1
  loadViolations()
}

function resetViolation() {
  violationQuery.value = { keyword: '', status: null, pageNum: 1, pageSize: 10 }
  loadViolations()
}

function openAdd() {
  addForm.value = { phone: '', days: 30, reason: '' }
  addVisible.value = true
}

async function submitAdd() {
  if (!/^1\d{10}$/.test(addForm.value.phone)) {
    ElMessage.warning('请输入正确的 11 位手机号')
    return
  }
  if (!addForm.value.reason.trim()) {
    ElMessage.warning('请填写加入原因')
    return
  }
  try {
    await addBlacklist({
      phone: addForm.value.phone.trim(),
      days: addForm.value.days,
      reason: addForm.value.reason.trim()
    })
    ElMessage.success('已加入黑名单')
    addVisible.value = false
    await Promise.all([loadStats(), loadBlacklist()])
  } catch (e) {
    // 请求层已提示
  }
}

function onRelease(row) {
  const name = row.nickname || row.patientName || '该用户'
  ElMessageBox.prompt('确定将「' + name + '」移出黑名单吗？', '解除黑名单', {
    confirmButtonText: '确认解除',
    cancelButtonText: '取消',
    inputValue: '平台管理员手动解除',
    inputPlaceholder: '请输入解除原因'
  }).then(async function (result) {
    try {
      await releaseBlacklist(row.id, (result && result.value) || '平台管理员手动解除')
      ElMessage.success('已解除黑名单')
      await Promise.all([loadStats(), loadBlacklist()])
    } catch (e) {
      // 请求层已提示
    }
  }).catch(function () {})
}

function formatTime(value) {
  if (!value) return '—'
  return String(value).replace('T', ' ').substring(0, 16)
}

function userInitial(row) {
  const name = row.nickname || row.patientName || '用'
  return String(name).charAt(0)
}

function statusText(row) {
  if (row.status === 0) return '已解除'
  return row.active ? '生效中' : '已过期'
}

function statusTagType(row) {
  if (row.status === 0) return 'info'
  return row.active ? 'danger' : 'warning'
}

onMounted(function () {
  loadStats()
  loadBlacklist()
})
</script>

<style scoped>
.stat-row { margin-bottom: 16px; }
.stat-top { display: flex; justify-content: space-between; align-items: center; }
.stat-icon {
  width: 40px; height: 40px; display: flex; align-items: center; justify-content: center;
  border-radius: 10px; font-size: 20px;
}
.stat-label { color: #999; font-size: 13px; }
.stat-num { font-size: 28px; font-weight: bold; color: #1f2937; margin-top: 6px; }
.stat-sub { color: #999; font-size: 12px; margin-top: 4px; }
.filter-bar { display: flex; align-items: center; flex-wrap: wrap; gap: 8px; margin-bottom: 14px; }
.f-label { color: #666; margin-left: 8px; }
.f-label:first-child { margin-left: 0; }
.add-btn { margin-left: auto; }
.list-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.list-title { font-size: 15px; font-weight: bold; }
.user-cell { display: flex; align-items: center; gap: 10px; }
.avatar {
  width: 36px; height: 36px; line-height: 36px; text-align: center;
  background: #22c55e; color: #fff; border-radius: 50%; font-size: 15px; flex-shrink: 0;
}
.avatar.danger { background: #ef4444; }
.doc-sub { display: block; color: #999; font-size: 12px; }
.page-wrap { display: flex; justify-content: flex-end; margin-top: 14px; }
.muted-text { color: #c0c4cc; }
</style>
