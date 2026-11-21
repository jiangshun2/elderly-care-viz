import { createRouter, createWebHashHistory } from 'vue-router'
import BasicLayout from '@/layouts/BasicLayout.vue'
import { USE_MOCK } from '@/api/request'
import { useAppStore } from '@/stores/app'

/**
 * 路由表
 * meta.group  用于侧边栏分组
 * meta.icon   用于侧边栏图标
 * meta.title  用于页面标题 / 面包屑
 */
export const routes = [
  {
    path: '/',
    component: BasicLayout,
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/Dashboard.vue'),
        meta: { title: '数据驾驶舱', icon: 'dashboard', group: '监测总览', module: 'overview' }
      },
      {
        path: 'health',
        name: 'Health',
        component: () => import('@/views/Health.vue'),
        meta: { title: '健康指标分析', icon: 'health', group: '健康服务', module: 'health' }
      },
      {
        path: 'service',
        name: 'Service',
        component: () => import('@/views/Service.vue'),
        meta: { title: '服务需求分析', icon: 'service', group: '健康服务', module: 'service' }
      },
      {
        path: 'emergency',
        name: 'Emergency',
        component: () => import('@/views/Emergency.vue'),
        meta: { title: '紧急事件监测', icon: 'emergency', group: '应急处置', module: 'emergency' }
      },
      {
        path: 'staff',
        name: 'Staff',
        component: () => import('@/views/Staff.vue'),
        meta: { title: '人员分布与响应', icon: 'staff', group: '应急处置', module: 'staff' }
      },
      {
        path: 'archive',
        name: 'Archive',
        component: () => import('@/views/Archive.vue'),
        meta: { title: '老人健康档案', icon: 'archive', group: '基础数据', module: 'elder' }
      },
      {
        path: 'admin',
        name: 'Admin',
        component: () => import('@/views/Admin.vue'),
        meta: { title: '系统管理', icon: 'building', group: '基础数据', module: 'audit' }
      }
    ]
  },
  { path: '/login', name: 'Login', component: () => import('@/views/Login.vue'), meta: { title: '登录' } },
  { path: '/:pathMatch(.*)*', redirect: '/dashboard' }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

export const ROLE_MODULES = {
  platform_admin: ['overview', 'health', 'service', 'emergency', 'staff', 'elder', 'audit'],
  institution_manager: ['overview', 'health', 'service', 'emergency', 'staff', 'elder', 'audit'],
  community_social_worker: ['overview', 'service', 'emergency', 'elder'],
  health_followup: ['overview', 'health', 'emergency', 'elder'],
  service_dispatcher: ['overview', 'service', 'staff', 'elder'],
  frontline_service: ['service'],
  emergency_duty: ['overview', 'emergency', 'elder'],
  data_analyst: ['overview', 'health', 'service', 'emergency', 'staff']
}
const ROLE_HOME = {
  frontline_service: '/service',
  health_followup: '/health',
  service_dispatcher: '/service',
  emergency_duty: '/emergency',
  community_social_worker: '/dashboard',
  data_analyst: '/dashboard',
  institution_manager: '/dashboard',
  platform_admin: '/dashboard'
}

router.beforeEach((to) => {
  if (USE_MOCK) return to.name === 'Login' ? { name: 'Dashboard' } : true
  const token = sessionStorage.getItem('ACCESS_TOKEN')
  if (!token) return to.name === 'Login' ? true : { name: 'Login', query: { redirect: to.fullPath } }
  let profile
  try { profile = JSON.parse(sessionStorage.getItem('AUTH_PROFILE') || 'null') } catch { profile = null }
  if (!profile) return { name: 'Login' }
  useAppStore().setAuthorization(profile)
  const home = ROLE_HOME[profile.role] || '/dashboard'
  if (to.name === 'Login') return home
  const module = to.meta.module
  if (module && !(ROLE_MODULES[profile.role] || []).includes(module)) return home
  return true
})

router.afterEach((to) => {
  document.title =
    (to.meta.title ? to.meta.title + ' · ' : '') + '社区养老服务与健康监测可视化系统'
})

export default router
