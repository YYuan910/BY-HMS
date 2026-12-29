<template>
  <div>

    <!-- 筛选条 -->
    <el-card class="filter-card" :body-style="{ padding: '14px 20px' }">
      <span class="f-label">关键字</span>
      <el-input v-model="query.keyword" placeholder="医院名称 / 地址" style="width: 200px" clearable />
      <span class="f-label">等级</span>
      <el-select v-model="query.level" style="width: 120px" clearable>
        <el-option label="全部等级" value="" />
        <el-option label="三甲" value="三甲" />
        <el-option label="三乙" value="三乙" />
        <el-option label="二甲" value="二甲" />
      </el-select>
      <span class="f-label">状态</span>
      <el-select v-model="query.status" style="width: 120px" clearable>
        <el-option label="全部状态" value="" />
        <el-option label="营业中" value="营业中" />
        <el-option label="暂停服务" value="暂停服务" />
      </el-select>
      <el-button type="primary" @click="onSearch">查询</el-button>
      <el-button @click="onReset">重置</el-button>
    </el-card>

    <!-- 列表 -->
    <el-card :body-style="{ padding: '16px 20px' }">
      <div class="list-head">
        <span class="list-title">医院列表 <el-tag size="small" type="info">{{ filteredList.length }} 家</el-tag></span>
        <span>
          <el-button @click="load">刷新</el-button>
          <el-button type="primary" @click="onAdd">新增医院</el-button>
        </span>
      </div>

      <el-table :data="pagedList" stripe>
        <el-table-column label="医院" min-width="220">
          <template #default="scope">
            <div class="doc-cell">
              <span class="avatar" :style="{ background: scope.row.color }">{{ scope.row.name.charAt(0) }}</span>
              <span>
                <b>{{ scope.row.name }}</b>
                <small class="doc-sub">{{ scope.row.city }} · {{ scope.row.level }}</small>
              </span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="等级" width="80">
          <template #default="scope">
            <el-tag :type="scope.row.level === '三甲' ? 'danger' : 'info'" size="small">{{ scope.row.level }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="address" label="地址" min-width="180" show-overflow-tooltip />
        <el-table-column prop="phone" label="电话" width="130" />
        <el-table-column prop="doctorCount" label="医生数" width="80" />
        <el-table-column prop="todayOrder" label="今日预约" width="90" />
        <el-table-column label="状态" width="100">
          <template #default="scope">
            <el-tag :type="scope.row.status === '营业中' ? 'success' : 'info'" size="small">{{ scope.row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="90" fixed="right">
          <template #default="scope">
            <el-button link type="primary" size="small" @click="showDetail(scope.row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination background layout="total, prev, pager, next"
                     :total="filteredList.length" :page-size="pageSize"
                     v-model:current-page="pageNum" />
    </el-card>

    <!-- 新增/编辑弹窗 -->
    <el-dialog v-model="dialogVisible" :title="editId ? '编辑医院' : '新增医院'" width="500px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="城市"><el-input v-model="form.city" /></el-form-item>
        <el-form-item label="等级">
          <el-select v-model="form.level">
            <el-option label="三甲" value="三甲" />
            <el-option label="三乙" value="三乙" />
            <el-option label="二甲" value="二甲" />
          </el-select>
        </el-form-item>
        <el-form-item label="地址"><el-input v-model="form.address" /></el-form-item>
        <el-form-item label="电话"><el-input v-model="form.phone" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="onSave">保存</el-button>
      </template>
    </el-dialog>

    <!-- 详情弹窗 -->
    <el-dialog v-model="detailVisible" title="医院详情" width="500px">
      <el-descriptions :column="1" border>
        <el-descriptions-item label="名称">{{ current.name }}</el-descriptions-item>
        <el-descriptions-item label="等级">{{ current.level }}</el-descriptions-item>
        <el-descriptions-item label="城市">{{ current.city }}</el-descriptions-item>
        <el-descriptions-item label="地址">{{ current.address }}</el-descriptions-item>
        <el-descriptions-item label="电话">{{ current.phone }}</el-descriptions-item>
        <el-descriptions-item label="医生数">{{ current.doctorCount }}</el-descriptions-item>
        <el-descriptions-item label="今日预约">{{ current.todayOrder }}</el-descriptions-item>
        <el-descriptions-item label="状态">{{ current.status }}</el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
        <el-button @click="goDoctor">查看本院医生</el-button>
        <el-button type="primary" @click="editFromDetail">编辑</el-button>
        <el-button type="danger" @click="deleteFromDetail">删除</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import http from '../utils/request'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'

const appRouter = useRouter()

// TODO: 接口好了换成 http.get('/platform/hospital/list')
const list = ref([])
const role = localStorage.getItem('adminRole') || 'admin'

async function loadList() {
  try {
    if (role === 'admin') {
      // 平台管理员：能看所有医院（含待审核）
      const res = await http.get('/hospital/manage/applies', { params: { pageNum: 1, pageSize: 50 } })
      list.value = ((res && res.records) || []).map(toRow)
    } else {
      // 医院管理员：公开医院列表（只读）
      const res = await http.get('/hospital/query/hospitals', { params: { pageNum: 1, pageSize: 50 } })
      list.value = ((res && res.records) || []).map(toRow)
    }
  } catch (e) {
    // 请求层已提示
  }
}

function toRow(h) {
  return {
    id: h.id,
    name: h.name,
    city: h.areaCode || '',
    level: h.levelName || h.levelCode || '',
    address: h.address || '',
    phone: h.contactPhone || '',
    doctorCount: 0,
    todayOrder: 0,
    status: h.status === 0 ? '暂停服务' : '营业中',
    auditStatus: h.auditStatus,
    auditStatusName: h.auditStatusName || '',
    color: '#22c55e'
  }
}

const query = ref({ keyword: '', level: '', status: '' })
const applied = ref({ keyword: '', level: '', status: '' })
const pageNum = ref(1)
const pageSize = 5

const dialogVisible = ref(false)
const detailVisible = ref(false)
const editId = ref(0)
const current = ref({})
const form = ref({ name: '', city: '成都', level: '三甲', address: '', phone: '' })

const filteredList = computed(function () {
  const q = applied.value
  const result = []
  for (let i = 0; i < list.value.length; i++) {
    const item = list.value[i]
    const k = q.keyword.trim()
    if (k && item.name.indexOf(k) === -1 && item.address.indexOf(k) === -1) { continue }
    if (q.level && item.level !== q.level) { continue }
    if (q.status && item.status !== q.status) { continue }
    result.push(item)
  }
  return result
})

const pagedList = computed(function () {
  const start = (pageNum.value - 1) * pageSize
  return filteredList.value.slice(start, start + pageSize)
})

function onSearch() {
  applied.value = { keyword: query.value.keyword, level: query.value.level, status: query.value.status }
  pageNum.value = 1
}

function onReset() {
  query.value = { keyword: '', level: '', status: '' }
  applied.value = { keyword: '', level: '', status: '' }
  pageNum.value = 1
}

function load() {
  loadList()
  ElMessage.success('已刷新')
}

function onAdd() {
  editId.value = 0
  form.value = { name: '', city: '成都', level: '三甲', address: '', phone: '' }
  dialogVisible.value = true
}

function onEdit(row) {
  editId.value = row.id
  form.value = { name: row.name, city: row.city, level: row.level, address: row.address, phone: row.phone }
  dialogVisible.value = true
}

function onSave() {
  ElMessage.warning('后端暂未提供医院资料编辑接口')
  return
  if (!form.value.name) { ElMessage.warning('请填写医院名称'); return }
  if (editId.value) {
    for (let i = 0; i < list.value.length; i++) {
      if (list.value[i].id === editId.value) {
        list.value[i].name = form.value.name
        list.value[i].city = form.value.city
        list.value[i].level = form.value.level
        list.value[i].address = form.value.address
        list.value[i].phone = form.value.phone
      }
    }
    ElMessage.success('已保存')
  } else {
    const maxId = list.value.length ? list.value[list.value.length - 1].id : 0
    const colors = ['#22c55e', '#3b82f6', '#f59e0b', '#8b5cf6', '#ef4444', '#06b6d4']
    list.value.push({
      id: maxId + 1, name: form.value.name, city: form.value.city, level: form.value.level,
      address: form.value.address, phone: form.value.phone,
      doctorCount: 0, todayOrder: 0, status: '营业中',
      color: colors[maxId % colors.length]
    })
    ElMessage.success('新增成功')
  }
  dialogVisible.value = false
}

function showDetail(row) {
  current.value = row
  detailVisible.value = true
}

// 详情弹窗里点编辑：先关详情，再打开编辑弹窗
function editFromDetail() {
  const row = current.value
  detailVisible.value = false
  onEdit(row)
}

// 详情弹窗里点删除：先关详情，再走删除确认
function deleteFromDetail() {
  const row = current.value
  detailVisible.value = false
  onDelete(row)
}

function goDoctor() {
  detailVisible.value = false
  appRouter.push('/doctor')
  ElMessage.info('已跳转到医生管理（mock，暂未按医院过滤）')
}

function toggleStatus(row) {
  ElMessage.warning('后端暂未提供医院启停接口')
  return
  const target = row.status === '营业中' ? '暂停服务' : '营业中'
  ElMessageBox.confirm(
    '确定将「' + row.name + '」设为「' + target + '」吗？' +
    (target === '暂停服务' ? '暂停期间用户将无法在该院挂号。' : ''),
    '提示', { type: 'warning' }
  ).then(function () {
    row.status = target
    ElMessage.success('已' + (target === '营业中' ? '恢复' : '停用') + ' ' + row.name)
  }).catch(function () {})
}

function onDelete(row) {
  ElMessage.warning('后端暂未提供医院删除接口')
  return
  ElMessageBox.confirm('确定删除「' + row.name + '」吗？删除后不可恢复！', '危险操作', { type: 'error' })
    .then(function () {
      list.value = list.value.filter(function (item) { return item.id !== row.id })
      ElMessage.success('已删除')
    })
    .catch(function () {})
}
onMounted(loadList)
</script>

<style scoped>
.stat-row { margin-bottom: 16px; }
.stat-top { display: flex; justify-content: space-between; align-items: center; }
.stat-icon { width: 40px; height: 40px; display: flex; align-items: center; justify-content: center;
  border-radius: 10px; font-size: 20px; }
.stat-label { color: #999; font-size: 13px; }
.stat-num { font-size: 28px; font-weight: bold; color: #1f2937; margin-top: 6px; }
.stat-sub { color: #999; font-size: 12px; margin-top: 4px; }
.filter-card { margin-bottom: 16px; }
.f-label { color: #666; margin: 0 6px 0 16px; }
.f-label:first-child { margin-left: 0; }
.filter-card .el-button { margin-left: 8px; }
.list-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 14px; }
.list-title { font-size: 15px; font-weight: bold; }
.doc-cell { display: flex; align-items: center; gap: 10px; }
.avatar {
  width: 36px; height: 36px; line-height: 36px; text-align: center;
  color: #fff; border-radius: 50%; font-size: 15px; flex-shrink: 0;
}
.doc-sub { display: block; color: #999; font-size: 12px; }
</style>
