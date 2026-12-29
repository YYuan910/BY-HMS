<template>
  <div class="monitor-page">
    <el-card class="filter-card" :body-style="{ padding: '14px 20px' }">
      <div class="range-bar">
        <span class="f-label">统计周期</span>
        <el-radio-group v-model="days" @change="load">
          <el-radio-button :value="7">近 7 天</el-radio-button>
          <el-radio-button :value="30">近 30 天</el-radio-button>
          <el-radio-button :value="90">近 90 天</el-radio-button>
        </el-radio-group>
        <span class="range-text" v-if="overview.startDate">
          {{ overview.startDate }} ~ {{ overview.endDate }}
        </span>
        <el-button class="refresh-btn" @click="load">刷新</el-button>
      </div>
    </el-card>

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
        <el-tab-pane label="各医院预约量" name="volume">
          <div class="toolbar">
            <el-input v-model="keyword" placeholder="搜索医院名称" clearable style="width: 220px" />
            <span class="toolbar-tip">共 {{ filteredHospitals.length }} 家有预约数据</span>
            <el-button class="toolbar-btn" @click="load">刷新</el-button>
          </div>
          <el-table :data="filteredHospitals" stripe v-loading="loading">
            <el-table-column label="医院" min-width="200">
              <template #default="scope">
                <div class="hospital-cell">
                  <span class="hospital-badge">{{ String(scope.row.hospitalName || '医').charAt(0) }}</span>
                  <span>{{ scope.row.hospitalName || ('医院#' + scope.row.hospitalId) }}</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="totalAppointments" label="预约量" width="90" align="center" />
            <el-table-column prop="visitedCount" label="已就诊" width="80" align="center" />
            <el-table-column prop="closedCount" label="已取消" width="80" align="center" />
            <el-table-column prop="cancelledCount" label="退号量" width="80" align="center" />
            <el-table-column label="退号率" width="100" align="center">
              <template #default="scope">{{ scope.row.cancelRate || 0 }}%</template>
            </el-table-column>
            <el-table-column prop="violationCount" label="违约量" width="80" align="center" />
            <el-table-column label="违约率" width="100" align="center">
              <template #default="scope">{{ scope.row.violationRate || 0 }}%</template>
            </el-table-column>
            <el-table-column label="操作" width="90" fixed="right">
              <template #default="scope">
                <el-button link type="primary" size="small" @click="openDetail(scope.row)">查看详情</el-button>
              </template>
            </el-table-column>
            <template #empty>
              <el-empty description="所选周期内暂无预约数据" :image-size="70" />
            </template>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="退号率与违约数据" name="risk">
          <el-row :gutter="16">
            <el-col :span="13">
              <div class="section-title">各医院退号与违约</div>
              <el-table :data="filteredHospitals" stripe v-loading="loading">
                <el-table-column label="医院" min-width="170">
                  <template #default="scope">
                    <div class="hospital-cell">
                      <span class="hospital-badge danger">{{ String(scope.row.hospitalName || '医').charAt(0) }}</span>
                      <span>{{ scope.row.hospitalName || ('医院#' + scope.row.hospitalId) }}</span>
                    </div>
                  </template>
                </el-table-column>
                <el-table-column prop="cancelledCount" label="退号" width="70" align="center" />
                <el-table-column label="退号率" min-width="130">
                  <template #default="scope">
                    <div class="rate-cell">
                      <el-progress :percentage="Number(scope.row.cancelRate || 0)" :stroke-width="8"
                                   :show-text="false" :color="rateColor(scope.row.cancelRate)" />
                      <span>{{ scope.row.cancelRate || 0 }}%</span>
                    </div>
                  </template>
                </el-table-column>
                <el-table-column prop="violationCount" label="违约" width="70" align="center" />
                <el-table-column label="违约率" min-width="130">
                  <template #default="scope">
                    <div class="rate-cell">
                      <el-progress :percentage="Number(scope.row.violationRate || 0)" :stroke-width="8"
                                   :show-text="false" :color="rateColor(scope.row.violationRate)" />
                      <span>{{ scope.row.violationRate || 0 }}%</span>
                    </div>
                  </template>
                </el-table-column>
                <template #empty>
                  <el-empty description="所选周期内暂无数据" :image-size="70" />
                </template>
              </el-table>
            </el-col>
            <el-col :span="11">
              <div class="section-title">每日预约与违约趋势</div>
              <TrendChart :series="dailySeries" />
            </el-col>
          </el-row>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-drawer v-model="detailVisible" :title="detailTitle" size="640px">
      <div v-loading="detailLoading">
        <el-row :gutter="12">
          <el-col :span="6" v-for="item in detailCards" :key="item.label">
            <div class="mini-card">
              <div class="mini-label">{{ item.label }}</div>
              <div class="mini-value">{{ item.value }}</div>
              <div class="mini-sub">{{ item.sub }}</div>
            </div>
          </el-col>
        </el-row>
        <div class="section-title" style="margin-top: 18px">近 {{ detailOverview.days || days }} 天每日趋势</div>
        <TrendChart :series="detailSeries" />
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { fetchMonitorOverview } from '../../api/platform'
import TrendChart from './TrendChart.vue'

