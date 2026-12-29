<template>
  <div>
    <el-card shadow="never">
      <div class="toolbar">
        <el-radio-group v-model="applyStatus" @change="onSearch">
          <el-radio-button :value="0">待审批</el-radio-button>
          <el-radio-button :value="1">已通过</el-radio-button>
          <el-radio-button :value="2">已驳回</el-radio-button>
          <el-radio-button :value="3">已撤销</el-radio-button>
        </el-radio-group>
        <el-button type="primary" @click="onSearch">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>
    </el-card>

    <el-card shadow="never" class="mt16">
      <el-table :data="rows" v-loading="loading" border stripe>
        <el-table-column prop="doctorName" label="申请医生" width="110" />
        <el-table-column prop="workDate" label="出诊日期" width="110" />
        <el-table-column prop="periodDesc" label="时段" width="70" />
        <el-table-column prop="stopReason" label="停诊原因" min-width="160" show-overflow-tooltip />
        <el-table-column label="类型" width="110">
          <template #default="{ row }">{{ row.stopType === 2 ? '停诊并替诊' : '停诊不替诊' }}</template>
        </el-table-column>
        <el-table-column label="影响预约" width="90">
          <template #default="{ row }">{{ row.affectedCount || 0 }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.applyStatus === 0 ? 'warning' : row.applyStatus === 1 ? 'success' : 'info'">
              {{ row.applyStatusDesc }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="auditRemark" label="审批意见" min-width="140" show-overflow-tooltip />
        <el-table-column label="申请时间" width="150">
          <template #default="{ row }">{{ fmt(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <template v-if="row.applyStatus === 0">
              <el-button size="small" type="success" @click="approve(row)">通过</el-button>
              <el-button size="small" type="danger" plain @click="reject(row)">驳回</el-button>
            </template>
            <span v-else class="muted">—</span>
          </template>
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
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../utils/request'

const applyStatus = ref(0)
const rows = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = 10
const loading = ref(false)

function fmt(v) {
  return v ? String(v).replace('T', ' ').substring(0, 16) : ''
}

async function load() {
  loading.value = true
  try {
    const res = await http.get('/hospital/manage/stop-applies', {
      params: { applyStatus: applyStatus.value, pageNum: page.value, pageSize: pageSize }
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
  applyStatus.value = 0
  page.value = 1
  load()
}

function changePage(p) {
  page.value = p
  load()
}

function approve(row) {
  ElMessageBox.confirm(
    '确认通过「' + row.doctorName + '」的停诊申请？通过后该排班将停诊，并自动退掉该排班下所有预约、释放号源。',
    '停诊审批',
    { confirmButtonText: '通过', cancelButtonText: '取消', type: 'warning' }
  ).then(function () {
    http.put('/hospital/manage/stop-applies/' + row.id + '/approve', { remark: '同意停诊' })
      .then(function () {
        ElMessage.success('已通过，预约已批量退号')
        load()
      }).catch(function () {})
  }).catch(function () {})
}

function reject(row) {
  ElMessageBox.prompt('请填写驳回原因', '驳回停诊申请', {
    confirmButtonText: '驳回',
    cancelButtonText: '取消',
    inputPattern: /\S+/,
    inputErrorMessage: '驳回原因不能为空'
  }).then(function (res) {
    http.put('/hospital/manage/stop-applies/' + row.id + '/reject', { remark: res.value })
      .then(function () {
        ElMessage.success('已驳回')
        load()
      }).catch(function () {})
  }).catch(function () {})
}

onMounted(load)
</script>

<style scoped>
.toolbar { display: flex; gap: 12px; align-items: center; flex-wrap: wrap; }
.mt16 { margin-top: 16px; }
.muted { color: #9ca3af; }
</style>
