<template>
  <el-container class="layout">
    <el-aside width="220px">
      <div class="logo">贝圆成丹管理后台</div>
      <el-menu router :default-active="$route.path" background-color="#001529"
               text-color="#bbb" active-text-color="#fff">
        <el-menu-item v-for="m in menus" :key="m.path" :index="m.path">
          {{ m.title }}
        </el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="topbar">
        <span>{{ pageTitle }}</span>
        <span>
          <el-tag type="primary">{{ roleName }}</el-tag>
          <b style="margin-left: 8px">{{ adminName }}</b>
          <el-button link type="danger" style="margin-left: 16px" @click="logout">退出登录</el-button>
        </span>
      </el-header>
      <el-main><router-view /></el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const appRouter = useRouter()

const role = localStorage.getItem('adminRole') || 'admin'
const adminName = localStorage.getItem('adminName') || ''

const roleNames = { admin: '平台管理员', hospital: '医院管理员', doctor: '医生' }
const roleName = roleNames[role] || role

// 菜单直接从路由表生成，meta.roles 包含当前角色才显示
const menus = computed(function () {
  const children = appRouter.options.routes[1].children
  const result = []
  for (let i = 0; i < children.length; i++) {
    const item = children[i]
    if (item.meta && item.meta.roles && item.meta.roles.indexOf(role) !== -1) {
      result.push({ path: '/' + item.path, title: menuTitle(item.meta) })
    }
  }
  return result
})

// 同一路由对不同角色可以有不同的菜单名，例如“医生管理”在医院管理员侧叫“本院医生”
function menuTitle(meta) {
  if (meta && meta.titleFor && meta.titleFor[role]) { return meta.titleFor[role] }
  return (meta && meta.title) || ''
}

const pageTitle = computed(function () {
  return menuTitle(route.meta)
})

function logout() {
  localStorage.removeItem('adminToken')
  localStorage.removeItem('adminRole')
  localStorage.removeItem('adminName')
  appRouter.push('/login')
}
</script>

<style scoped>
.layout { height: 100vh; }
.logo {
  height: 60px; line-height: 60px; color: #fff; text-align: center;
  background: #0e1b2a; font-weight: bold; font-size: 15px; letter-spacing: 1px;
}
.el-aside { background: #0e1b2a; }
.el-menu { border-right: none; padding-top: 6px; }
.el-menu-item { height: 48px; line-height: 48px; }
.el-menu-item:hover { background: rgba(255,255,255,.06); }
.topbar {
  background: #fff; display: flex; justify-content: space-between; align-items: center;
  box-shadow: 0 1px 4px rgba(0,0,0,.05); height: 56px; padding: 0 20px;
}
.page-title { font-size: 17px; font-weight: bold; color: #1f2937; }
.top-right { display: flex; align-items: center; gap: 10px; }
</style>