const days = ref(30)
const loading = ref(false)
const activeTab = ref('volume')
const keyword = ref('')
const overview = ref(emptyOverview())

function emptyOverview() {
  return {
    totalAppointments: 0,
    cancelledCount: 0,
    noShowCount: 0,
    visitedCount: 0,
    closedCount: 0,
    violationCount: 0,
    cancelRate: 0,
    violationRate: 0,
    activeBlacklistCount: 0,
    hospitalStats: [],
    dailyStats: []
  }
}

const statCards = computed(function () {
  const o = overview.value
  return [
    {
      label: '预约总量',
      value: o.totalAppointments || 0,
      icon: '📅',
      sub: '已就诊 ' + (o.visitedCount || 0) + ' · 已取消 ' + (o.closedCount || 0),
      bg: '#e0f2fe'
    },
    {
      label: '退号率',
      value: Number(o.cancelRate || 0) + '%',
      icon: '↩️',
      sub: '退号 ' + (o.cancelledCount || 0) + ' 单',
      bg: '#fef3c7'
    },
    {
      label: '违约率',
      value: Number(o.violationRate || 0) + '%',
      icon: '⚠️',
      sub: '违约 ' + (o.violationCount || 0) + ' 次 · 未取号 ' + (o.noShowCount || 0) + ' 单',
      bg: '#fee2e2'
    },
    {
      label: '生效黑名单',
      value: o.activeBlacklistCount || 0,
      icon: '⛔',
      sub: '当前限制预约的用户',
      bg: '#fce7f3'
    }
  ]
})

const hospitals = computed(function () {
  return (overview.value && overview.value.hospitalStats) || []
})

const filteredHospitals = computed(function () {
  const kw = keyword.value.trim().toLowerCase()
  if (!kw) return hospitals.value
  return hospitals.value.filter(function (item) {
    return String(item.hospitalName || '').toLowerCase().indexOf(kw) !== -1 ||
      String(item.hospitalId).indexOf(kw) !== -1
  })
})

const dailySeries = computed(function () {
  return buildDailySeries(overview.value)
})

/* 医院明细 */
const detailVisible = ref(false)
const detailLoading = ref(false)
const detailHospital = ref({})
const detailOverview = ref(emptyOverview())
const detailTitle = computed(function () {
  return (detailHospital.value.hospitalName || ('医院#' + detailHospital.value.hospitalId)) + ' · 预约统计'
})
const detailCards = computed(function () {
  const o = detailOverview.value
  return [
    { label: '预约量', value: o.totalAppointments || 0, sub: '已就诊 ' + (o.visitedCount || 0) },
    { label: '退号率', value: Number(o.cancelRate || 0) + '%', sub: '退号 ' + (o.cancelledCount || 0) + ' 单' },
    { label: '违约率', value: Number(o.violationRate || 0) + '%', sub: '违约 ' + (o.violationCount || 0) + ' 次' },
    { label: '未取号', value: o.noShowCount || 0, sub: '自动判定违约' }
  ]
})
const detailSeries = computed(function () {
  return buildDailySeries(detailOverview.value)
})

