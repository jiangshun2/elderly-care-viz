import { createRouter, createWebHashHistory } from 'vue-router'
import BasicLayout from '@/layouts/BasicLayout.vue'
import { USE_MOCK } from '@/api/request'
import { useCareLoopStore } from '@/stores/careLoop'
import { getCurrentUser } from '@/api/modules/auth'
import { useAppStore } from '@/stores/app'
import { clearAuth, getSessionProfile, getToken, hasPersistentToken, setSessionAuth } from '@/utils/authStorage'

/**
 * 路由表
 * meta.scope     导航分组：portal 养老服务 / workspace 社区工作台 / personal 我的 / admin 社区管理
 * meta.module    对应后端权限模块；为空表示登录即可访问
 * meta.public    免登录访问（养老服务门户）
 */
export const routes = [
  {
    path: '/demo',
    name: 'Demo',
    component: () => import('@/views/Demo.vue'),
    meta: { title: '产品体验 Demo', public: true }
  },
  {
    path: '/family',
    name: 'Family',
    component: () => import('@/views/Family.vue'),
    meta: { title: '子女端', requiresFamilyDemo: true }
  },
  {
    path: '/family/courses',
    name: 'FamilyCourses',
    component: () => import('@/views/FamilyBusiness.vue'),
    meta: { title: '我的课程', requiresFamilyDemo: true, familyBusiness: 'courses' }
  },
  {
    path: '/family/products',
    name: 'FamilyProducts',
    component: () => import('@/views/FamilyBusiness.vue'),
    meta: { title: '养老商品', requiresFamilyDemo: true, familyBusiness: 'products' }
  },
  {
    path: '/family/profile',
    name: 'FamilyProfile',
    component: () => import('@/views/FamilyBusiness.vue'),
    meta: { title: '个人中心', requiresFamilyDemo: true, familyBusiness: 'profile' }
  },
  {
    path: '/family/elders',
    name: 'FamilyElders',
    component: () => import('@/views/Family.vue'),
    meta: { title: '我的老人', requiresFamilyDemo: true, section: 'elders' }
  },
  {
    path: '/family/health',
    name: 'FamilyHealth',
    component: () => import('@/views/Family.vue'),
    meta: { title: '健康摘要', requiresFamilyDemo: true, section: 'health' }
  },
  {
    path: '/family/services',
    name: 'FamilyServices',
    component: () => import('@/views/Family.vue'),
    meta: { title: '服务进度', requiresFamilyDemo: true, section: 'services' }
  },
  {
    path: '/family/notifications',
    name: 'FamilyNotifications',
    component: () => import('@/views/Family.vue'),
    meta: { title: '通知消息', requiresFamilyDemo: true, section: 'notifications' }
  },
  {
    path: '/elder',
    name: 'Elder',
    component: () => import('@/views/Elder.vue'),
    meta: { title: '老人端', roleDemo: 'elder', section: 'home' }
  },
  {
    path: '/elder/health',
    name: 'ElderHealth',
    component: () => import('@/views/Elder.vue'),
    meta: { title: '我的健康', roleDemo: 'elder', section: 'health' }
  },
  {
    path: '/elder/service',
    name: 'ElderService',
    component: () => import('@/views/Elder.vue'),
    meta: { title: '我的服务', roleDemo: 'elder', section: 'service' }
  },
  {
    path: '/elder/followup',
    name: 'ElderFollowup',
    component: () => import('@/views/Elder.vue'),
    meta: { title: '随访安排', roleDemo: 'elder', section: 'followup' }
  },
  {
    path: '/elder/emergency',
    name: 'ElderEmergency',
    component: () => import('@/views/Elder.vue'),
    meta: { title: '紧急求助', roleDemo: 'elder', section: 'emergency' }
  },
  {
    path: '/elder/messages',
    name: 'ElderMessages',
    component: () => import('@/views/Elder.vue'),
    meta: { title: '通知消息', roleDemo: 'elder', section: 'messages' }
  },
  {
    path: '/staff-workbench',
    name: 'StaffWorkbench',
    component: () => import('@/views/StaffWorkbench.vue'),
    meta: { title: '工作人员端', roleDemo: 'staff', section: 'home' }
  },
  {
    path: '/staff-workbench/followups',
    name: 'StaffFollowups',
    component: () => import('@/views/StaffWorkbench.vue'),
    meta: { title: '健康随访', roleDemo: 'staff', section: 'followups' }
  },
  {
    path: '/staff-workbench/orders',
    name: 'StaffOrders',
    component: () => import('@/views/StaffWorkbench.vue'),
    meta: { title: '服务工单', roleDemo: 'staff', section: 'orders' }
  },
  {
    path: '/staff-workbench/events',
    name: 'StaffEvents',
    component: () => import('@/views/StaffWorkbench.vue'),
    meta: { title: '紧急事件', roleDemo: 'staff', section: 'events' }
  },
  {
    path: '/staff-workbench/elders',
    name: 'StaffElders',
    component: () => import('@/views/StaffWorkbench.vue'),
    meta: { title: '老人档案', roleDemo: 'staff', section: 'elders' }
  },
  {
    path: '/staff-workbench/tasks',
    name: 'StaffTasks',
    component: () => import('@/views/StaffWorkbench.vue'),
    meta: { title: '我的任务', roleDemo: 'staff', section: 'tasks' }
  },
  {
    path: '/community',
    name: 'CommunityConsole',
    component: () => import('@/views/CommunityConsole.vue'),
    meta: { title: '社区端', roleDemo: 'community', section: 'home' }
  },
  {
    path: '/community/elders',
    name: 'CommunityElders',
    component: () => import('@/views/CommunityConsole.vue'),
    meta: { title: '老人和家属', roleDemo: 'community', section: 'elders' }
  },
  {
    path: '/community/staff',
    name: 'CommunityStaff',
    component: () => import('@/views/CommunityConsole.vue'),
    meta: { title: '工作人员', roleDemo: 'community', section: 'staff' }
  },
  {
    path: '/community/resources',
    name: 'CommunityResources',
    component: () => import('@/views/CommunityConsole.vue'),
    meta: { title: '服务资源', roleDemo: 'community', section: 'resources' }
  },
  {
    path: '/community/orders',
    name: 'CommunityOrders',
    component: () => import('@/views/CommunityConsole.vue'),
    meta: { title: '工单管理', roleDemo: 'community', section: 'orders' }
  },
  {
    path: '/community/events',
    name: 'CommunityEvents',
    component: () => import('@/views/CommunityConsole.vue'),
    meta: { title: '紧急事件', roleDemo: 'community', section: 'events' }
  },
  {
    path: '/community/reports',
    name: 'CommunityReports',
    component: () => import('@/views/CommunityConsole.vue'),
    meta: { title: '社区报表', roleDemo: 'community', section: 'reports' }
  },
  {
    path: '/system-admin',
    name: 'SystemAdminConsole',
    component: () => import('@/views/SystemAdminConsole.vue'),
    meta: { title: '系统管理端', roleDemo: 'system', section: 'overview' }
  },
  {
    path: '/system-admin/users',
    name: 'SystemUsers',
    component: () => import('@/views/SystemAdminConsole.vue'),
    meta: { title: '用户管理', roleDemo: 'system', section: 'users' }
  },
  {
    path: '/system-admin/roles',
    name: 'SystemRoles',
    component: () => import('@/views/SystemAdminConsole.vue'),
    meta: { title: '角色权限', roleDemo: 'system', section: 'roles' }
  },
  {
    path: '/system-admin/orgs',
    name: 'SystemOrgs',
    component: () => import('@/views/SystemAdminConsole.vue'),
    meta: { title: '社区和机构', roleDemo: 'system', section: 'orgs' }
  },
  {
    path: '/system-admin/dictionaries',
    name: 'SystemDictionaries',
    component: () => import('@/views/SystemAdminConsole.vue'),
    meta: { title: '数据字典', roleDemo: 'system', section: 'dictionary' }
  },
  {
    path: '/system-admin/rules',
    name: 'SystemRules',
    component: () => import('@/views/SystemAdminConsole.vue'),
    meta: { title: '健康规则', roleDemo: 'system', section: 'rules' }
  },
  {
    path: '/system-admin/audit',
    name: 'SystemAudit',
    component: () => import('@/views/SystemAdminConsole.vue'),
    meta: { title: '审计日志', roleDemo: 'system', section: 'audit' }
  },
  {
    path: '/system-admin/settings',
    name: 'SystemSettings',
    component: () => import('@/views/SystemAdminConsole.vue'),
    meta: { title: '系统配置', roleDemo: 'system', section: 'settings' }
  },
  {
    path: '/',
    component: BasicLayout,
    redirect: '/demo',
    children: [
      // —— 养老服务门户（普通用户可浏览）——
      {
        path: 'portal',
        name: 'Portal',
        component: () => import('@/views/Portal.vue'),
        meta: { title: '养老服务', icon: 'dashboard', group: '养老服务', scope: 'portal', public: true }
      },
      {
        path: 'portal/institutions',
        name: 'PortalInstitutions',
        component: () => import('@/views/PortalInstitutions.vue'),
        meta: { title: '找养老院', icon: 'building', group: '养老服务', scope: 'portal', public: true }
      },
      {
        path: 'portal/institutions/:id',
        name: 'PortalInstitutionDetail',
        component: () => import('@/views/PortalInstitutionDetail.vue'),
        meta: { title: '机构详情', icon: 'building', group: '养老服务', scope: 'portal', public: true }
      },
      {
        path: 'portal/courses',
        name: 'PortalCourses',
        component: () => import('@/views/PortalCourses.vue'),
        meta: { title: '老年大学', icon: 'service', group: '养老服务', scope: 'portal', public: true }
      },
      {
        path: 'portal/courses/:id',
        name: 'PortalCourseDetail',
        component: () => import('@/views/PortalCourseDetail.vue'),
        meta: { title: '课程详情', icon: 'service', group: '养老服务', scope: 'portal', public: true }
      },
      {
        path: 'portal/products',
        name: 'PortalProducts',
        component: () => import('@/views/PortalProducts.vue'),
        meta: { title: '养老保健品', icon: 'health', group: '养老服务', scope: 'portal', public: true }
      },
      {
        path: 'portal/products/:id',
        name: 'PortalProductDetail',
        component: () => import('@/views/PortalProductDetail.vue'),
        meta: { title: '商品详情', icon: 'health', group: '养老服务', scope: 'portal', public: true }
      },
      {
        path: 'portal/apply',
        name: 'PortalApply',
        component: () => import('@/views/PortalApply.vue'),
        meta: { title: '机构入驻', icon: 'file', group: '养老服务', scope: 'portal', public: true }
      },
      {
        path: 'portal/consult',
        name: 'PortalConsult',
        component: () => import('@/views/PortalConsult.vue'),
        meta: { title: '养老咨询', icon: 'bell', group: '养老服务', scope: 'portal', public: true }
      },

      // —— 社区工作台（社区管理员可见全部，个人账号按授权）——
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/Dashboard.vue'),
        meta: { title: '数据驾驶舱', icon: 'dashboard', group: '社区工作台', module: 'overview' }
      },
      {
        path: 'health',
        name: 'Health',
        component: () => import('@/views/Health.vue'),
        meta: { title: '健康指标分析', icon: 'health', group: '社区工作台', module: 'health' }
      },
      {
        path: 'service',
        name: 'Service',
        component: () => import('@/views/Service.vue'),
        meta: { title: '服务需求分析', icon: 'service', group: '社区工作台', module: 'service' }
      },
      {
        path: 'emergency',
        name: 'Emergency',
        component: () => import('@/views/Emergency.vue'),
        meta: { title: '紧急事件监测', icon: 'emergency', group: '社区工作台', module: 'emergency' }
      },
      {
        path: 'staff',
        name: 'Staff',
        component: () => import('@/views/Staff.vue'),
        meta: { title: '人员分布与响应', icon: 'staff', group: '社区工作台', module: 'staff' }
      },
      {
        path: 'archive',
        name: 'Archive',
        component: () => import('@/views/Archive.vue'),
        meta: { title: '老人健康档案', icon: 'archive', group: '社区工作台', module: 'elder' }
      },

      // —— 个人中心 ——
      {
        path: 'my',
        name: 'My',
        component: () => import('@/views/My.vue'),
        meta: { title: '个人中心', icon: 'user', group: '我的', scope: 'personal', module: 'my' }
      },

      // —— 社区管理（仅社区管理员）——
      {
        path: 'admin',
        name: 'Admin',
        component: () => import('@/views/Admin.vue'),
        meta: { title: '社区管理', icon: 'shield', group: '社区管理', scope: 'admin', module: 'admin' }
      }
    ]
  },
  { path: '/login', name: 'Login', component: () => import('@/views/RoleLogin.vue'), meta: { title: '统一角色登录' } },
  { path: '/register', name: 'Register', component: () => import('@/views/Register.vue'), meta: { title: '注册', public: true } },
  { path: '/:pathMatch(.*)*', redirect: '/demo' }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

