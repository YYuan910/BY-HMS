<template>
  <div class="stop-page">

    <el-row :gutter="16">
      <!-- 左：可申请停诊的排班 -->
      <el-col :span="9">
        <div class="panel" v-loading="loading">
          <div class="panel-head">
            <span class="panel-title">🩺 可申请停诊的排班</span>
            <el-button link type="primary" @click="loadAll">刷新</el-button>
          </div>
          <p class="panel-tip">
            只有「已放号」的排班可以申请停诊，且必须距开诊超过
            {{ CONTRACT.stopMinHours }} 小时；同一排班只能有一条待审批申请。
          </p>

          <div
            v-for="item in stoppableSchedules"
            :key="item.id"
            class="stop-card"
            :class="{ active: form.scheduleId === item.id, disabled: !canStopByTime(item) }"
            @click="pickSchedule(item)"
          >
            <div class="stop-card-top">
              <span class="stop-date">{{ item.workDate }} {{ item.periodName }}</span>
              <el-tag :type="canStopByTime(item) ? 'success' : 'info'" size="small">
                {{ canStopByTime(item) ? '可申请' : '距开诊不足' }}
              </el-tag>
            </div>
            <div class="stop-card-sub">
              已约 {{ item.bookedCount }} / {{ item.totalQuota }} · 剩余 {{ item.remainCount }} ·
              ¥{{ centToYuan(item.regFeeCent) }}
            </div>
            <div class="stop-card-warn" v-if="!canStopByTime(item)">
              距开诊不足 {{ CONTRACT.stopMinHours }} 小时，停诊请直接联系医院管理员
            </div>
          </div>

          <el-empty v-if="stoppableSchedules.length === 0" description="暂无可申请停诊的排班" :image-size="70" />
        </div>
      </el-col>

      <!-- 右：提交停诊申请 -->
      <el-col :span="15">
        <div class="panel">
          <div class="panel-head">
            <span class="panel-title">📝 提交停诊申请</span>
          </div>

          <el-form :model="form" label-width="100px">
            <el-form-item label="排班">
              <el-select
                v-model="form.scheduleId"
                placeholder="请选择要停诊的排班"
                style="width: 100%"
                @change="onScheduleChange"
              >
                <el-option
                  v-for="item in stoppableSchedules"
                  :key="item.id"
                  :label="item.workDate + ' ' + item.periodName + '（已约 ' + item.bookedCount + '）'"
                  :value="item.id"
                  :disabled="!canStopByTime(item)"
                />
              </el-select>
            </el-form-item>

            <el-form-item label="停诊类型">
              <el-radio-group v-model="form.stopType">
                <el-radio :value="1" border>停诊不替诊</el-radio>
                <el-radio :value="2" border>停诊并替诊</el-radio>
              </el-radio-group>
              <div class="type-tip">
                {{ form.stopType === 2 ? '预约会迁移到同院同科的替诊医生，迁移失败则整单拒绝' : '该排班下所有预约统一退号并释放号源' }}
              </div>
            </el-form-item>

            <el-form-item label="替诊医生" v-if="form.stopType === 2">
              <el-select
                v-model="form.replaceDoctorId"
                placeholder="请选择替诊医生"
                style="width: 100%"
                :loading="replaceLoading"
              >
                <el-option
                  v-for="doc in replaceDoctors"
                  :key="doc.doctorId"
                  :label="doc.doctorName + ' · ' + doc.titleName"
                  :value="doc.doctorId"
                  :disabled="!doc.available"
                >
                  <span>{{ doc.doctorName }} · {{ doc.titleName }} · {{ doc.deptName }}</span>
                  <span v-if="!doc.available" class="opt-reason">{{ doc.unavailableReason }}</span>
                </el-option>
              </el-select>
              <div class="type-tip" v-if="selectedReplaceDoctor">
                {{ selectedReplaceDoctor.available ? '该医生此时段可以替诊' : selectedReplaceDoctor.unavailableReason }}
              </div>
            </el-form-item>

            <el-form-item label="停诊原因">
              <el-input
                v-model="form.stopReason"
                type="textarea"
                :rows="3"
                maxlength="255"
                show-word-limit
                placeholder="请填写停诊原因，2 - 255 字，医院管理员会看到这条说明"
              />
            </el-form-item>

            <el-form-item label="影响预约">
              <el-alert
                v-if="selectedSchedule"
                :type="selectedSchedule.bookedCount > 0 ? 'warning' : 'info'"
                :closable="false"
                :title="selectedSchedule.bookedCount > 0
                  ? '该排班已有 ' + selectedSchedule.bookedCount + ' 个预约，审批通过后会被退号或迁移'
                  : '该排班暂无预约，停诊不会影响患者'"
              />
              <el-alert v-else type="info" :closable="false" title="请先选择排班" />
            </el-form-item>

            <el-form-item>
              <el-button type="primary" :loading="submitting" :disabled="!form.scheduleId" @click="doSubmit">
                提交申请
              </el-button>
              <el-button @click="resetForm">重置</el-button>
            </el-form-item>
          </el-form>
        </div>
      </el-col>
    </el-row>

    <!-- 审批进度 -->
    <section class="panel">
      <div class="panel-head">
        <span class="panel-title">📋 我的停诊申请（{{ total }} 条）</span>
        <el-select v-model="listQuery.applyStatus" placeholder="全部状态" clearable style="width: 140px" @change="loadApplies">
          <el-option v-for="(item, code) in STOP_APPLY_STATUS" :key="code" :label="item.name" :value="Number(code)" />
        </el-select>
      </div>

      <el-table :data="applies" v-loading="listLoading">
        <el-table-column label="排班" min-width="140">
          <template #default="{ row }">
            <div class="apply-sch">
              <span class="apply-date">{{ row.workDate }}</span>
              <span class="apply-period">{{ row.periodName }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="停诊类型" width="120">
          <template #default="{ row }">
            <el-tag :type="row.stopType === 2 ? 'warning' : 'info'" size="small" effect="plain">
              {{ row.stopTypeName }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="替诊医生" width="110">
          <template #default="{ row }">{{ row.replaceDoctorName || '—' }}</template>
        </el-table-column>
        <el-table-column prop="stopReason" label="停诊原因" min-width="180" show-overflow-tooltip />
        <el-table-column label="影响预约" width="100" align="center">
          <template #default="{ row }">
            <span v-if="row.applyStatus === 1">
              {{ row.stopType === 2 ? '迁移 ' + row.replacedCount : '退号 ' + row.affectedCount }} 人
            </span>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="96" align="center">
          <template #default="{ row }">
            <el-tag :type="applyTagType(row.applyStatus)" size="small">{{ row.applyStatusName }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="提交时间" width="170" />
        <el-table-column label="操作" width="130" fixed="right" align="center">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openDetail(row)">详情</el-button>
            <el-button
              v-if="row.canCancel"
              link
              type="danger"
              size="small"
              @click="doCancel(row)"
            >撤销</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="还没有提交过停诊申请" :image-size="70" />
        </template>
      </el-table>

      <el-pagination
        background
        layout="total, prev, pager, next"
        :total="total"
        :page-size="listQuery.pageSize"
        :current-page="listQuery.pageNum"
        @current-change="onPageChange"
      />
    </section>

    <!-- 申请详情 -->
    <el-dialog v-model="detailVisible" title="停诊申请详情" width="600px">
      <el-descriptions :column="2" border v-if="detail">
        <el-descriptions-item label="排班">
          {{ detail.workDate }} {{ detail.periodName }}
        </el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="applyTagType(detail.applyStatus)" size="small">{{ detail.applyStatusName }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="停诊类型">{{ detail.stopTypeName }}</el-descriptions-item>
        <el-descriptions-item label="替诊医生">{{ detail.replaceDoctorName || '—' }}</el-descriptions-item>
        <el-descriptions-item label="提交时间" :span="2">{{ detail.createdAt }}</el-descriptions-item>
        <el-descriptions-item label="停诊原因" :span="2">{{ detail.stopReason }}</el-descriptions-item>
        <el-descriptions-item label="影响预约">
          {{ detail.affectedCount != null ? detail.affectedCount : 0 }} 人
        </el-descriptions-item>
        <el-descriptions-item label="实际迁移">
          {{ detail.replacedCount != null ? detail.replacedCount : 0 }} 人
        </el-descriptions-item>
        <el-descriptions-item label="审批时间" :span="2">{{ detail.auditAt || '未审批' }}</el-descriptions-item>
        <el-descriptions-item label="审批意见" :span="2">
          {{ detail.auditRemark || '—' }}
        </el-descriptions-item>
        <el-descriptions-item label="撤销时间" :span="2" v-if="detail.cancelAt">
          {{ detail.cancelAt }}
        </el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
        <el-button v-if="detail && detail.canCancel" type="danger" plain @click="doCancel(detail)">
          撤销申请
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  fetchMySchedules,
  fetchReplaceDoctors,
  submitStopApply,
  fetchStopApplies,
  fetchStopApplyDetail,
  cancelStopApply,
  canApplyStopByTime,
  STOP_APPLY_STATUS,
  CONTRACT,
  centToYuan
} from '../../api/doctorSelf.js'

const route = useRoute()

const loading = ref(false)
const allSchedules = ref([])
const replaceLoading = ref(false)
const replaceDoctors = ref([])
const submitting = ref(false)

const listLoading = ref(false)
const applies = ref([])
const total = ref(0)
const listQuery = reactive({ applyStatus: '', pageNum: 1, pageSize: 10 })

const detailVisible = ref(false)
const detail = ref(null)

const form = reactive({
  scheduleId: null,
  stopType: 1,
  replaceDoctorId: null,
  stopReason: ''
})

/** 只有已放号的排班可申请停诊 */
const stoppableSchedules = computed(function () {
  return allSchedules.value.filter(function (item) { return item.status === 1 })
})

const selectedSchedule = computed(function () {
  return stoppableSchedules.value.filter(function (item) { return item.id === form.scheduleId })[0] || null
})

const selectedReplaceDoctor = computed(function () {
  return replaceDoctors.value.filter(function (item) { return item.doctorId === form.replaceDoctorId })[0] || null
})

function canStopByTime(item) {
  return canApplyStopByTime(item.workDate, item.period)
}

function applyTagType(status) {
  if (status === 1) return 'success'
  if (status === 0) return 'warning'
  if (status === 2) return 'danger'
  return 'info'
}

function loadSchedules() {
  loading.value = true
  fetchMySchedules({}).then(function (days) {
    const flat = []
    ;(days || []).forEach(function (day) {
      (day.schedules || []).forEach(function (item) { flat.push(item) })
    })
    allSchedules.value = flat

    // 从「我的排班」页跳过来时自动定位该排班
    const qid = route.query.scheduleId ? Number(route.query.scheduleId) : null
    if (qid) {
      const hit = flat.filter(function (item) { return item.id === qid })[0]
      if (hit && hit.status === 1) pickSchedule(hit)
    }
  }).catch(function (err) {
    ElMessage.error(err.message || '排班加载失败')
  }).finally(function () {
    loading.value = false
  })
}

function loadApplies() {
  listLoading.value = true
  const params = { pageNum: listQuery.pageNum, pageSize: listQuery.pageSize }
  if (listQuery.applyStatus !== '' && listQuery.applyStatus !== null) params.applyStatus = listQuery.applyStatus

  fetchStopApplies(params).then(function (page) {
    applies.value = (page && page.records) || []
    total.value = (page && page.total) || 0
  }).catch(function (err) {
    ElMessage.error(err.message || '停诊申请加载失败')
  }).finally(function () {
    listLoading.value = false
  })
}

function loadAll() {
  loadSchedules()
  loadApplies()
}

function pickSchedule(item) {
  if (!canStopByTime(item)) {
    ElMessage.warning('该排班距开诊不足 ' + CONTRACT.stopMinHours + ' 小时，不能在线申请停诊')
    return
  }
  form.scheduleId = item.id
  onScheduleChange(item.id)
}

/** 切换排班时刷新可选替诊医生 */
function onScheduleChange(scheduleId) {
  form.replaceDoctorId = null
  replaceDoctors.value = []
  if (!scheduleId || form.stopType !== 2) return

  replaceLoading.value = true
  fetchReplaceDoctors(scheduleId).then(function (list) {
    replaceDoctors.value = list || []
  }).catch(function (err) {
    ElMessage.error(err.message || '替诊医生加载失败')
  }).finally(function () {
    replaceLoading.value = false
  })
}

function resetForm() {
  form.scheduleId = null
  form.stopType = 1
  form.replaceDoctorId = null
  form.stopReason = ''
  replaceDoctors.value = []
}

function doSubmit() {
  if (!form.scheduleId) {
    ElMessage.warning('请先选择要停诊的排班')
    return
  }
  if (form.stopReason.trim().length < 2) {
    ElMessage.warning('停诊原因需在 2 到 255 字之间')
    return
  }
  if (form.stopType === 2 && !form.replaceDoctorId) {
    ElMessage.warning('停诊并替诊时必须选择替诊医生')
    return
  }

  const schedule = selectedSchedule.value
  ElMessageBox.confirm(
    '确定提交「' + (schedule ? schedule.workDate + ' ' + schedule.periodName : '') + '」的停诊申请吗？提交后等待医院管理员审批。',
    '提交确认',
    { confirmButtonText: '确认提交', cancelButtonText: '取消', type: 'warning' }
  ).then(function () {
    submitting.value = true
    const payload = {
      scheduleId: form.scheduleId,
      stopReason: form.stopReason.trim(),
      stopType: form.stopType
    }
    if (form.stopType === 2) payload.replaceDoctorId = form.replaceDoctorId

    submitStopApply(payload).then(function () {
      ElMessage.success('停诊申请已提交，等待医院管理员审批')
      resetForm()
      loadAll()
    }).catch(function (err) {
      ElMessage.error(err.message || '提交失败')
    }).finally(function () {
      submitting.value = false
    })
  }).catch(function () {})
}

function openDetail(row) {
  fetchStopApplyDetail(row.id).then(function (data) {
    detail.value = data
    detailVisible.value = true
  }).catch(function (err) {
    ElMessage.error(err.message || '详情加载失败')
  })
}

function doCancel(row) {
  ElMessageBox.confirm(
    '确定撤销这条停诊申请吗？撤销后需要重新提交。',
    '撤销确认',
    { confirmButtonText: '确认撤销', cancelButtonText: '取消', type: 'warning' }
  ).then(function () {
    cancelStopApply(row.id).then(function () {
      ElMessage.success('已撤销该停诊申请')
      detailVisible.value = false
      loadAll()
    }).catch(function (err) {
      ElMessage.error(err.message || '撤销失败')
    })
  }).catch(function () {})
}

function onPageChange(page) {
  listQuery.pageNum = page
  loadApplies()
}

onMounted(function () {
  loadAll()
})
</script>

<style scoped>
.stop-page { padding-bottom: 8px; }

.panel {
  background: #fff; border-radius: 10px; padding: 16px;
  margin-bottom: 16px; box-shadow: 0 2px 8px rgba(0, 0, 0, .05);
}
.panel-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.panel-title { font-size: 15px; font-weight: bold; color: #1f2937; }
.panel-tip {
  font-size: 12px; color: #9ca3af; line-height: 1.8;
  background: #f9fafb; border-radius: 8px; padding: 8px 12px; margin-bottom: 12px;
}

/* 可停诊排班卡 */
.stop-card {
  border: 1px solid #eef2f0; border-radius: 10px;
  padding: 12px 14px; margin-bottom: 10px; cursor: pointer;
  transition: all .2s;
}
.stop-card:hover { border-color: #bbf7d0; background: #f7fefa; }
.stop-card.active { border-color: #22c55e; background: #f0fdf4; box-shadow: 0 4px 12px rgba(34, 197, 94, .12); }
.stop-card.disabled { opacity: .62; cursor: not-allowed; }
.stop-card.disabled:hover { border-color: #eef2f0; background: #fff; }
.stop-card-top { display: flex; justify-content: space-between; align-items: center; }
.stop-date { font-size: 14px; font-weight: bold; color: #1f2937; }
.stop-card-sub { font-size: 12px; color: #6b7280; margin-top: 6px; }
.stop-card-warn { font-size: 12px; color: #b45309; margin-top: 6px; }

.type-tip { font-size: 12px; color: #9ca3af; margin-top: 4px; line-height: 1.6; }

.opt-reason { float: right; font-size: 12px; color: #9ca3af; max-width: 240px;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

/* 申请列表 */
.apply-sch { display: flex; flex-direction: column; gap: 2px; }
.apply-date { font-weight: bold; color: #1f2937; }
.apply-period { font-size: 12px; color: #9ca3af; }
.muted { color: #c0c4cc; }
</style>