async function load() {
  loading.value = true
  try {
    const data = await fetchMonitorOverview(days.value)
    if (data) overview.value = data
  } catch (e) {
    // 请求层已提示
  } finally {
    loading.value = false
  }
}

async function openDetail(row) {
  detailHospital.value = row
  detailOverview.value = emptyOverview()
  detailVisible.value = true
  detailLoading.value = true
  try {
    const data = await fetchMonitorOverview(days.value, row.hospitalId)
    if (data) detailOverview.value = data
  } catch (e) {
    // 请求层已提示
  } finally {
    detailLoading.value = false
  }
}

function buildDailySeries(source) {
  const o = source || {}
  if (!o.startDate || !o.endDate) return []
  const map = {}
  for (const item of o.dailyStats || []) {
    map[item.statDate] = item
  }
  const start = parseDate(o.startDate)
  const end = parseDate(o.endDate)
  if (!start || !end) return []
  const result = []
  const cursor = new Date(start.getFullYear(), start.getMonth(), start.getDate())
  while (cursor <= end) {
    const key = formatDate(cursor)
    result.push(map[key] || {
      statDate: key,
      totalAppointments: 0,
      cancelledCount: 0,
      noShowCount: 0,
      violationCount: 0
    })
    cursor.setDate(cursor.getDate() + 1)
  }
  return result
}

function parseDate(text) {
  if (!text) return null
  const parts = String(text).substring(0, 10).split('-')
  if (parts.length !== 3) return null
  return new Date(Number(parts[0]), Number(parts[1]) - 1, Number(parts[2]))
}

function formatDate(date) {
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const d = String(date.getDate()).padStart(2, '0')
  return date.getFullYear() + '-' + m + '-' + d
}

function rateColor(rate) {
  const value = Number(rate || 0)
  if (value >= 30) return '#ef4444'
  if (value >= 10) return '#f59e0b'
  return '#22c55e'
}

onMounted(load)
</script>

<style scoped>
.filter-card { margin-bottom: 16px; }
.range-bar { display: flex; align-items: center; gap: 12px; }
.f-label { color: #666; }
.range-text { color: #999; font-size: 13px; }
.refresh-btn { margin-left: auto; }
.stat-row { margin-bottom: 16px; }
.stat-top { display: flex; justify-content: space-between; align-items: center; }
.stat-icon {
  width: 40px; height: 40px; display: flex; align-items: center; justify-content: center;
  border-radius: 10px; font-size: 20px;
}
.stat-label { color: #999; font-size: 13px; }
.stat-num { font-size: 28px; font-weight: bold; color: #1f2937; margin-top: 6px; }
.stat-sub { color: #999; font-size: 12px; margin-top: 4px; }
.toolbar { display: flex; align-items: center; gap: 10px; margin-bottom: 12px; }
.toolbar-tip { color: #999; font-size: 13px; }
.toolbar-btn { margin-left: auto; }
.section-title { font-size: 14px; font-weight: bold; color: #374151; margin-bottom: 10px; }
.hospital-cell { display: flex; align-items: center; gap: 8px; }
.hospital-badge {
  width: 28px; height: 28px; line-height: 28px; text-align: center; border-radius: 8px;
  background: #22c55e; color: #fff; font-size: 13px; flex-shrink: 0;
}
.hospital-badge.danger { background: #ef4444; }
.rate-cell { display: flex; align-items: center; gap: 8px; font-size: 12px; color: #4b5563; }
.rate-cell .el-progress { flex: 1; }
.mini-card {
  background: #f8fafc; border-radius: 10px; padding: 12px;
}
.mini-label { font-size: 12px; color: #999; }
.mini-value { font-size: 22px; font-weight: bold; color: #1f2937; margin-top: 4px; }
.mini-sub { font-size: 12px; color: #9ca3af; margin-top: 2px; }
</style>
