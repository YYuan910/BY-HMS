<template>
  <div class="login-wrap">
    <el-card class="login-card">
      <h2>贝圆成丹 · 管理后台</h2>
      <el-form :model="form" @keyup.enter="onLogin">
        <el-form-item>
          <el-input v-model="form.account" placeholder="手机号" />
        </el-form-item>
        <el-form-item>
          <el-input v-model="REMOVED_EXPOSED_CREDENTIAL" type="password" show-password placeholder="密码" />
        </el-form-item>
        <el-button type="primary" style="width: 100%" :loading="loading" @click="onLogin">
          登 录
        </el-button>
      </el-form>

      <el-alert title="使用医院管理员或医生的手机号 + 密码登录（居民账号无管理端权限）"
                type="info" :closable="false" style="margin-top: 16px" />
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import http from '../utils/request'

const router = useRouter()
const loading = ref(false)
const form = reactive({ account: '', password: '' })

const ROLE_MAP = { 2: 'doctor', 3: 'hospital', 4: 'admin' }

async function onLogin() {
  if (!form.account || !REMOVED_EXPOSED_CREDENTIAL) {
    ElMessage.warning('请输入手机号和密码')
    return
  }
  loading.value = true
  try {
    const data = await http.post('/auth/login', {
      phone: form.account.trim(),
      password: REMOVED_EXPOSED_CREDENTIAL
    })
    const userType = data && data.account ? data.account.userType : null
    const role = ROLE_MAP[userType]
    if (!role) {
      ElMessage.error('该账号没有管理端权限')
      return
    }
    localStorage.setItem('adminToken', data.tokenValue)
    localStorage.setItem('adminRole', role)
    localStorage.setItem('adminName', (data.account && (data.account.nickname || data.account.phone)) || '管理员')
    ElMessage.success('登录成功')
    router.push('/')
  } catch (e) {
    // 请求层已提示
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>

.login-wrap {
  height: 100vh;
  display: flex; align-items: center; justify-content: center;
  background: linear-gradient(135deg, #16a34a, #0e7490 60%, #0e1b2a);
}
.login-card {
  width: 380px; padding: 10px 20px;
  border-radius: 16px !important;
  box-shadow: 0 20px 60px rgba(0, 30, 20, .35) !important;
}
h2 { text-align: center; margin-bottom: 20px; color: #1f2937; }
</style>