/** 社区管理员可见全部社区工作台模块 */
export const ADMIN_MODULES = ['overview', 'health', 'service', 'emergency', 'staff', 'elder']

/** 不同身份的默认首页 */
export const ROLE_HOME = {
  community_admin: '/dashboard',
  personal: '/my'
}

/** 统一登录页选中的五个演示端。未登录不能靠地址直接进入。 */
export const ROLE_DEMO_HOME = {
  family: '/family',
  elder: '/elder',
  staff: '/staff-workbench',
  community: '/community',
  system: '/system-admin'
}

function requiredDemoRole(to) {
  const path = to.path || ''
  if (path === '/family' || path.startsWith('/family/')) return 'family'
  if (path === '/elder' || path.startsWith('/elder/')) return 'elder'
  if (path === '/staff-workbench' || path.startsWith('/staff-workbench/')) return 'staff'
  if (path === '/community' || path.startsWith('/community/')) return 'community'
  if (path === '/system-admin' || path.startsWith('/system-admin/')) return 'system'
  return ''
}

/** 首次进入时用「记住我」的持久令牌恢复登录态；每次页面加载只尝试一次 */
let restoreAttempted = false

async function restorePersistentAuth() {
  if (restoreAttempted) return
  restoreAttempted = true
  if (sessionStorage.getItem('ACCESS_TOKEN') || !hasPersistentToken()) return
  const token = getToken()
  if (!token) return
  try {
    // 令牌可能是旧的/已被撤销，必须校验后端会话仍有效
    const profile = await getCurrentUser()
    setSessionAuth(token, profile)
  } catch {
    clearAuth()
  }
}

