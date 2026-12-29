<template>
  <div>
    <el-card shadow="never">
      <div class="toolbar">
        <el-radio-group v-model="auditStatus" @change="onSearch">
          <el-radio-button value="pending">待审核</el-radio-button>
          <el-radio-button value="approved">已通过</el-radio-button>
          <el-radio-button value="rejected">已驳回</el-radio-button>
        </el-radio-group>
        <el-input v-model="keyword" placeholder="姓名 / 执业证号" clearable style="width: 220px" @keyup.enter="onSearch" />
        <el-button type="primary" @click="onSearch">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>
    </el-card>

    <el-card shadow="never" class="mt16">
      <el-table :data="rows" v-loading="loading" border stripe>
        <el-table-column prop="name" label="医生" width="110" />
        <el-table-column prop="hospital" label="医院" width="180" />
        <el-table-column prop="dept" label="科室" width="130" />
        <el-table-column prop="title" label="职称" width="110" />
        <el-table-column prop="licenseNo" label="执业证号" width="150" />
        <el-table-column prop="goodAt" label="擅长" min-width="160" show-overflow-tooltip />
        <el-table-column label="申请时间" width="150">
          <template #default="{ row }">{{ row.createTime }}</template>
        </el-table-column>
        <el-table-column label="审核意见" min-width="140" show-overflow-tooltip>
          <template #default="{ row }">{{ row.rejectReason || '—' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <template v-if="auditStatus === 'pending'">
              <el-button size="small" type="success" @click="pass(row)">通过</el-button>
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
import { fetchDoctorPage, auditDoctor } from '../api/doctor.js'

const auditStatus = ref('pending')
const keyword = ref('')
const rows = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = 10
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const res = await fetchDoctorPage({
      keyword: keyword.value,
      auditStatus: auditStatus.value,
      page: page.value,
      pageSize: pageSize
    })
    rows.value = res.list || []
    total.value = res.total || 0
  } finally {
    loading.value = false
  }
}

function onSearch() {
  page.value = 1
  load()
}

function reset() {
  keyword.value = ''
  page.value = 1
  load()
}

function changePage(p) {
  page.value = p
  load()
}

function pass(row) {
  ElMessageBox.confirm('确认通过「' + row.name + '」的资质审核？', '审核通过', {
    confirmButtonText: '通过',
    cancelButtonText: '取消',
    type: 'success'
  }).then(function () {
    auditDoctor(row.id, 'approved').then(function () {
      ElMessage.success('已通过「' + row.name + '」')
      load()
    }).catch(function () {})
  }).catch(function () {})
}

function reject(row) {
  ElMessageBox.prompt('请填写驳回原因', '驳回「' + row.name + '」', {
    confirmButtonText: '驳回',
    cancelButtonText: '取消',
    inputPattern: /\S+/,
    inputErrorMessage: '驳回原因不能为空'
  }).then(function (res) {
    auditDoctor(row.id, 'rejected', res.value).then(function () {
      ElMessage.success('已驳回「' + row.name + '」')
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
