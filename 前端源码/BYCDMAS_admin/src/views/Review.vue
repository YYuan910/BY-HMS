<template>
  <div class="review-page">

    <!-- 筛选栏 -->
    <div class="filter-card">
      <el-input v-model="filterForm.keyword" placeholder="搜索医生 / 用户 / 评价内容" clearable style="width: 240px" />
      <el-select v-model="filterForm.stars" placeholder="星级筛选" clearable style="width: 140px">
        <el-option v-for="n in 5" :key="n" :label="n + ' 星'" :value="n" />
      </el-select>
      <el-button type="primary" @click="doSearch">查询</el-button>
      <el-button @click="resetFilter">重置</el-button>
      <div class="filter-tip">
        <el-tag v-if="canManage" type="success" size="small">当前身份：平台管理员，可修改 / 删除评价</el-tag>
        <el-tag v-else type="info" size="small">当前身份只可查看，删除 / 修改需平台管理员权限</el-tag>
      </div>
    </div>

    <!-- 评价表格 -->
    <div class="table-card mt16">
      <el-table :data="pagedList" stripe>
        <el-table-column prop="doctor" label="医生" width="120">
          <template #default="scope">
            <div class="doctor-name">
              <span class="doctor-badge">{{ scope.row.doctor.charAt(0) }}</span>
              {{ scope.row.doctor }}
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="patient" label="用户" width="130" />
        <el-table-column label="星级" width="160">
          <template #default="scope">
            <span class="stars">{{ renderStars(scope.row.stars) }}</span>
            <span class="stars-num">{{ scope.row.stars }} 分</span>
          </template>
        </el-table-column>
        <el-table-column prop="content" label="评价内容" min-width="260" show-overflow-tooltip />
        <el-table-column prop="date" label="日期" width="120" />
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

    <!-- 详情弹窗 -->
    <el-dialog v-model="detailShow" title="评价详情" width="500px">
      <el-descriptions :column="1" border>
        <el-descriptions-item label="医生">{{ currentReview.doctor }}</el-descriptions-item>
        <el-descriptions-item label="用户">{{ currentReview.patient }}</el-descriptions-item>
        <el-descriptions-item label="星级">
          <span class="stars">{{ renderStars(currentReview.stars) }}</span>
          <span class="stars-num">{{ currentReview.stars }} 分</span>
        </el-descriptions-item>
        <el-descriptions-item label="日期">{{ currentReview.date }}</el-descriptions-item>
        <el-descriptions-item label="评价内容">{{ currentReview.content }}</el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <div class="detail-footer">
          <el-button @click="detailShow = false">关闭</el-button>
          <template v-if="canManage">
            <el-button type="primary" plain @click="editFromDetail">修改</el-button>
            <el-button type="danger" plain @click="deleteFromDetail">删除</el-button>
          </template>
        </div>
      </template>
    </el-dialog>

    <!-- 修改弹窗（仅平台管理员） -->
    <el-dialog v-model="editShow" title="修改评价" width="500px">
      <el-form label-width="80px">
        <el-form-item label="星级">
          <el-rate v-model="editForm.stars" />
        </el-form-item>
        <el-form-item label="评价内容">
          <el-input v-model="editForm.content" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editShow = false">取消</el-button>
        <el-button type="primary" @click="saveEdit">保存</el-button>
      </template>
    </el-dialog>

  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import http from '../utils/request'
import { ElMessage, ElMessageBox } from 'element-plus'

// ================== 权限 ==================
// 只有平台管理员可以修改 / 删除评价
const role = ref(localStorage.getItem('adminRole') || '')
const myName = ref(localStorage.getItem('adminName') || '')

const canManage = computed(function () {
  return role.value === 'admin'
})

// ================== 评价列表（mock 数据） ==================
// TODO: 以后换成接口获取
const reviewList = ref([])

async function loadReviews() {
  try {
    const res = await http.post('/review/admin/search', { pageNum: 1, pageSize: 50 })
    const records = (res && res.records) || []
    reviewList.value = records.map(function (r) {
      return {
        id: r.id,
        doctor: r.doctorName || ('医生#' + (r.doctorId || '')),
        patient: r.patientMasked || r.patientName || '',
        stars: r.score || r.stars || 0,
        content: r.content || '',
        date: String(r.createdAt || '').substring(0, 10),
        status: r.status,
        raw: r
      }
    })
  } catch (e) {
    // 请求层已提示
  }
}

