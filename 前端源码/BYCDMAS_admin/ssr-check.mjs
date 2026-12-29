import { createSSRApp } from 'vue'
import { renderToString } from 'vue/server-renderer'
import ElementPlus from 'element-plus'
import { createRouter, createMemoryHistory } from 'vue-router'

import Workbench from './src/views/doctor/Workbench.vue'
import DoctorSchedule from './src/views/doctor/Schedule.vue'
import StopApply from './src/views/doctor/StopApply.vue'
import Profile from './src/views/doctor/Profile.vue'
import Home from './src/views/Home.vue'

const store = { adminToken: 'mock-token-doctor', adminRole: 'doctor', adminName: '马敏医生' }
globalThis.localStorage = {
  getItem: (k) => (k in store ? store[k] : null),
  setItem: (k, v) => { store[k] = String(v) },
  removeItem: (k) => { delete store[k] }
}

const warnings = []
const origWarn = console.warn
console.warn = (...args) => { warnings.push(args.map(String).join(' ')) }

async function render(name, comp, path) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/', component: { template: '<div/>' } },
      { path: '/home', component: { template: '<div/>' } },
      { path: '/review', component: { template: '<div/>' } },
      { path: '/doctor/schedule', component: { template: '<div/>' } },
      { path: '/doctor/stop-apply', component: { template: '<div/>' } },
      { path: '/doctor/profile', component: { template: '<div/>' } },
      { path: '/doctor/workbench', component: { template: '<div/>' } }
    ]
  })
  router.push(path)
  await router.isReady()
  const app = createSSRApp(comp)
  app.use(router)
  app.use(ElementPlus)
  try {
    const html = await renderToString(app)
    const text = html.replace(/<[^>]+>/g, ' ').replace(/\s+/g, ' ').trim()
    console.log('\n=== ' + name + ' OK, html ' + html.length + ' chars')
    console.log(text.slice(0, 420))
    return html
  } catch (e) {
    console.log('\n=== ' + name + ' FAILED: ' + e.message)
    console.log(e.stack && e.stack.split('\n').slice(0, 6).join('\n'))
    return ''
  }
}

await render('Workbench', Workbench, '/doctor/workbench')
await render('DoctorSchedule', DoctorSchedule, '/doctor/schedule')
await render('StopApply', StopApply, '/doctor/stop-apply')
await render('Profile', Profile, '/doctor/profile')
await render('Home(doctor)', Home, '/home')

console.warn = origWarn
await new Promise(r => setTimeout(r, 1200))
console.log('\n=== warnings (' + warnings.length + ')')
warnings.slice(0, 15).forEach(w => console.log(' - ' + w.slice(0, 200)))
