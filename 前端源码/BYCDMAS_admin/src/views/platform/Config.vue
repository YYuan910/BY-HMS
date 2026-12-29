<template>
  <div class="config-page">
    <el-card :body-style="{ padding: '8px 20px 18px' }">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="业务参数" name="config">
          <div class="featured-grid">
            <div class="featured-card" v-for="item in featuredConfigs" :key="item.configKey">
              <div class="featured-head">
                <span class="featured-title">{{ item.title }}</span>
                <el-tag size="small" type="info">{{ item.configKey }}</el-tag>
              </div>
              <div class="featured-value">
                <b>{{ item.configValue }}</b>
                <span class="featured-unit">{{ item.unit }}</span>
              </div>
              <div class="featured-desc">{{ item.desc }}</div>
              <div class="featured-foot">
                <span class="featured-hint">保存后约 30 秒内生效</span>
                <el-button link type="primary" size="small" :disabled="!item.id"
                           @click="openConfigEdit(item)">修改</el-button>
              </div>
            </div>
          </div>

          <div class="filter-bar">
            <span class="f-label">参数分组</span>
            <el-select v-model="configQuery.group" placeholder="全部分组" style="width: 160px" clearable>
              <el-option v-for="g in groupOptions" :key="g" :label="groupLabel(g)" :value="g" />
            </el-select>
            <span class="f-label">关键字</span>
            <el-input v-model="configQuery.keyword" placeholder="参数键 / 说明" style="width: 220px"
                      clearable @keyup.enter="loadConfigs" />
            <el-button type="primary" @click="loadConfigs">查询</el-button>
            <el-button @click="resetConfigQuery">重置</el-button>
          </div>

          <div class="list-head">
            <span class="list-title">系统参数
              <el-tag size="small" type="info">{{ filteredConfigs.length }} 项</el-tag>
            </span>
            <el-button @click="loadConfigs">刷新</el-button>
          </div>

          <el-table :data="filteredConfigs" stripe v-loading="configLoading">
            <el-table-column label="分组" width="130">
              <template #default="scope">
                <el-tag size="small" type="info">{{ groupLabel(scope.row.configGroup) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="configKey" label="参数键" min-width="230" show-overflow-tooltip />
            <el-table-column label="参数值" min-width="130">
              <template #default="scope"><b>{{ scope.row.configValue }}</b></template>
            </el-table-column>
            <el-table-column prop="valueType" label="类型" width="80" />
            <el-table-column prop="remark" label="说明" min-width="200" show-overflow-tooltip />
            <el-table-column label="更新时间" width="160">
              <template #default="scope">{{ formatTime(scope.row.updatedAt) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="90" fixed="right">
              <template #default="scope">
                <el-button link type="primary" size="small" @click="openConfigEdit(scope.row)">编辑</el-button>
              </template>
            </el-table-column>
            <template #empty>
              <el-empty description="暂无参数配置" :image-size="70" />
            </template>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="短信模板" name="sms">
          <div class="list-head">
            <span class="list-title">短信模板
              <el-tag size="small" type="info">{{ filteredSms.length }} 个</el-tag>
            </span>
            <span class="list-actions">
              <el-input v-model="smsKeyword" placeholder="搜索编码 / 名称 / 内容" clearable style="width: 220px" />
              <el-button @click="loadSms">刷新</el-button>
              <el-button type="primary" @click="openSmsAdd">新增模板</el-button>
            </span>
          </div>

          <el-table :data="filteredSms" stripe v-loading="smsLoading">
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="templateCode" label="模板编码" width="170" />
            <el-table-column prop="templateName" label="模板名称" width="130" />
            <el-table-column prop="content" label="模板内容" min-width="300" show-overflow-tooltip />
            <el-table-column prop="params" label="参数" min-width="180" show-overflow-tooltip />
            <el-table-column label="状态" width="90">
              <template #default="scope">
                <el-tag :type="scope.row.status === 1 ? 'success' : 'info'" size="small">
                  {{ scope.row.status === 1 ? '启用' : '停用' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="更新时间" width="160">
              <template #default="scope">{{ formatTime(scope.row.updatedAt) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="130" fixed="right">
              <template #default="scope">
                <el-button link type="primary" size="small" @click="openSmsPreview(scope.row)">预览</el-button>
                <el-button link type="primary" size="small" @click="openSmsEdit(scope.row)">编辑</el-button>
              </template>
            </el-table-column>
            <template #empty>
              <el-empty description="暂无短信模板" :image-size="70" />
            </template>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="数据字典" name="dict">
          <el-row :gutter="16">
            <el-col :span="9">
              <div class="list-head">
                <span class="list-title">字典类型</span>
                <el-button type="primary" size="small" @click="openTypeAdd">新增类型</el-button>
              </div>
              <el-table :data="dictTypes" stripe highlight-current-row row-key="id"
                        @current-change="onTypeSelect" v-loading="typeLoading">
                <el-table-column prop="dictName" label="名称" min-width="120" show-overflow-tooltip />
                <el-table-column prop="dictType" label="编码" min-width="130" show-overflow-tooltip />
                <el-table-column label="状态" width="70">
                  <template #default="scope">
                    <el-tag :type="scope.row.status === 1 ? 'success' : 'info'" size="small">
                      {{ scope.row.status === 1 ? '启用' : '停用' }}
                    </el-tag>
                  </template>
                </el-table-column>
                <el-table-column label="操作" width="110">
                  <template #default="scope">
                    <el-button link type="primary" size="small" @click.stop="openTypeEdit(scope.row)">编辑</el-button>
                    <el-button link type="danger" size="small" @click.stop="removeType(scope.row)">删除</el-button>
                  </template>
                </el-table-column>
                <template #empty>
                  <el-empty description="暂无字典类型" :image-size="60" />
                </template>
              </el-table>
            </el-col>
            <el-col :span="15">
              <div class="list-head">
                <span class="list-title">
                  字典项
                  <el-tag v-if="selectedType" size="small" type="info">{{ selectedType }}</el-tag>
                </span>
                <el-button type="primary" size="small" :disabled="!selectedType" @click="openItemAdd">新增字典项</el-button>
              </div>
              <el-table :data="dictItems" stripe v-loading="itemLoading">
                <el-table-column prop="itemValue" label="字典值" width="120" />
                <el-table-column prop="itemLabel" label="显示文本" min-width="140" />
                <el-table-column prop="sortNo" label="排序" width="70" />
                <el-table-column label="状态" width="80">
                  <template #default="scope">
                    <el-tag :type="scope.row.status === 1 ? 'success' : 'info'" size="small">
                      {{ scope.row.status === 1 ? '启用' : '停用' }}
                    </el-tag>
                  </template>
                </el-table-column>
                <el-table-column label="操作" width="110">
                  <template #default="scope">
                    <el-button link type="primary" size="small" @click="openItemEdit(scope.row)">编辑</el-button>
                    <el-button link type="danger" size="small" @click="removeItem(scope.row)">删除</el-button>
                  </template>
                </el-table-column>
                <template #empty>
                  <el-empty :description="selectedType ? '该字典类型下暂无字典项' : '请先选择左侧字典类型'" :image-size="60" />
                </template>
              </el-table>
            </el-col>
          </el-row>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-dialog v-model="configDialogVisible" title="编辑系统参数" width="520px">
      <el-form :model="configForm" label-width="90px">
        <el-form-item label="参数键">
          <el-input v-model="configForm.configKey" disabled />
        </el-form-item>
        <el-form-item label="参数值">
          <el-input v-if="configForm.valueType === 'bool'" v-model="configForm.configValue" placeholder="true / false" />
          <el-input v-else-if="configForm.valueType === 'json'" v-model="configForm.configValue" type="textarea" :rows="4" />
          <el-input v-else v-model="configForm.configValue" :placeholder="configForm.valueType === 'int' ? '请输入整数' : '请输入内容'" />
        </el-form-item>
        <el-form-item label="说明">
          <el-input v-model="configForm.remark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="configDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveConfig">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="smsDialogVisible" :title="smsForm.id ? '编辑短信模板' : '新增短信模板'" width="560px">
      <el-form :model="smsForm" label-width="90px">
        <el-form-item label="模板编码">
          <el-input v-model="smsForm.templateCode" :disabled="!!smsForm.id" placeholder="如 APPOINT_SUCCESS" maxlength="32" />
        </el-form-item>
        <el-form-item label="模板名称">
          <el-input v-model="smsForm.templateName" placeholder="请输入模板名称" maxlength="50" />
        </el-form-item>
        <el-form-item label="模板内容">
          <el-input v-model="smsForm.content" type="textarea" :rows="4" placeholder="占位符使用 ${name} 形式" maxlength="500" />
        </el-form-item>
        <el-form-item label="参数说明">
          <el-input v-model="smsForm.params" placeholder="逗号分隔，如 name,date,hospital" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="smsForm.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="smsDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveSms">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="typeDialogVisible" :title="typeForm.id ? '编辑字典类型' : '新增字典类型'" width="460px">
      <el-form :model="typeForm" label-width="90px">
        <el-form-item label="类型编码">
          <el-input v-model="typeForm.dictType" placeholder="如 doctor_title" maxlength="64" />
        </el-form-item>
        <el-form-item label="类型名称">
          <el-input v-model="typeForm.dictName" placeholder="如 医生职称" maxlength="50" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="typeForm.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="typeForm.remark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="typeDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveType">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="itemDialogVisible" :title="itemForm.id ? '编辑字典项' : '新增字典项'" width="460px">
      <el-form :model="itemForm" label-width="90px">
        <el-form-item label="所属类型">
          <el-input v-model="itemForm.dictType" disabled />
        </el-form-item>
        <el-form-item label="字典值">
          <el-input v-model="itemForm.itemValue" placeholder="如 1" maxlength="64" />
        </el-form-item>
        <el-form-item label="显示文本">
          <el-input v-model="itemForm.itemLabel" placeholder="如 主任医师" maxlength="64" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="itemForm.sortNo" :min="0" :max="9999" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="itemForm.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="itemDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveItem">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="previewVisible" title="短信模板预览" width="520px">
      <div class="preview-title">{{ smsPreview.templateName }}（{{ smsPreview.templateCode }}）</div>
      <div class="preview-box">{{ previewContent }}</div>
      <div class="preview-tip">示例参数：name=张三，date=2026-01-01，period=上午，hospital=贝圆医院，dept=内科，doctor=李医生，queueNo=8，pickupCode=123456</div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  fetchConfigList,
  updateConfig,
  fetchSmsTemplates,
  saveSmsTemplate,
  fetchDictTypes,
  saveDictType,
  deleteDictType,
  fetchDictItems,
  saveDictItem,
  deleteDictItem
} from '../../api/platform'

const activeTab = ref('config')

const groupLabels = {
  appointment: '预约配置',
  cancel: '退号配置',
  violation: '违约与黑名单',
  sms: '短信配置',
  audit: '审核配置',
  schedule: '排班配置',
  test: '测试配置'
}

function groupLabel(group) {
  return groupLabels[group] || group || '其他'
}

function formatTime(value) {
  if (!value) return '—'
  return String(value).replace('T', ' ').substring(0, 16)
}

/* 系统参数 */
const configQuery = ref({ group: '', keyword: '' })
const configList = ref([])
const configLoading = ref(false)
const configDialogVisible = ref(false)
const configForm = ref({ configKey: '', configValue: '', valueType: 'string', remark: '' })

const featuredDefs = [
  { key: 'appointment.days', title: '预约周期时长', unit: '天', desc: '患者可预约未来多少天内的号源' },
  { key: 'cancel.deadline_hours', title: '退号截止时长', unit: '小时', desc: '就诊开始前多少小时内允许线上退号' },
  { key: 'violation.threshold', title: '违约阈值配置', unit: '次', desc: '统计窗口内累计违约达到该次数自动加入黑名单' },
  { key: 'blacklist.months', title: '黑名单有效期', unit: '个月', desc: '自动或手动加入黑名单的默认有效期' }
]

const featuredConfigs = computed(function () {
  const map = {}
  configList.value.forEach(function (item) {
    map[item.configKey] = item
  })
  return featuredDefs.map(function (def) {
    const row = map[def.key]
    return {
      id: row ? row.id : null,
      configKey: def.key,
      title: def.title,
      unit: def.unit,
      desc: def.desc,
      configValue: row ? row.configValue : '—',
      valueType: row ? row.valueType : 'int',
      remark: row ? row.remark : def.desc
    }
  })
})

const filteredConfigs = computed(function () {
  const group = configQuery.value.group
  const kw = configQuery.value.keyword.trim().toLowerCase()
  return configList.value.filter(function (item) {
    if (group && item.configGroup !== group) return false
    if (!kw) return true
    return String(item.configKey || '').toLowerCase().indexOf(kw) !== -1 ||
      String(item.remark || '').toLowerCase().indexOf(kw) !== -1
  })
})

const groupOptions = computed(function () {
  const groups = []
  for (const item of configList.value) {
    if (item.configGroup && groups.indexOf(item.configGroup) === -1) {
      groups.push(item.configGroup)
    }
  }
  return groups
})

async function loadConfigs() {
  configLoading.value = true
  try {
    const data = await fetchConfigList({})
    configList.value = data || []
  } catch (e) {
    // 请求层已提示
  } finally {
    configLoading.value = false
  }
}

function resetConfigQuery() {
  configQuery.value = { group: '', keyword: '' }
}

function openConfigEdit(row) {
  configForm.value = {
    configKey: row.configKey,
    configValue: row.configValue,
    valueType: row.valueType,
    remark: row.remark || ''
  }
  configDialogVisible.value = true
}

async function saveConfig() {
  if (!configForm.value.configValue || !String(configForm.value.configValue).trim()) {
    ElMessage.warning('参数值不能为空')
    return
  }
  try {
    await updateConfig(configForm.value.configKey, {
      configValue: configForm.value.configValue,
      remark: configForm.value.remark
    })
    ElMessage.success('保存成功')
    configDialogVisible.value = false
    await loadConfigs()
  } catch (e) {
    // 请求层已提示
  }
}

/* 短信模板 */
const smsList = ref([])
const smsLoading = ref(false)
const smsKeyword = ref('')
const smsDialogVisible = ref(false)
const smsForm = ref({ id: null, templateCode: '', templateName: '', content: '', params: '', status: 1 })
const previewVisible = ref(false)
const smsPreview = ref({})
const previewContent = computed(function () {
  const sample = {
    name: '张三',
    date: '2026-01-01',
    period: '上午',
    hospital: '贝圆医院',
    dept: '内科',
    doctor: '李医生',
    queueNo: '8',
    pickupCode: '123456'
  }
  return String(smsPreview.value.content || '').replace(/\$\{(\w+)\}/g, function (match, key) {
    return sample[key] !== undefined ? sample[key] : match
  })
})

const filteredSms = computed(function () {
  const kw = smsKeyword.value.trim().toLowerCase()
  if (!kw) return smsList.value
  return smsList.value.filter(function (item) {
    return String(item.templateCode || '').toLowerCase().indexOf(kw) !== -1 ||
      String(item.templateName || '').toLowerCase().indexOf(kw) !== -1 ||
      String(item.content || '').toLowerCase().indexOf(kw) !== -1
  })
})

function openSmsPreview(row) {
  smsPreview.value = row
  previewVisible.value = true
}

async function loadSms() {
  smsLoading.value = true
  try {
    const data = await fetchSmsTemplates()
    smsList.value = data || []
  } catch (e) {
    // 请求层已提示
  } finally {
    smsLoading.value = false
  }
}

function openSmsAdd() {
  smsForm.value = { id: null, templateCode: '', templateName: '', content: '', params: '', status: 1 }
  smsDialogVisible.value = true
}

function openSmsEdit(row) {
  smsForm.value = {
    id: row.id,
    templateCode: row.templateCode,
    templateName: row.templateName,
    content: row.content,
    params: row.params || '',
    status: row.status === 0 ? 0 : 1
  }
  smsDialogVisible.value = true
}

async function saveSms() {
  if (!smsForm.value.templateCode.trim()) {
    ElMessage.warning('请输入模板编码')
    return
  }
  if (!smsForm.value.templateName.trim()) {
    ElMessage.warning('请输入模板名称')
    return
  }
  if (!smsForm.value.content.trim()) {
    ElMessage.warning('请输入模板内容')
    return
  }
  try {
    await saveSmsTemplate(smsForm.value)
    ElMessage.success('保存成功')
    smsDialogVisible.value = false
    await loadSms()
  } catch (e) {
    // 请求层已提示
  }
}

/* 数据字典 */
const dictTypes = ref([])
const typeLoading = ref(false)
const selectedType = ref('')
const dictItems = ref([])
const itemLoading = ref(false)
const typeDialogVisible = ref(false)
const typeForm = ref({ id: null, dictType: '', dictName: '', status: 1, remark: '' })
const itemDialogVisible = ref(false)
const itemForm = ref({ id: null, dictType: '', itemValue: '', itemLabel: '', sortNo: 0, status: 1 })

async function loadTypes() {
  typeLoading.value = true
  try {
    const data = await fetchDictTypes()
    dictTypes.value = data || []
    if (selectedType.value) {
      const stillExists = dictTypes.value.some(function (t) { return t.dictType === selectedType.value })
      if (!stillExists) selectedType.value = ''
    }
    if (!selectedType.value && dictTypes.value.length > 0) {
      selectedType.value = dictTypes.value[0].dictType
    }
    if (selectedType.value) {
      await loadItems()
    } else {
      dictItems.value = []
    }
  } catch (e) {
    // 请求层已提示
  } finally {
    typeLoading.value = false
  }
}

function onTypeSelect(row) {
  if (!row) return
  if (selectedType.value === row.dictType) return
  selectedType.value = row.dictType
  loadItems()
}

async function loadItems() {
  if (!selectedType.value) {
    dictItems.value = []
    return
  }
  itemLoading.value = true
  try {
    const data = await fetchDictItems(selectedType.value)
    dictItems.value = data || []
  } catch (e) {
    // 请求层已提示
  } finally {
    itemLoading.value = false
  }
}

function openTypeAdd() {
  typeForm.value = { id: null, dictType: '', dictName: '', status: 1, remark: '' }
  typeDialogVisible.value = true
}

function openTypeEdit(row) {
  typeForm.value = {
    id: row.id,
    dictType: row.dictType,
    dictName: row.dictName,
    status: row.status === 0 ? 0 : 1,
    remark: row.remark || ''
  }
  typeDialogVisible.value = true
}

async function saveType() {
  if (!typeForm.value.dictType.trim()) {
    ElMessage.warning('请输入类型编码')
    return
  }
  if (!typeForm.value.dictName.trim()) {
    ElMessage.warning('请输入类型名称')
    return
  }
  try {
    await saveDictType(typeForm.value)
    ElMessage.success('保存成功')
    typeDialogVisible.value = false
    await loadTypes()
  } catch (e) {
    // 请求层已提示
  }
}

function removeType(row) {
  ElMessageBox.confirm('删除字典类型「' + row.dictName + '」会同时删除其下所有字典项，确定继续吗？',
    '删除确认', { type: 'warning', confirmButtonText: '确定删除', cancelButtonText: '取消' })
    .then(async function () {
      try {
        await deleteDictType(row.id)
        ElMessage.success('删除成功')
        if (selectedType.value === row.dictType) {
          selectedType.value = ''
          dictItems.value = []
        }
        await loadTypes()
      } catch (e) {
        // 请求层已提示
      }
    }).catch(function () {})
}

function openItemAdd() {
  if (!selectedType.value) {
    ElMessage.warning('请先选择字典类型')
    return
  }
  itemForm.value = {
    id: null,
    dictType: selectedType.value,
    itemValue: '',
    itemLabel: '',
    sortNo: (dictItems.value.length + 1) * 10,
    status: 1
  }
  itemDialogVisible.value = true
}

function openItemEdit(row) {
  itemForm.value = {
    id: row.id,
    dictType: row.dictType,
    itemValue: row.itemValue,
    itemLabel: row.itemLabel,
    sortNo: row.sortNo || 0,
    status: row.status === 0 ? 0 : 1
  }
  itemDialogVisible.value = true
}

async function saveItem() {
  if (!itemForm.value.itemValue.trim()) {
    ElMessage.warning('请输入字典值')
    return
  }
  if (!itemForm.value.itemLabel.trim()) {
    ElMessage.warning('请输入显示文本')
    return
  }
  try {
    await saveDictItem(itemForm.value)
    ElMessage.success('保存成功')
    itemDialogVisible.value = false
    await loadItems()
  } catch (e) {
    // 请求层已提示
  }
}

function removeItem(row) {
  ElMessageBox.confirm('确定删除字典项「' + row.itemLabel + '」吗？', '删除确认',
    { type: 'warning', confirmButtonText: '确定删除', cancelButtonText: '取消' })
    .then(async function () {
      try {
        await deleteDictItem(row.id)
        ElMessage.success('删除成功')
        await loadItems()
      } catch (e) {
        // 请求层已提示
      }
    }).catch(function () {})
}

onMounted(function () {
  loadConfigs()
  loadSms()
  loadTypes()
})
</script>

<style scoped>
.filter-bar { display: flex; align-items: center; flex-wrap: wrap; gap: 8px; margin-bottom: 14px; }
.featured-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 14px; margin-bottom: 18px; }
.featured-card {
  border: 1px solid #eef2f7; border-radius: 12px; padding: 14px 16px;
  background: linear-gradient(180deg, #f8fafc 0%, #ffffff 100%);
}
.featured-head { display: flex; justify-content: space-between; align-items: center; gap: 8px; }
.featured-title { font-size: 14px; font-weight: bold; color: #1f2937; }
.featured-value { margin-top: 12px; color: #16a34a; }
.featured-value b { font-size: 28px; }
.featured-unit { margin-left: 4px; color: #6b7280; font-size: 13px; }
.featured-desc { margin-top: 6px; min-height: 34px; color: #6b7280; font-size: 12px; line-height: 1.5; }
.featured-foot { display: flex; justify-content: space-between; align-items: center; margin-top: 8px; }
.featured-hint { color: #9ca3af; font-size: 11px; }
.list-actions { display: flex; align-items: center; gap: 8px; }
.preview-title { font-size: 14px; font-weight: bold; color: #1f2937; margin-bottom: 10px; }
.preview-box {
  padding: 14px 16px; border-radius: 10px; background: #f0fdf4;
  border: 1px solid #bbf7d0; color: #166534; line-height: 1.8; font-size: 14px;
  word-break: break-all;
}
.preview-tip { margin-top: 10px; color: #9ca3af; font-size: 12px; line-height: 1.6; }
.f-label { color: #666; margin-left: 8px; }
.f-label:first-child { margin-left: 0; }
.list-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.list-title { font-size: 15px; font-weight: bold; }
.el-tabs :deep(.el-tabs__content) { padding-top: 6px; }
</style>
