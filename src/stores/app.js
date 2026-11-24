import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { COMMUNITIES } from '@/api/mock/communities'
import { getToken } from '@/utils/authStorage'

/**
 * 全局状态：社区筛选、时间范围、告警通知
 */
export const useAppStore = defineStore('app', () => {
  // 当前选中的社区（'all' 表示全部）
  const community = ref('all')
  // 时间范围（天）
  const days = ref(30)
  // 告警列表
  const notices = ref([])
  // 侧边栏折叠
  const collapsed = ref(false)
  // 数据刷新信号（各页面 watch 后重新拉取接口）
  const refreshKey = ref(0)
  const authorization = ref(null)
  const authorizedCommunities = ref([])
  // 待办与超时汇总（顶栏入口与侧边栏圆点共用，避免重复请求）
  const todo = ref({ pending: 0, overdue: 0, generatedAt: '', communityLabel: '', emergency: {}, orders: {}, followup: {}, escalations: {} })

  const allCommunityOptions = COMMUNITIES.map((c) => ({
    label: c.name,
    value: c.id,
    elders: c.elders,
    staff: c.staff
  }))
  const communityOptions = computed(() => {
    if (!authorization.value) return allCommunityOptions
    const knownById = new Map(allCommunityOptions.map((item) => [item.value, item]))
    return authorizedCommunities.value.map((item) => {
      const known = knownById.get(item.id)
      return { label: item.name, value: item.id, elders: known?.elders, staff: known?.staff }
    })
  })

  /** 当前账号可访问的模块：社区管理员全通；个人账号为固定模块 + 社区管理员分配的模块 */
  const allowedModules = computed(() => {
    const role = authorization.value?.role
    if (!role) return []
    if (role === 'community_admin') {
      return ['overview', 'health', 'service', 'emergency', 'staff', 'elder', 'todo', 'export', 'audit', 'admin', 'portal', 'my', 'institution']
    }
    return ['portal', 'my', 'todo'].concat(authorization.value?.modules || [])
  })

  const communityName = computed(() => {
    if (community.value === 'all') return '全部社区'
    return communityOptions.value.find((item) => item.value === community.value)?.label || '已授权社区'
  })

  // 组装给后端的通用查询参数
  const queryParams = computed(() => ({
    community: community.value === 'all' ? undefined : community.value,
    days: days.value
  }))

  function setCommunity(v) {
    community.value = v
  }
  function setAuthorization(profile) {
    authorization.value = profile || null
    authorizedCommunities.value = profile?.communities || []
    if (profile && !profile.allCommunities) {
      const allowed = (profile.communities || []).map((item) => item.id)
      if (!allowed.includes(community.value)) community.value = allowed[0] || 'all'
    }
    if (!profile) community.value = 'all'
  }
  /** 拉取待办与超时汇总，失败时静默降级（不影响页面其他数据） */
  async function loadTodo() {
    if (String(import.meta.env.VITE_USE_MOCK ?? 'true') === 'true') return
    // 访客没有令牌，请求会 401 并被拦截器跳回登录页，这里直接跳过
    if (!getToken()) return
    try {
      const { getTodoSummary } = await import('@/api/modules/todo')
      const data = await getTodoSummary()
      todo.value = {
        ...todo.value,
        ...data,
        communityLabel: data.community ? communityName.value : '全部社区',
        emergency: data.emergency || {},
        orders: data.orders || {},
        followup: data.followup || {},
        escalations: data.escalations || {}
      }
    } catch {
      /* 顶栏入口在失败时保持隐藏 */
    }
  }

  function setDays(v) {
    days.value = v
  }
  function setNotices(list) {
    notices.value = list || []
  }
  function toggleCollapse() {
    collapsed.value = !collapsed.value
  }

  return {
    community,
    communityName,
    communityOptions,
    authorization,
    days,
    notices,
    collapsed,
    refreshKey,
    todo,
    loadTodo,
    allowedModules,
    queryParams,
    setCommunity,
    setAuthorization,
    setDays,
    setNotices,
    toggleCollapse
  }
})
