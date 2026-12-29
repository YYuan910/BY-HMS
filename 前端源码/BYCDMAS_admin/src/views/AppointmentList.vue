<template>
  <div>
    <el-card shadow="never">
      <div class="toolbar">
        <el-date-picker v-model="date" type="date" placeholder="就诊日期" value-format="YYYY-MM-DD" style="width: 160px" />
        <el-select v-model="status" placeholder="全部状态" clearable style="width: 140px">
          <el-option label="待就诊" :value="1" />
          <el-option label="已取号" :value="2" />
          <el-option label="已就诊" :value="3" />
          <el-option label="已退号" :value="4" />
          <el-option label="爽约" :value="5" />
          <el-option label="已关闭" :value="6" />
        </el-select>
        <el-button type="primary" @click="onSearch">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>
    </el-card>

    <el-card shadow="never" class="mt16">
      <el-table :data="rows" v-loading="loading" border stripe>
        <el-table-column prop="appointmentNo" label="预约号" width="170" show-overflow-tooltip />
        <el-table-column prop="visitPersonName" label="就诊人" width="110" />
        <el-table-column prop="doctorName" label="医生" width="110" />
        <el-table-column prop="deptName" label="科室" width="130" />
        <el-table-column prop="visitDate" label="就诊日期" width="120" />
        <el-table-column prop="timeSlot" label="时段" width="120" />
        <el-table-column prop="queueNo" label="号序" width="70" />
        <el-table-column prop="pickupCode" label="取号密码" width="100" />
        <el-table-column label="挂号费" width="100">
          <template #default="{ row }">￥{{ ((row.feeCent || 0) / 100).toFixed(2) }}</template>
        </el-table-column>
        <el-table-column prop="statusDesc" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="tagType(row.status)">{{ row.statusDesc }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" min-width="160">
          <template #default="{ row }">{{ fmt(row.createdAt) }}</template>
        </el-table-column>
      </el-table>

      <el-pagination class="mt16" background layout="total, prev, pager, next"
                     :total="total" :page-size="pageSize" :current-page="page"
                     @current-change="changePage" />
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import http from '../utils/request'

const date = ref('')
const status = ref('')
const rows = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = 10
const loading = ref(false)

function fmt(v) {
  return v ? String(v).replace('T', ' ').substring(0, 16) : ''
}

function tagType(s) {
  if (s === 1) return 'warning'
  if (s === 2) return 'primary'
  if (s === 3) return 'success'
  if (s === 4) return 'info'
  if (s === 5) return 'danger'
  return 'info'
}

async function load() {
  loading.value = true
  try {
    const res = await http.get('/appointment/manage/list', {
      params: {
        date: date.value || undefined,
        status: status.value === '' ? undefined : status.value,
        pageNum: page.value,
        pageSize: pageSize
      }
    })
    rows.value = (res && res.records) || []
    total.value = (res && res.total) || 0
  } finally {
    loading.value = false
  }
}

function onSearch() {
  page.value = 1
  load()
}

function reset() {
  date.value = ''
  status.value = ''
  onSearch()
}

function changePage(p) {
  page.value = p
  load()
}

onMounted(load)
</script>

<style scoped>
.toolbar { display: flex; gap: 12px; align-items: center; flex-wrap: wrap; }
.mt16 { margin-top: 16px; }
</style>
