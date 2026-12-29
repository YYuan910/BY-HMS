<template>
  <div class="profile-page">

    <el-row :gutter="16">
      <!-- 左：档案概览 -->
      <el-col :span="8">
        <div class="panel" v-loading="loading">
          <div class="profile-hero">
            <div class="avatar">{{ firstChar(profile.doctorName) }}</div>
            <p class="p-name">{{ profile.doctorName }}</p>
            <p class="p-title">{{ profile.titleName }}</p>
            <div class="p-tags">
              <el-tag :type="auditTagType(profile.auditStatus)" size="small">{{ profile.auditStatusName }}</el-tag>
              <el-tag :type="profile.status === 1 ? 'success' : 'info'" size="small">{{ profile.statusName }}</el-tag>
            </div>
          </div>

          <div class="p-info">
            <div class="p-row">
              <span class="p-label">工号</span>
              <span class="p-value">{{ profile.doctorCode || '—' }}</span>
            </div>
            <div class="p-row">
              <span class="p-label">所属医院</span>
              <span class="p-value">{{ profileHospitalName }}</span>
            </div>
            <div class="p-row">
              <span class="p-label">所属科室</span>
              <span class="p-value">{{ profileDeptName }}</span>
            </div>
            <div class="p-row">
              <span class="p-label">性别</span>
              <span class="p-value">{{ profile.genderName || '未知' }}</span>
            </div>
            <div class="p-row">
              <span class="p-label">挂号费</span>
              <span class="p-value">¥{{ centToYuan(profile.regFeeCent) }}</span>
            </div>
            <div class="p-row">
              <span class="p-label">每日号源上限</span>
              <span class="p-value">{{ profile.maxDailyLimit > 0 ? profile.maxDailyLimit + ' 个' : '不限制' }}</span>
            </div>
            <div class="p-row">
              <span class="p-label">最后更新</span>
              <span class="p-value">{{ profile.updatedAt || '—' }}</span>
            </div>
          </div>

          <el-alert
            v-if="profile.auditStatus === 2"
            type="error"
            :closable="false"
            show-icon
            title="资料审核被驳回"
            :description="'驳回原因：' + (profile.auditRemark || '未填写') + '。请修改资料后点击左侧「提交医院复核」重新提交。'"
            style="margin-bottom: 12px"
          />
          <el-alert
            v-else-if="profile.auditStatus === 0"
            type="warning"
            :closable="false"
            show-icon
            title="资料审核中"
            description="医院管理员审核通过后，患者端才会展示你的最新资料。"
            style="margin-bottom: 12px"
          />

          <el-button
            type="primary"
            style="width: 100%"
            :loading="submitting"
            :disabled="!dirty"
            @click="doSubmitAudit"
          >提交医院复核</el-button>
          <p class="submit-tip">提交后审核状态置为「待审核」，出诊状态恢复为「正常」</p>
        </div>
      </el-col>

      <!-- 右：维护资料 -->
      <el-col :span="16">
        <div class="panel" v-loading="loading">
          <div class="panel-head">
            <span class="panel-title">✏️ 维护个人资料</span>
            <span class="panel-sub">只能修改医生本人可见的字段，工号/医院/科室/挂号费由医院维护</span>
          </div>

          <el-form :model="form" label-width="110px">
            <el-form-item label="姓名">
              <el-input v-model="form.doctorName" maxlength="50" show-word-limit placeholder="请输入姓名" />
            </el-form-item>

            <el-form-item label="职称">
              <el-select v-model="form.titleCode" placeholder="请选择职称" style="width: 240px">
                <el-option v-for="t in TITLE_OPTIONS" :key="t.code" :label="t.name" :value="t.code" />
              </el-select>
            </el-form-item>

            <el-form-item label="头像地址">
              <el-input v-model="form.avatarUrl" maxlength="255" placeholder="图片 URL，选填" />
            </el-form-item>

            <el-form-item label="擅长疾病">
              <el-input
                v-model="form.specialty"
                type="textarea"
                :rows="2"
                maxlength="255"
                show-word-limit
                placeholder="如：痤疮、湿疹、敏感性皮肤修复"
              />
              <div class="field-tip">该内容会直接展示在患者端医生列表与详情页</div>
            </el-form-item>

            <el-form-item label="个人简介">
              <el-input
                v-model="form.intro"
                type="textarea"
                :rows="5"
                maxlength="5000"
                show-word-limit
                placeholder="介绍执业经历、擅长方向、学术成果等"
              />
            </el-form-item>

            <el-form-item label="执业证编号">
              <el-input v-model="form.licenseNo" maxlength="64" placeholder="如 1106****0075" />
            </el-form-item>

            <el-form-item label="执业证扫描件">
              <el-input v-model="form.licenseUrl" maxlength="255" placeholder="图片或 PDF 地址，选填" />
            </el-form-item>

            <el-form-item label="其他资质材料">
              <el-input
                v-model="form.certImages"
                type="textarea"
                :rows="2"
                maxlength="5000"
                show-word-limit
                placeholder="多张图片用 JSON 数组字符串保存，如 [&quot;url1&quot;,&quot;url2&quot;]"
              />
            </el-form-item>

            <el-form-item>
              <el-button @click="resetForm">还原</el-button>
              <span class="save-tip">修改完成后，请点击左侧「提交医院复核」，由医院管理员审核</span>
            </el-form-item>
          </el-form>
        </div>

        <!-- 只读信息说明 -->
        <div class="panel">
          <div class="panel-head">
            <span class="panel-title">🔒 由医院管理员维护的信息</span>
          </div>
          <el-descriptions :column="3" border>
            <el-descriptions-item label="工号">{{ profile.doctorCode || '—' }}</el-descriptions-item>
            <el-descriptions-item label="所属医院">{{ profileHospitalName }}</el-descriptions-item>
            <el-descriptions-item label="所属科室">{{ profileDeptName }}</el-descriptions-item>
            <el-descriptions-item label="挂号费">¥{{ centToYuan(profile.regFeeCent) }}</el-descriptions-item>
            <el-descriptions-item label="每日号源上限">
              {{ profile.maxDailyLimit > 0 ? profile.maxDailyLimit + ' 个' : '不限制' }}
            </el-descriptions-item>
            <el-descriptions-item label="排序号">{{ profile.sortNo != null ? profile.sortNo : '—' }}</el-descriptions-item>
            <el-descriptions-item label="审核状态">
              <el-tag :type="auditTagType(profile.auditStatus)" size="small">{{ profile.auditStatusName }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="出诊状态">
              <el-tag :type="profile.status === 1 ? 'success' : 'info'" size="small">{{ profile.statusName }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="创建时间">{{ profile.createdAt || '—' }}</el-descriptions-item>
          </el-descriptions>
          <p class="readonly-tip">以上字段需要变更请联系医院管理员，医生端只支持维护本人简介、职称与资质材料。</p>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../../utils/request'
import {
  fetchMyProfile,
  updateMyProfile,
  submitMyAudit,
  TITLE_OPTIONS,
  hospitalName,
  deptName,
  centToYuan
} from '../../api/doctorSelf.js'

const loading = ref(false)
const saving = ref(false)
const submitting = ref(false)

const profile = ref({})
const form = reactive({
  doctorName: '',
  titleCode: '',
  avatarUrl: '',
  specialty: '',
  intro: '',
  licenseNo: '',
  licenseUrl: '',
  certImages: ''
})

/** 有改动才允许提交复核，避免误点 */
const dirty = computed(function () {
  const p = profile.value || {}
  return form.doctorName !== (p.doctorName || '') ||
    form.titleCode !== (p.titleCode || '') ||
    form.avatarUrl !== (p.avatarUrl || '') ||
    form.specialty !== (p.specialty || '') ||
    form.intro !== (p.intro || '') ||
    form.licenseNo !== (p.licenseNo || '') ||
    form.licenseUrl !== (p.licenseUrl || '') ||
    form.certImages !== (p.certImages || '') ||
    p.auditStatus === 2
})

function firstChar(name) {
  return name ? String(name).charAt(0) : '医'
}

function auditTagType(code) {
  if (code === 1) return 'success'
  if (code === 2) return 'danger'
  return 'warning'
}

function fillForm(data) {
  const p = data || {}
  form.doctorName = p.doctorName || ''
  form.titleCode = p.titleCode || ''
  form.avatarUrl = p.avatarUrl || ''
  form.specialty = p.specialty || ''
  form.intro = p.intro || ''
  form.licenseNo = p.licenseNo || ''
  form.licenseUrl = p.licenseUrl || ''
  form.certImages = p.certImages || ''
}

const profileHospitalName = computed(function () {
  return profile.value.hospitalName || hospitalName(profile.value.hospitalId)
})

const profileDeptName = computed(function () {
  return profile.value.deptName || deptName(profile.value.deptId)
})

async function loadOrgNames(p) {
  if (!p) return
  try {
    const res = await http.get('/hospital/query/hospitals', { params: { pageNum: 1, pageSize: 100 } })
    const hs = (res && res.records) || []
    const h = hs.find(function (x) { return x.id === p.hospitalId })
    if (h) profile.value.hospitalName = h.name
  } catch (e) {}
  try {
    if (p.hospitalId) {
      const list = await http.get('/hospital/query/hospitals/' + p.hospitalId + '/departments')
      const walk = function (arr) {
        (arr || []).forEach(function (d) {
          if (d.id === p.deptId) profile.value.deptName = d.deptName
          if (d.children && d.children.length) walk(d.children)
        })
      }
      walk(list)
    }
  } catch (e) {}
}

function loadProfile() {
  loading.value = true
  fetchMyProfile().then(function (data) {
    profile.value = data || {}
    fillForm(data)
    loadOrgNames(data)
  }).catch(function (err) {
    ElMessage.error(err.message || '资料加载失败')
  }).finally(function () {
    loading.value = false
  })
}

function resetForm() {
  fillForm(profile.value)
  ElMessage.info('已还原为当前保存的内容')
}

function doSave() {
  if (!form.doctorName.trim()) {
    ElMessage.warning('请输入姓名')
    return
  }
  if (!form.titleCode) {
    ElMessage.warning('请选择职称')
    return
  }

  saving.value = true
  updateMyProfile({
    doctorName: form.doctorName.trim(),
    titleCode: form.titleCode,
    avatarUrl: form.avatarUrl.trim(),
    specialty: form.specialty.trim(),
    intro: form.intro.trim(),
    licenseNo: form.licenseNo.trim(),
    licenseUrl: form.licenseUrl.trim(),
    certImages: form.certImages.trim()
  }).then(function (data) {
    profile.value = data || {}
    fillForm(data)
    ElMessage.success('资料已保存，如需患者端生效请提交复核')
  }).catch(function (err) {
    ElMessage.error(err.message || '保存失败')
  }).finally(function () {
    saving.value = false
  })
}

function doSubmitAudit() {
  ElMessageBox.confirm(
    '提交后审核状态会变为「待审核」，医院管理员审核通过后患者端才会展示最新资料。确定提交吗？',
    '提交复核',
    { confirmButtonText: '确认提交', cancelButtonText: '取消', type: 'warning' }
  ).then(function () {
    // 先保存再提交，与后端“维护资料 + 提交复核”两个接口的顺序一致
    const saveTask = dirty.value
      ? updateMyProfile({
          doctorName: form.doctorName.trim(),
          titleCode: form.titleCode,
          avatarUrl: form.avatarUrl.trim(),
          specialty: form.specialty.trim(),
          intro: form.intro.trim(),
          licenseNo: form.licenseNo.trim(),
          licenseUrl: form.licenseUrl.trim(),
          certImages: form.certImages.trim()
        })
      : Promise.resolve()

    submitting.value = true
    saveTask.then(function () {
      return submitMyAudit()
    }).then(function () {
      ElMessage.success('已提交复核，请等待医院管理员审核')
      loadProfile()
    }).catch(function (err) {
      ElMessage.error(err.message || '提交失败')
    }).finally(function () {
      submitting.value = false
    })
  }).catch(function () {})
}

onMounted(function () {
  loadProfile()
})
</script>

<style scoped>
.save-tip { margin-left: 12px; color: #6b7280; font-size: 13px; }
.profile-page { padding-bottom: 8px; }

.panel {
  background: #fff; border-radius: 10px; padding: 16px;
  margin-bottom: 16px; box-shadow: 0 2px 8px rgba(0, 0, 0, .05);
}
.panel-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 14px; }
.panel-title { font-size: 15px; font-weight: bold; color: #1f2937; }
.panel-sub { font-size: 12px; color: #9ca3af; }

/* 左侧档案 */
.profile-hero { text-align: center; padding: 10px 0 18px; }
.avatar {
  width: 72px; height: 72px; border-radius: 50%; margin: 0 auto 12px;
  background: linear-gradient(135deg, #22c55e, #16a34a);
  color: #fff; font-size: 30px; font-weight: bold;
  display: flex; align-items: center; justify-content: center;
  box-shadow: 0 6px 18px rgba(34, 197, 94, .3);
}
.p-name { font-size: 18px; font-weight: bold; color: #1f2937; }
.p-title { font-size: 13px; color: #6b7280; margin-top: 4px; }
.p-tags { display: flex; justify-content: center; gap: 8px; margin-top: 10px; }

.p-info { border-top: 1px dashed #f0f0f0; padding-top: 12px; margin-bottom: 14px; }
.p-row {
  display: flex; justify-content: space-between; align-items: center;
  padding: 8px 0; font-size: 13px; border-bottom: 1px dashed #f7f8f8;
}
.p-row:last-child { border-bottom: none; }
.p-label { color: #6b7280; }
.p-value { color: #1f2937; font-weight: 500; }

.submit-tip { font-size: 12px; color: #9ca3af; margin-top: 8px; text-align: center; }

/* 表单 */
.field-tip { font-size: 12px; color: #9ca3af; margin-top: 4px; }
.readonly-tip { font-size: 12px; color: #9ca3af; margin-top: 10px; line-height: 1.7; }
</style>