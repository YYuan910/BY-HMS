import { createRouter, createWebHashHistory } from 'vue-router'

const routes = [
  { path: '/login', component: () => import('./views/Login.vue') },
  {
    path: '/',
    component: () => import('./views/Layout.vue'),
    redirect: '/home',
    children: [
      { path: 'home', component: () => import('./views/Home.vue'),
        meta: { title: '首页', roles: ['admin', 'hospital', 'doctor'] } },
      { path: 'hospital', component: () => import('./views/Hospital.vue'),
        meta: { title: '医院管理', roles: ['admin'] } },
      { path: 'doctor', component: () => import('./views/Doctor.vue'),
        meta: { title: '医生管理', roles: ['admin', 'hospital'], titleFor: { hospital: '本院医生' } } },
      { path: 'doctor-audit', component: () => import('./views/DoctorAudit.vue'),
        meta: { title: '医生审核', roles: ['admin', 'hospital'] } },
      { path: 'dept', component: () => import('./views/Dept.vue'),
        meta: { title: '科室管理', roles: ['hospital'] } },
      { path: 'review', component: () => import('./views/Review.vue'),
        meta: { title: '评价反馈', roles: ['admin', 'hospital'] } },
      { path: 'schedule', component: () => import('./views/Schedule.vue'),
        meta: { title: '排班管理', roles: ['hospital'] } },
      { path: 'stop-apply', component: () => import('./views/StopApplyAudit.vue'),
        meta: { title: '停诊审批', roles: ['hospital', 'admin'] } },
      { path: 'appointment', component: () => import('./views/AppointmentList.vue'),
        meta: { title: '预约管理', roles: ['hospital', 'admin'] } },
      { path: 'blacklist', component: () => import('./views/Blacklist.vue'),
        meta: { title: '黑名单管理', roles: ['admin'] } },
      { path: 'platform/monitor', component: () => import('./views/platform/Monitor.vue'),
        meta: { title: '全平台监控', roles: ['admin'] } },
      { path: 'platform/config', component: () => import('./views/platform/Config.vue'),
        meta: { title: '系统配置', roles: ['admin'] } },

      // ===== 医生端：对应后端医生端四组接口 =====
      { path: 'doctor/workbench', component: () => import('./views/doctor/Workbench.vue'),
        meta: { title: '工作台', roles: ['doctor'] } },
      { path: 'doctor/schedule', component: () => import('./views/doctor/Schedule.vue'),
        meta: { title: '我的排班', roles: ['doctor'] } },
      { path: 'doctor/stop-apply', component: () => import('./views/doctor/StopApply.vue'),
        meta: { title: '停诊与替诊', roles: ['doctor'] } },
      { path: 'doctor/profile', component: () => import('./views/doctor/Profile.vue'),
        meta: { title: '个人资料', roles: ['doctor'] } }
    ]
  }
]

const router = createRouter({ history: createWebHashHistory(), routes })

router.beforeEach(function (to) {
  const token = localStorage.getItem('adminToken')
  const role = localStorage.getItem('adminRole')

  if (to.path === '/login') {
    if (token) { return '/' }
    return true
  }
  if (!token) { return '/login' }
  if (to.meta && to.meta.roles && to.meta.roles.indexOf(role) === -1) {
    return '/home'
  }
})

export default router