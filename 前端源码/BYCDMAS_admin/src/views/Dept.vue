<template>
  <div class="dept-page">

    <!-- 筛选栏 -->
    <div class="filter-card mt16">
      <el-input v-model="filterForm.keyword" placeholder="搜索科室编码 / 名称" clearable style="width: 220px" />
      <el-select v-model="filterForm.floor" placeholder="楼层筛选" clearable style="width: 160px">
        <el-option v-for="f in floorOptions" :key="f" :label="f" :value="f" />
      </el-select>
      <el-select v-model="filterForm.status" placeholder="状态筛选" clearable style="width: 140px">
        <el-option label="开诊中" value="开诊中" />
        <el-option label="已停诊" value="已停诊" />
      </el-select>
      <el-button type="primary" @click="doSearch">查询</el-button>
      <el-button @click="resetFilter">重置</el-button>
      <div class="filter-right">
        <el-button type="primary" @click="openAdd">＋ 新增科室</el-button>
      </div>
    </div>

    <!-- 科室表格 -->
    <div class="table-card mt16">
            <el-table :data="pagedList" stripe>
        <el-table-column prop="code" label="编码" width="90" />
        <el-table-column label="科室名称" min-width="150">
          <template #default="scope">
            <div class="dept-name">
              <span class="dept-badge" :style="{ background: scope.row.color }">{{ scope.row.name.charAt(0) }}</span>
              {{ scope.row.name }}
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="location" label="位置" min-width="140" />
        <el-table-column prop="phone" label="咨询电话" min-width="150" />
        <el-table-column prop="doctorCount" label="医生数" width="90" />
        <el-table-column label="状态" min-width="110">
          <template #default="scope">
            <el-tag :type="scope.row.status === '开诊中' ? 'success' : 'info'" size="small">
              {{ scope.row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="sort" label="排序" width="80" />
        <el-table-column label="操作" width="90" fixed="right">
          <template #default="scope">
            <el-button link type="primary" size="small" @click="showDetail(scope.row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>


      <!-- 分页 -->
      <div class="page-wrap">
        <el-pagination
          background
          layout="total, prev, pager, next"
          :total="filteredList.length"
          :page-size="pageSize"
          :current-page="page"
          @current-change="changePage"
        />
      </div>
    </div>

    <!-- 新增 / 编辑弹窗 -->
    <el-dialog v-model="formDialogShow" :title="isEdit ? '编辑科室' : '新增科室'" width="480px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="科室编码">
          <el-input v-model="form.code" :disabled="isEdit" placeholder="留空自动生成" />
        </el-form-item>
        <el-form-item label="科室名称">
          <el-input v-model="form.name" placeholder="请输入科室名称" />
        </el-form-item>
        <el-form-item label="位置">
          <el-select v-model="form.location" placeholder="请选择楼层" style="width: 100%">
            <el-option v-for="f in floorOptions" :key="f" :label="f" :value="f" />
          </el-select>
        </el-form-item>
        <el-form-item label="咨询电话">
          <el-input v-model="form.phone" placeholder="请输入咨询电话" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="1" />
        </el-form-item>
        <el-form-item label="科室简介">
          <el-input v-model="form.intro" type="textarea" :rows="2" placeholder="选填" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formDialogShow = false">取消</el-button>
        <el-button type="primary" @click="saveForm">保存</el-button>
      </template>
    </el-dialog>

    <!-- 详情弹窗 -->
    <el-dialog v-model="detailShow" title="科室详情" width="480px">
      <el-descriptions :column="1" border>
        <el-descriptions-item label="科室编码">{{ currentDept.code }}</el-descriptions-item>
        <el-descriptions-item label="科室名称">{{ currentDept.name }}</el-descriptions-item>
        <el-descriptions-item label="位置">{{ currentDept.location }}</el-descriptions-item>
        <el-descriptions-item label="咨询电话">{{ currentDept.phone }}</el-descriptions-item>
        <el-descriptions-item label="医生数">{{ currentDept.doctorCount }} 人</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="currentDept.status === '开诊中' ? 'success' : 'info'" size="small">{{ currentDept.status }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="科室简介">{{ currentDept.intro || '暂无' }}</el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <div class="detail-footer">
          <el-button @click="detailShow = false">关闭</el-button>
          <el-button
            :type="currentDept.status === '开诊中' ? 'warning' : 'success'"
            plain
            @click="toggleFromDetail"
          >
            {{ currentDept.status === '开诊中' ? '停诊' : '恢复' }}
          </el-button>
          <el-button type="primary" plain @click="editFromDetail">编辑</el-button>
          <el-button type="danger" plain @click="deleteFromDetail">删除</el-button>
        </div>
      </template>
    </el-dialog>

  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../utils/request'

const deptList = ref([])
const editingId = ref(null)

async function loadDepts() {
  try {
    const res = await http.get('/hospital/manage/departments', { params: { pageNum: 1, pageSize: 100 } })
    const records = (res && res.records) || []
    deptList.value = records.map(function (d, i) {
      return {
        id: d.id,
        code: d.deptCode,
        name: d.deptName,
        location: d.location || '',
        phone: d.phone || '',
        sort: d.sortNo || 0,
        status: d.status === 1 ? '开诊中' : '已停诊',
        auditStatus: d.auditStatus,
        auditStatusName: d.auditStatusName || '',
        doctorCount: 0,
        intro: d.intro || '',
        color: colorPool[i % colorPool.length]
      }
    })
  } catch (e) {
    // 请求层已提示
  }
}


onMounted(loadDepts)

const floorOptions = ['门诊楼1层', '门诊楼2层', '门诊楼3层', '门诊楼4层']

// 颜色池：新增科室时自动分配
const colorPool = ['#22c55e', '#3b82f6', '#f97316', '#a855f7', '#14b8a6', '#f472b6', '#eab308', '#6366f1']

// ================== 筛选 ==================
const filterForm = ref({
  keyword: '',
  floor: '',
  status: ''
})
// 已应用的筛选条件（点查询才生效）
const appliedFilter = ref({
  keyword: '',
  floor: '',
  status: ''
})

function doSearch() {
  appliedFilter.value.keyword = filterForm.value.keyword.trim()
  appliedFilter.value.floor = filterForm.value.floor
  appliedFilter.value.status = filterForm.value.status
  page.value = 1
}

function resetFilter() {
  filterForm.value.keyword = ''
  filterForm.value.floor = ''
  filterForm.value.status = ''
  doSearch()
}

const filteredList = computed(function () {
  return deptList.value.filter(function (d) {
    const kw = appliedFilter.value.keyword
    const matchKw = kw === '' || d.name.indexOf(kw) > -1 || d.code.indexOf(kw.toUpperCase()) > -1
    const matchFloor = appliedFilter.value.floor === '' || d.location === appliedFilter.value.floor
    const matchStatus = appliedFilter.value.status === '' || d.status === appliedFilter.value.status
    return matchKw && matchFloor && matchStatus
  })
})

// ================== 分页 ==================
const page = ref(1)
const pageSize = 5

const pagedList = computed(function () {
  const start = (page.value - 1) * pageSize
  return filteredList.value.slice(start, start + pageSize)
})

function changePage(newPage) {
  page.value = newPage
}

// ================== 新增 / 编辑 ==================
const formDialogShow = ref(false)
const isEdit = ref(false)
const form = ref({
  code: '',
  name: '',
  location: '',
  phone: '',
  sort: 1,
  intro: ''
})

function openAdd() {
  isEdit.value = false
  form.value = {
    code: '',
    name: '',
    location: '',
    phone: '',
    sort: deptList.value.length + 1,
    intro: ''
  }
  formDialogShow.value = true
}

function openEdit(row) {
  isEdit.value = true
  editingId.value = row.id
  form.value = {
    code: row.code,
    name: row.name,
    location: row.location,
    phone: row.phone,
    sort: row.sort,
    intro: row.intro
  }
  formDialogShow.value = true
}

async function saveForm() {
  if (form.value.name === '') {
    ElMessage.warning('请输入科室名称')
    return
  }
  if (form.value.location === '') {
    ElMessage.warning('请选择位置')
    return
  }
  if (form.value.phone === '') {
    ElMessage.warning('请输入咨询电话')
    return
  }

  const body = {
    deptCode: form.value.code || ('TD' + String(deptList.value.length + 1).padStart(2, '0')),
    deptName: form.value.name,
    location: form.value.location,
    phone: form.value.phone,
    sortNo: form.value.sort,
    intro: form.value.intro
  }
  try {
    if (isEdit.value && editingId.value) {
      await http.put('/hospital/manage/departments/' + editingId.value, body)
      ElMessage.success('修改成功')
    } else {
      await http.post('/hospital/manage/departments', body)
      ElMessage.success('新增成功')
    }
    formDialogShow.value = false
    await loadDepts()
  } catch (e) {
    // 请求层已提示
  }
}

// ================== 详情 ==================
const detailShow = ref(false)
const currentDept = ref({})

function showDetail(row) {
  currentDept.value = row
  detailShow.value = true
}

// 详情里的操作：先关弹窗，再执行
function editFromDetail() {
  const row = currentDept.value
  detailShow.value = false
  openEdit(row)
}

function toggleFromDetail() {
  const row = currentDept.value
  detailShow.value = false
  toggleStatus(row)
}

function deleteFromDetail() {
  const row = currentDept.value
  detailShow.value = false
  deleteDept(row)
}

// ================== 停诊 / 恢复 ==================
function toggleStatus(row) {
  const isStop = row.status === '开诊中'
  const actionText = isStop ? '停诊' : '恢复开诊'
  ElMessageBox.confirm('确定要' + actionText + '「' + row.name + '」吗？' + (isStop ? '停诊期间患者将无法预约该科室。' : ''), actionText + '确认', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(function () {
    http.put('/hospital/manage/departments/' + row.id + '/status', null, {
      params: { status: isStop ? 0 : 1 }
    }).then(function () {
      ElMessage.success(row.name + ' 已' + actionText)
      loadDepts()
    }).catch(function () {})
  }).catch(function () {})
}

// ================== 删除 ==================
function deleteDept(row) {
  ElMessageBox.confirm('删除后不可恢复，确定删除「' + row.name + '」吗？', '删除确认', {
    confirmButtonText: '确定删除',
    cancelButtonText: '取消',
    type: 'error'
  }).then(function () {
    http.put('/hospital/manage/departments/' + row.id + '/status', null, {
      params: { status: 0 }
    }).then(function () {
      ElMessage.success('科室已停用（后端暂未提供物理删除）')
      loadDepts()
    }).catch(function () {})
  }).catch(function () {})
}
</script>

<style scoped>
.mt16 { margin-top: 16px; }


/* 筛选栏 */
.filter-card {
  background: #fff;
  border-radius: 10px;
  padding: 14px 16px;
  display: flex;
  align-items: center;
  gap: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
}
.filter-right { margin-left: auto; }

/* 表格卡片 */
.table-card {
  background: #fff;
  border-radius: 10px;
  padding: 16px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
}
.dept-name { display: flex; align-items: center; gap: 8px; }
.dept-badge {
  width: 26px; height: 26px; border-radius: 6px;
  color: #fff; font-size: 13px; font-weight: bold;
  display: flex; align-items: center; justify-content: center;
  flex-shrink: 0;
}

/* 分页 */
.page-wrap { display: flex; justify-content: flex-end; margin-top: 14px; }

/* 详情弹窗底部按钮 */
.detail-footer {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: flex-end;
}
</style>