// ================== 星级显示 ==================
function renderStars(n) {
  let str = ''
  for (let i = 1; i <= 5; i++) {
    str = str + (i <= n ? '⭐' : '☆')
  }
  return str
}

// ================== 筛选 ==================
const filterForm = ref({
  keyword: '',
  stars: ''
})
// 已应用的筛选条件（点查询才生效）
const appliedFilter = ref({
  keyword: '',
  stars: ''
})

function doSearch() {
  appliedFilter.value.keyword = filterForm.value.keyword.trim()
  appliedFilter.value.stars = filterForm.value.stars
  page.value = 1
}

function resetFilter() {
  filterForm.value.keyword = ''
  filterForm.value.stars = ''
  doSearch()
}

// 基础列表：医生身份只能看到评价自己的
const visibleList = computed(function () {
  if (role.value === 'doctor') {
    return reviewList.value.filter(function (r) {
      // 兼容登录名带「医生」后缀的情况，如「马敏医生」也能匹配到评价「马敏」的记录
      return r.doctor === myName.value || myName.value.indexOf(r.doctor) > -1
    })
  }
  return reviewList.value
})

const filteredList = computed(function () {
  return visibleList.value.filter(function (r) {
    const kw = appliedFilter.value.keyword
    const matchKw = kw === '' || r.doctor.indexOf(kw) > -1 || r.patient.indexOf(kw) > -1 || r.content.indexOf(kw) > -1
    const matchStars = appliedFilter.value.stars === '' || r.stars === appliedFilter.value.stars
    return matchKw && matchStars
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

// ================== 详情 ==================
const detailShow = ref(false)
const currentReview = ref({})

function showDetail(row) {
  currentReview.value = row
  detailShow.value = true
}

// 详情里的操作：先关弹窗，再执行
function editFromDetail() {
  const row = currentReview.value
  detailShow.value = false
  openEdit(row)
}

function deleteFromDetail() {
  const row = currentReview.value
  detailShow.value = false
  deleteReview(row)
}

// ================== 修改（仅平台管理员） ==================
const editShow = ref(false)
const editForm = ref({
  id: 0,
  stars: 5,
  content: ''
})

function openEdit(row) {
  // 方法内兜底：不是管理员直接拦截
  if (role.value !== 'admin') {
    ElMessage.error('没有权限：只有平台管理员可以修改评价')
    return
  }
  editForm.value = {
    id: row.id,
    stars: row.stars,
    content: row.content
  }
  editShow.value = true
}

function saveEdit() {
  if (role.value !== 'admin') {
    ElMessage.error('没有权限：只有平台管理员可以修改评价')
    return
  }
  if (editForm.value.content.trim() === '') {
    ElMessage.warning('评价内容不能为空')
    return
  }
  for (let i = 0; i < reviewList.value.length; i++) {
    if (reviewList.value[i].id === editForm.value.id) {
      reviewList.value[i].stars = editForm.value.stars
      reviewList.value[i].content = editForm.value.content.trim()
    }
  }
  ElMessage.success('修改成功')
  // TODO: 以后换成接口提交
  editShow.value = false
}

// ================== 删除（仅平台管理员） ==================
function deleteReview(row) {
  // 方法内兜底：不是管理员直接拦截
  if (role.value !== 'admin') {
    ElMessage.error('没有权限：只有平台管理员可以删除评价')
    return
  }
  ElMessageBox.confirm('确定删除这条评价吗？删除后不可恢复。', '删除确认', {
    confirmButtonText: '确定删除',
    cancelButtonText: '取消',
    type: 'error'
  }).then(function () {
    reviewList.value = reviewList.value.filter(function (r) {
      return r.id !== row.id
    })
    ElMessage.success('已删除该条评价')
    // TODO: 以后换成接口提交
  }).catch(function () {})
}
onMounted(loadReviews)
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
.filter-tip { margin-left: auto; }

/* 表格卡片 */
.table-card {
  background: #fff;
  border-radius: 10px;
  padding: 16px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
}

/* 医生名徽标 */
.doctor-name { display: flex; align-items: center; gap: 8px; }
.doctor-badge {
  width: 26px; height: 26px; border-radius: 6px;
  background: var(--el-color-primary);
  color: #fff; font-size: 13px; font-weight: bold;
  display: flex; align-items: center; justify-content: center;
  flex-shrink: 0;
}

/* 星级 */
.stars { font-size: 14px; letter-spacing: 2px; }
.stars-num { margin-left: 6px; font-size: 12px; color: #9ca3af; }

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
