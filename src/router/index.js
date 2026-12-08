import { createRouter, createWebHashHistory } from 'vue-router'
import BasicLayout from '@/layouts/BasicLayout.vue'
import { USE_MOCK } from '@/api/request'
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
    path: '/elder',
    name: 'Elder',
    component: () => import('@/views/Elder.vue'),
    meta: { title: '老人端', public: true, roleDemo: true }
  },
  {
    path: '/staff-workbench',
    name: 'StaffWorkbench',
    component: () => import('@/views/StaffWorkbench.vue'),
    meta: { title: '工作人员端', public: true, roleDemo: true }
  },
  {
    path: '/community',
    name: 'CommunityConsole',
    component: () => import('@/views/CommunityConsole.vue'),
    meta: { title: '社区端', public: true, roleDemo: true }
  },
  {
    path: '/system-admin',
    name: 'SystemAdminConsole',
    component: () => import('@/views/SystemAdminConsole.vue'),
    meta: { title: '系统管理端', public: true, roleDemo: true }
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
  if (USE_MOCK) {
    if (to.name === 'Login') return true
    if (to.meta?.requiresFamilyDemo && sessionStorage.getItem('FAMILY_DEMO_AUTH') !== '1') {
      return { name: 'Login', query: { redirect: to.fullPath, role: 'family' } }
    }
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