router.beforeEach(async (to) => {
  // 五个业务端先按演示身份分流。旧驾驶舱仍走下面的模块权限，互不替代。
  const demoRole = requiredDemoRole(to)
  if (demoRole) {
    const current = sessionStorage.getItem('ROLE_DEMO_ROLE')
    if (!current) return { name: 'Login', query: { redirect: to.fullPath, role: demoRole } }
    if (current !== demoRole) return { path: ROLE_DEMO_HOME[current] || '/demo' }
    if (!USE_MOCK) {
      try { await useCareLoopStore().hydrate() } catch { /* 接口失败时页面保留空列表，不把模拟数据填回去 */ }
    }
    return true
  }
  if (USE_MOCK) {
    if (to.name === 'Login') return true
    return true
  }
  await restorePersistentAuth()
  const token = getToken()
  const isPublic = to.meta?.public === true

  if (!token) {
    if (isPublic) return true
    return to.name === 'Login' ? true : { name: 'Login', query: { redirect: to.fullPath } }
  }

  const profile = getSessionProfile()
  if (!profile) {
    // 有令牌但资料缺失：清理后重新登录，避免在登录页原地打转
    clearAuth()
    return isPublic ? true : { name: 'Login', query: { redirect: to.fullPath } }
  }
  useAppStore().setAuthorization(profile)

  if (to.name === 'Login') {
    const demoRole = sessionStorage.getItem('ROLE_DEMO_ROLE')
    if (demoRole && ROLE_DEMO_HOME[demoRole]) return ROLE_DEMO_HOME[demoRole]
    return ROLE_HOME[profile.role] || '/portal'
  }

  const module = to.meta?.module
  if (!module) return true
  // 社区管理员全通；个人账号按社区管理员分配的模块放行
  const allowed = profile.role === 'community_admin'
    ? ADMIN_MODULES.concat(['my', 'admin', 'portal'])
    : ['my', 'portal'].concat(profile.modules || [])
  if (!allowed.includes(module)) {
    return { name: 'My' }
  }
  return true
})

router.afterEach((to) => {
  document.title =
    (to.meta.title ? to.meta.title + ' · ' : '') + '社区养老服务平台'
})

export default router
