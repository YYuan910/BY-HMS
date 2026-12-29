<template>
  <div>
    <el-card shadow="never">
      <div class="toolbar">
        <el-radio-group v-model="status" @change="onSearch">
          <el-radio-button :value="0">待复核</el-radio-button>
          <el-radio-button :value="1">已放号</el-radio-button>
          <el-radio-button :value="2">已停诊</el-radio-button>
          <el-radio-button :value="3">已过期</el-radio-button>
        </el-radio-group>

        <el-select v-model="doctorId" placeholder="按医生筛选" clearable filterable style="width: 200px">
          <el-option v-for="d in doctors" :key="d.id" :label="d.name" :value="d.id" />
        </el-select>

        <el-date-picker v-model="workDate" type="date" placeholder="出诊日期"
                        value-format="YYYY-MM-DD" style="width: 160px" />

        <el-button type="primary" @click="onSearch">查询</el-button>
        <el-button @click="reset">重置</el-button>

        <el-upload :show-file-list="false" accept=".xlsx,.xls" :http-request="doImport">
          <el-button type="success" :loading="importing">Excel 导入</el-button>
        </el-upload>
        <el-button type="primary" @click="openCreate">新增排班</el-button>
        <el-button type="success" :disabled="selected.length === 0" @click="batchApprove">
          批量通过{{ selected.length ? '（' + selected.length + '）' : '' }}
        </el-button>
        <el-button type="danger" plain :disabled="selected.length === 0" @click="batchReject">
          批量驳回{{ selected.length ? '（' + selected.length + '）' : '' }}
        </el-button>
      </div>
    </el-card>

    <el-card shadow="never" class="mt16">
      <el-table :data="rows" v-loading="loading" border stripe @selection-change="onSelectionChange">
        <el-table-column type="selection" width="44" />
        <el-table-column prop="doctorName" label="医生" width="120" />
        <el-table-column prop="deptName" label="科室" width="140" />
        <el-table-column prop="workDate" label="出诊日期" width="120" />
        <el-table-column prop="periodDesc" label="时段" width="80" />
        <el-table-column label="挂号费" width="100">
          <template #default="{ row }">￥{{ ((row.regFeeCent || 0) / 100).toFixed(2) }}</template>
        </el-table-column>
        <el-table-column label="号源" width="110">
          <template #default="{ row }">{{ row.bookedCount || 0 }} / {{ row.totalQuota || 0 }}</template>
        </el-table-column>
        <el-table-column prop="statusDesc" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 0 ? 'warning' : row.status === 1 ? 'success' : 'info'">
              {{ row.statusDesc }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="auditRemark" label="审核意见" min-width="160" show-overflow-tooltip />
        <el-table-column label="操作" width="230" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 0" size="small" type="success" @click="approve(row)">通过</el-button>
            <el-button v-if="row.status === 0" size="small" type="danger" @click="reject(row)">驳回</el-button>
            <el-button size="small" @click="viewSlots(row)">时段</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination class="mt16" background layout="total, prev, pager, next"
                     :total="total" :page-size="pageSize" :current-page="page"
                     @current-change="changePage" />
    </el-card>

    <el-dialog v-model="slotVisible" title="号源时段" width="520px">
      <el-table :data="slots" border>
        <el-table-column label="时间" min-width="140">
          <template #default="{ row }">{{ row.startTime }} - {{ row.endTime }}</template>
        </el-table-column>
        <el-table-column label="号源" width="120">
          <template #default="{ row }">{{ row.usedCount || 0 }} / {{ row.quota || 0 }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">{{ row.status === 1 ? '可约' : '停用' }}</template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!slots.length" description="还没有生成时段，通过复核后自动生成" />
    </el-dialog>

    <el-dialog v-model="createVisible" title="新增排班" width="480px">
      <el-form label-width="90px">
        <el-form-item label="医生">
          <el-select v-model="createForm.doctorId" filterable placeholder="请选择本院医生" style="width: 100%">
            <el-option v-for="d in doctors" :key="d.id" :label="d.name + '（' + (d.dept || '') + '）'" :value="d.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="批量生成">
          <el-switch v-model="createForm.batch" />
          <span class="batch-tip">开启后按日期区间批量生成（最多 31 天）</span>
        </el-form-item>
        <template v-if="!createForm.batch">
          <el-form-item label="出诊日期">
            <el-date-picker v-model="createForm.workDate" type="date" value-format="YYYY-MM-DD"
                            placeholder="选择日期" style="width: 100%" />
          </el-form-item>
          <el-form-item label="时段">
            <el-radio-group v-model="createForm.period">
              <el-radio :value="1">上午</el-radio>
              <el-radio :value="2">下午</el-radio>
            </el-radio-group>
          </el-form-item>
        </template>
        <template v-else>
          <el-form-item label="日期区间">
            <el-date-picker v-model="createForm.rangeStart" type="date" value-format="YYYY-MM-DD"
                            placeholder="开始日期" style="width: 46%" @change="onBatchStartChange" />
            <span style="margin: 0 6px">至</span>
            <el-date-picker v-model="createForm.rangeEnd" type="date" value-format="YYYY-MM-DD"
                            placeholder="结束日期" style="width: 46%" />
          </el-form-item>
          <el-form-item label="时段">
            <el-checkbox-group v-model="createForm.periods">
              <el-checkbox :value="1">上午</el-checkbox>
              <el-checkbox :value="2">下午</el-checkbox>
            </el-checkbox-group>
          </el-form-item>
        </template>
        <el-form-item label="总号源">
          <el-input-number v-model="createForm.totalQuota" :min="1" :max="200" />
        </el-form-item>
        <el-form-item label="挂号费(元)">
          <el-input-number v-model="createForm.feeYuan" :min="0" :max="1000" :precision="2" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="createForm.remark" maxlength="100" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="creating" @click="submitCreate">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../utils/request'
import { fetchDoctorPage } from '../api/doctor.js'

const status = ref(0)
const doctorId = ref('')
const workDate = ref('')
const rows = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = 10
const loading = ref(false)
const importing = ref(false)
const doctors = ref([])

const slotVisible = ref(false)
const slots = ref([])
const selected = ref([])

function onSelectionChange(rows) {
  selected.value = rows || []
}

function batchApprove() {
  if (!selected.value.length) return
  ElMessageBox.confirm('确认批量通过 ' + selected.value.length + ' 条排班并放号？', '批量通过', {
    confirmButtonText: '确认通过',
    cancelButtonText: '取消',
    type: 'success'
  }).then(async function () {
    const res = await http.post('/hospital/manage/schedules/batch-approve', {
      ids: selected.value.map(function (r) { return r.id })
    })
    ElMessage.success('成功 ' + (res.successCount || 0) + ' 条，失败 ' + (res.failCount || 0) + ' 条')
    if (res.failCount > 0) {
      ElMessageBox.alert((res.errors || []).join('\n'), '失败明细', { type: 'warning' })
    }
    selected.value = []
    load()
  }).catch(function () {})
}

function batchReject() {
  if (!selected.value.length) return
  ElMessageBox.prompt('请填写批量驳回原因', '批量驳回 ' + selected.value.length + ' 条排班', {
    confirmButtonText: '驳回',
    cancelButtonText: '取消',
    inputPattern: /\S+/,
    inputErrorMessage: '驳回原因不能为空'
  }).then(async function (r) {
    const res = await http.post('/hospital/manage/schedules/batch-reject', {
      ids: selected.value.map(function (x) { return x.id }),
      remark: r.value
    })
    ElMessage.success('成功 ' + (res.successCount || 0) + ' 条，失败 ' + (res.failCount || 0) + ' 条')
    if (res.failCount > 0) {
      ElMessageBox.alert((res.errors || []).join('\n'), '失败明细', { type: 'warning' })
    }
    selected.value = []
    load()
  }).catch(function () {})
}

const createVisible = ref(false)
const creating = ref(false)
const createForm = ref({
  doctorId: '', workDate: '', period: 1, totalQuota: 30, feeYuan: 50, remark: '',
  batch: false, rangeStart: '', rangeEnd: '', periods: [1]
})

function openCreate() {
  createForm.value = {
    doctorId: '', workDate: '', period: 1, totalQuota: 30, feeYuan: 50, remark: '',
    batch: false, rangeStart: '', rangeEnd: '', periods: [1]
  }
  createVisible.value = true
}

function onBatchStartChange(v) {
  if (v && !createForm.value.rangeEnd) {
    createForm.value.rangeEnd = v
  }
}

function dateRangeList(start, end) {
  const list = []
  const s = new Date(start + 'T00:00:00')
  const e = new Date(end + 'T00:00:00')
  while (s <= e) {
    list.push(s.getFullYear() + '-' + String(s.getMonth() + 1).padStart(2, '0') + '-' + String(s.getDate()).padStart(2, '0'))
    s.setDate(s.getDate() + 1)
  }
  return list
}

async function submitCreate() {
  const f = createForm.value
  if (!f.doctorId) { ElMessage.warning('请选择医生'); return }
  const feeCent = Math.round(Number(f.feeYuan || 0) * 100)

  if (!f.batch) {
    if (!f.workDate) { ElMessage.warning('请选择出诊日期'); return }
    creating.value = true
    try {
      await http.post('/hospital/manage/schedules', {
        doctorId: f.doctorId, workDate: f.workDate, period: f.period,
        totalQuota: f.totalQuota, regFeeCent: feeCent, remark: f.remark
      })
      ElMessage.success('已新增，请到待复核里审批放号')
      createVisible.value = false
      status.value = 0
      onSearch()
    } catch (e) {
      // 请求层已提示
    } finally {
      creating.value = false
    }
    return
  }

  if (!f.rangeStart || !f.rangeEnd) { ElMessage.warning('请选择日期区间'); return }
  if (f.rangeEnd < f.rangeStart) { ElMessage.warning('结束日期不能早于开始日期'); return }
  const periods = (f.periods || []).slice().sort()
  if (!periods.length) { ElMessage.warning('请至少选择一个时段'); return }
  const dates = dateRangeList(f.rangeStart, f.rangeEnd)
  if (dates.length > 31) { ElMessage.warning('单次最多生成 31 天'); return }

  creating.value = true
  let ok = 0
  const errors = []
  try {
    for (let i = 0; i < dates.length; i++) {
      for (let j = 0; j < periods.length; j++) {
        try {
          await http.post('/hospital/manage/schedules', {
            doctorId: f.doctorId, workDate: dates[i], period: periods[j],
            totalQuota: f.totalQuota, regFeeCent: feeCent, remark: f.remark
          }, { silent: true })
          ok++
        } catch (e) {
          errors.push(dates[i] + ' ' + (periods[j] === 1 ? '上午' : '下午') + '：' + ((e && e.message) || '失败'))
        }
      }
    }
    ElMessage.success('批量生成完成：成功 ' + ok + ' 条，失败 ' + errors.length + ' 条')
    if (errors.length) {
      ElMessageBox.alert(errors.slice(0, 30).join('\n'), '失败明细', { type: 'warning' })
    }
    createVisible.value = false
    status.value = 0
    onSearch()
  } finally {
    creating.value = false
  }
}

async function loadDoctors() {
  try {
    const res = await fetchDoctorPage({ page: 1, pageSize: 50, auditStatus: 'approved' })
    doctors.value = res.list || []
  } catch (e) {
    // 忽略
  }
}

async function load() {
  loading.value = true
  try {
    const res = await http.get('/hospital/manage/schedules', {
      params: {
        status: status.value,
        doctorId: doctorId.value || undefined,
        workDate: workDate.value || undefined,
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
  status.value = 0
  doctorId.value = ''
  workDate.value = ''
  onSearch()
}

function changePage(p) {
  page.value = p
  load()
}

function approve(row) {
  ElMessageBox.confirm('确认通过「' + row.doctorName + ' ' + row.workDate + ' ' + row.periodDesc + '」的排班并放号？', '复核通过', {
    confirmButtonText: '通过',
    cancelButtonText: '取消',
    type: 'success'
  }).then(function () {
    http.put('/hospital/manage/schedules/' + row.id + '/approve', { remark: '复核通过' })
      .then(function () {
        ElMessage.success('已通过并生成号源')
        load()
      })
  }).catch(function () {})
}

async function reject(row) {
  try {
    const res = await ElMessageBox.prompt('请填写驳回原因', '驳回排班', {
      confirmButtonText: '驳回',
      cancelButtonText: '取消',
      inputPattern: /\S+/,
      inputErrorMessage: '驳回原因不能为空'
    })
    await http.put('/hospital/manage/schedules/' + row.id + '/reject', { remark: res.value })
    ElMessage.success('已驳回')
    load()
  } catch (e) {
    // 取消或请求失败
  }
}

async function viewSlots(row) {
  try {
    slots.value = (await http.get('/hospital/query/schedules/' + row.id + '/slots')) || []
    slotVisible.value = true
  } catch (e) {
    // 请求层已提示
  }
}

async function doImport(option) {
  const formData = new FormData()
  formData.append('file', option.file)
  importing.value = true
  try {
    const res = await http.post('/hospital/manage/schedules/import', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    const fail = (res && res.failCount) || 0
    ElMessage.success('导入完成：成功 ' + ((res && res.successCount) || 0) + ' 条，失败 ' + fail + ' 条')
    if (fail && res.errors && res.errors.length) {
      ElMessageBox.alert(res.errors.join('\n'), '失败明细', { type: 'warning' })
    }
    onSearch()
  } finally {
    importing.value = false
  }
}

onMounted(function () {
  loadDoctors()
  load()
})
</script>

<style scoped>
.batch-tip { margin-left: 10px; color: #6b7280; font-size: 12px; }
.toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}
.mt16 { margin-top: 16px; }
</style>
