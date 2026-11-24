<template>
  <header class="top">
    <div class="top__left">
      <button class="top__toggle" @click="store.toggleCollapse()" title="折叠菜单" aria-label="折叠或展开侧边导航">
        <AppIcon name="menu" :size="19" />
      </button>
      <div class="top__crumb">
        <span class="top__crumb-main">{{ pageTitle }}</span>
        <span class="top__crumb-sep">/</span>
        <span class="top__crumb-sub">{{ store.communityName }}</span>
      </div>
      <el-tooltip v-if="isMock" :content="mockHint" placement="bottom">
        <span class="top__data-mode" role="status">模拟数据</span>
      </el-tooltip>
    </div>

    <div class="top__right">
      <!-- 社区筛选（访客无社区范围，隐藏） -->
      <template v-if="isLoggedIn">
      <div class="top__filter">
        <AppIcon name="building" :size="15" class="top__filter-icon" />
        <el-select
          v-model="community"
          size="small"
          class="top__select"
          placeholder="选择社区"
          @change="onCommunityChange"
        >
          <el-option v-if="isMock || store.authorization?.allCommunities" label="全部社区" value="all" />
          <el-option
            v-for="c in store.communityOptions"
            :key="c.value"
            :label="c.elders == null ? c.label : `${c.label}（${c.elders}人）`"
            :value="c.value"
          />
        </el-select>
      </div>

      </template>

      <!-- 时间范围（访客无时间口径，隐藏） -->
      <div class="top__filter" v-if="isLoggedIn">
        <AppIcon name="calendar" :size="15" class="top__filter-icon" />
        <el-select v-model="days" size="small" class="top__select top__select--sm" @change="onDaysChange">
          <el-option label="近 7 天" :value="7" />
          <el-option label="近 30 天" :value="30" />
          <el-option label="近 90 天" :value="90" />
        </el-select>
      </div>

      <!-- 刷新 -->
      <button class="top__btn" title="刷新数据" aria-label="刷新当前页面数据" @click="emit('refresh')">
        <AppIcon name="refresh" :size="17" />
      </button>

      <!-- 待办与超时 -->
      <el-popover v-if="showTodo" placement="bottom-end" :width="304" trigger="click" popper-class="todo-pop">
        <template #reference>
          <button type="button" class="top__btn top__todo" :class="{ 'top__todo--overdue': todo.overdue > 0 }" :aria-label="todoLabel" :title="todoLabel">
            <span class="top__todo-text">待办 {{ todo.pending }}</span>
            <span v-if="todo.overdue > 0" class="top__todo-badge">{{ todo.overdue }}</span>
          </button>
        </template>
        <div class="todo-pop__title">
          <span>待办与超时（{{ todo.communityLabel }}）</span>
          <span class="todo-pop__time">{{ todo.generatedAt || '' }}</span>
        </div>
        <button type="button" class="todo-pop__row" @click="goTodo('/emergency')">
          <span class="todo-pop__name">紧急事件</span>
          <span class="todo-pop__num">待办 {{ todo.emergency.pending }}</span>
          <span class="todo-pop__over" v-if="todo.emergency.overdue">超时 {{ todo.emergency.overdue }}</span>
        </button>
        <button type="button" class="todo-pop__row" @click="goTodo('/service')">
          <span class="todo-pop__name">服务工单</span>
          <span class="todo-pop__num">待办 {{ todo.orders.pending }}</span>
          <span class="todo-pop__over" v-if="todo.orders.overdue">超时 {{ todo.orders.overdue }}</span>
        </button>
        <button type="button" class="todo-pop__row" @click="goTodo('/health')">
          <span class="todo-pop__name">健康随访</span>
          <span class="todo-pop__num">待办 {{ todo.followup.pending }}</span>
          <span class="todo-pop__over" v-if="todo.followup.overdue">超期 {{ todo.followup.overdue }}</span>
        </button>
        <button v-if="todo.escalations?.pendingAck" type="button" class="todo-pop__row" @click="goTodo('/emergency')">
          <span class="todo-pop__name">升级待确认</span>
          <span class="todo-pop__num">{{ todo.escalations.pendingAck }} 条未确认</span>
          <span class="todo-pop__over">待确认</span>
        </button>
        <p class="todo-pop__hint">超时口径：{{ slaHint }}</p>
      </el-popover>

      <!-- 告警 -->
      <el-popover placement="bottom-end" :width="320" trigger="click" popper-class="notice-pop">
        <template #reference>
          <button type="button" class="top__btn top__btn--bell" aria-label="实时告警通知">
            <AppIcon name="bell" :size="17" />
            <span class="top__badge" v-if="store.notices.length">{{ store.notices.length }}</span>
          </button>
        </template>
        <div class="notice">
          <div class="notice__head">实时告警通知</div>
          <ul class="notice__list">
            <li v-for="n in store.notices" :key="n.id" class="notice__item">
              <span class="notice__dot" :class="`notice__dot--${n.level}`"></span>
              <div class="notice__body">
                <div class="notice__title">{{ n.title }}</div>
                <div class="notice__time">{{ n.time }}</div>
              </div>
            </li>
            <li v-if="!store.notices.length" class="notice__empty">暂无告警</li>
          </ul>
        </div>
      </el-popover>

      <!-- 用户 -->
      <div class="top__user">
        <template v-if="isLoggedIn">
          <div class="top__avatar">{{ userInitial }}</div>
          <div class="top__user-info">
            <div class="top__user-name">{{ userName }}</div>
            <div class="top__user-role">{{ roleName }}</div>
          </div>
          <button v-if="!isMock" type="button" class="top__logout" @click="onLogout">退出</button>
        </template>
        <el-button v-else type="primary" size="small" @click="router.push('/login')">登录</el-button>
      </div>
    </div>
  </header>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { useRouter } from 'vue-router'
import AppIcon from '@/components/AppIcon.vue'
import { useAppStore } from '@/stores/app'
import { logout } from '@/api/modules/auth'
import { clearAuth } from '@/utils/authStorage'

const emit = defineEmits(['refresh'])

const route = useRoute()
const router = useRouter()
const store = useAppStore()
const isMock = String(import.meta.env.VITE_USE_MOCK ?? 'true') === 'true'
const profile = ref(readProfile())
const isLoggedIn = computed(() => !!profile.value?.role)
const userName = computed(() => profile.value?.displayName || '访客')
const userInitial = computed(() => (profile.value?.displayName || '访客').slice(0, 1))
const ROLE_NAMES = { community_admin: '社区管理员', personal: '个人账号' }
const roleName = computed(() => profile.value?.roleLabel || ROLE_NAMES[profile.value?.role] || '访客')
const mockHint = computed(() => store.community === 'all'
  ? '当前展示固定种子的模拟数据，仅用于功能演示。'
  : '模拟图表仍为全局样本；老人、工单、事件和人员列表可按社区筛选，图表数值不代表该社区。')

const community = ref(store.community)
const days = ref(store.days)

/* ---------- 待办与超时 ---------- */
const todo = computed(() => store.todo)
const showTodo = computed(() => !isMock && todo.value.pending > 0)
const todoLabel = computed(() => `待办 ${todo.value.pending} 项，其中超时 ${todo.value.overdue} 项`)
const slaHint = computed(() => {
  const s = todo.value.sla
  if (!s) return '紧急 5 分钟内受理'
  return `紧急 ${s['紧急']?.受理 ?? 5} 分钟受理 / ${s['紧急']?.到场 ?? 15} 分钟到场；待派单超 ${s['待派单'] ?? 30} 分钟`
})

const loadTodo = () => (isLoggedIn.value ? store.loadTodo() : null)

function goTodo(path) {
  router.push(path)
}

watch(
  () => store.community,
  (v) => (community.value = v)
)
watch(
  () => store.days,
  (v) => (days.value = v)
)

const pageTitle = computed(() => route.meta.title || '首页')

/* 定时轮询兜底：SSE 丢事件或长时间停留时，红点与台账仍能对齐 */
let todoTimer = null
onMounted(() => {
  loadTodo()
  todoTimer = setInterval(loadTodo, 60_000)
})
onBeforeUnmount(() => { if (todoTimer) clearInterval(todoTimer) })
watch(() => [store.community, store.refreshKey], loadTodo)

function onCommunityChange(v) {
  store.setCommunity(v)
  emit('refresh')
}
function onDaysChange(v) {
  store.setDays(v)
  emit('refresh')
}

function readProfile() {
  try { return JSON.parse(sessionStorage.getItem('AUTH_PROFILE') || 'null') } catch { return null }
}

async function onLogout() {
  try { await logout() } catch { /* 本地清理仍须完成 */ }
  clearAuth()
  store.setAuthorization(null)
  profile.value = null
  await router.replace('/login')
}
</script>

<style lang="scss" scoped>
.top {
  height: 58px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 18px;
  background: $panel;
  border-bottom: 1px solid $border;
  box-shadow: $shadow-sm;
  z-index: 10;
}

@media (max-width: 900px) {
  .top { min-height: 58px; height: auto; padding: 8px 12px; align-items: flex-start; flex-direction: column; gap: 8px; }
  .top__left, .top__right { width: 100%; min-width: 0; }
  .top__left { gap: 8px; }
  .top__crumb { min-width: 0; overflow: hidden; }
  .top__crumb-main, .top__crumb-sub { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
  .top__right { flex-wrap: wrap; gap: 7px; }
  .top__filter { min-width: 0; flex: 0 0 auto; }
  .top__select { width: min(42vw, 165px); }
  .top__select--sm { width: 92px; }
  .top__user { margin-left: auto; padding-left: 8px; }
  .top__user-info { display: none; }
}

@media (max-width: 480px) {
  .top { padding: 8px 10px; gap: 6px; }
  .top__right { gap: 6px; }
  .top__filter { flex: 1 1 44%; }
  .top__select { width: 100%; }
  .top__select--sm { width: 100%; }
  .top__filter-icon { display: none; }
  .top__todo { padding: 0 7px; }
}

.top__left,
.top__right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.top__toggle {
  width: 32px;
  height: 32px;
  border: none;
  border-radius: 8px;
  background: $panel-sub;
  color: $text-2;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background .16s ease, color .16s ease;

  &:hover {
    background: $primary-soft;
    color: $primary;
  }
}

.top__crumb {
  display: flex;
  align-items: baseline;
  gap: 7px;
}

.top__crumb-main {
  font-size: 15px;
  font-weight: 600;
  color: $text-1;
}

.top__crumb-sep {
  color: $text-3;
}

.top__crumb-sub {
  font-size: 13px;
  color: $text-2;
}

.top__data-mode {
  flex: 0 0 auto;
  padding: 4px 8px;
  border-radius: 999px;
  color: #9a6200;
  background: #fff5dc;
  font-size: 11px;
  cursor: help;
}

.top__filter {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 0 8px 0 10px;
  height: 32px;
  border-radius: 8px;
  background: $panel-sub;
  border: 1px solid $border-soft;
}

.top__filter-icon {
  color: $text-3;
}

.top__select {
  width: 165px;

  :deep(.el-select__wrapper) {
    box-shadow: none !important;
    background: transparent;
    padding: 0;
    min-height: 30px;
  }

  :deep(.el-select__selected-item) {
    font-size: 13px;
    color: $text-1;
    font-weight: 500;
  }
}

.top__select--sm {
  width: 108px;
}

.top__btn {
  position: relative;
  width: 32px;
  height: 32px;
  border: none;
  border-radius: 8px;
  background: $panel-sub;
  color: $text-2;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background .16s ease, color .16s ease;

  &:hover {
    background: $primary-soft;
    color: $primary;
  }
}

.top__badge {
  position: absolute;
  top: -3px;
  right: -3px;
  min-width: 15px;
  height: 15px;
  padding: 0 4px;
  border-radius: 8px;
  background: $red;
  color: #fff;
  font-size: 10px;
  line-height: 15px;
  text-align: center;
  font-weight: 600;
}

.top__user {
  display: flex;
  align-items: center;
  gap: 9px;
  padding-left: 12px;
  border-left: 1px solid $border-soft;
}

.top__avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: linear-gradient(135deg, $primary, $purple);
  color: #fff;
  font-size: 13px;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
}

.top__user-name {
  font-size: 13px;
  font-weight: 600;
  color: $text-1;
  line-height: 1.2;
}

.top__user-role {
  font-size: 11px;
  color: $text-3;
  margin-top: 1px;
}

.top__logout { border: 0; padding: 5px 8px; color: $text-2; background: transparent; cursor: pointer; }
.top__logout:hover { color: $primary; }
.top__todo {
  position: relative;
  width: auto;
  gap: 6px;
  padding: 0 10px;
  border: 1px solid $border;
  border-radius: 7px;
  font-size: 12.5px;
  color: $text-2;

  &--overdue {
    border-color: rgba(229, 84, 75, .45);
    color: $red;
  }
}

.top__todo-text { white-space: nowrap; }

@media (max-width: 900px) {
  .top__todo { padding: 0 8px; }

  .top__todo-text { display: none; }
}

.top__todo-badge {
  min-width: 18px;
  height: 18px;
  padding: 0 5px;
  border-radius: 9px;
  background: $red;
  color: #fff;
  font-size: 11px;
  line-height: 18px;
  text-align: center;
}

.todo-pop {
  &__title {
    display: flex;
    justify-content: space-between;
    align-items: baseline;
    gap: 8px;
    padding-bottom: 8px;
    margin-bottom: 4px;
    border-bottom: 1px solid $border-soft;
    font-size: 12.5px;
    color: $text-1;
  }

  &__time { font-size: 11px; color: $text-3; }

  &__row {
    display: flex;
    align-items: center;
    gap: 8px;
    width: 100%;
    padding: 7px 4px;
    border: 0;
    border-radius: 6px;
    background: transparent;
    cursor: pointer;
    font-size: 12.5px;
    color: $text-1;
    text-align: left;

    &:hover { background: $panel-sub; }
    &:focus-visible { outline: 2px solid $primary; outline-offset: 1px; }
  }

  &__name { flex: none; width: 72px; color: $text-2; }
  &__num { flex: 1; color: $text-1; }
  &__over { flex: none; color: $red; font-size: 12px; }

  &__hint {
    margin: 6px 0 0;
    font-size: 11px;
    line-height: 1.5;
    color: $text-3;
  }
}
</style>

<style lang="scss">
.notice-pop {
  padding: 0 !important;
}

.notice {
  &__head {
    font-size: 13px;
    font-weight: 600;
    color: $text-1;
    padding: 12px 14px;
    border-bottom: 1px solid $border-soft;
  }

  &__list {
    max-height: 300px;
    overflow-y: auto;
    padding: 6px 0;
  }

  &__item {
    display: flex;
    gap: 9px;
    padding: 9px 14px;
    transition: background .15s ease;

    &:hover {
      background: $panel-sub;
    }
  }

  &__dot {
    width: 7px;
    height: 7px;
    border-radius: 50%;
    margin-top: 5px;
    flex-shrink: 0;

    &--danger { background: $red; }
    &--warning { background: $amber; }
    &--info { background: $primary; }
  }

  &__title {
    font-size: 12.5px;
    color: $text-1;
    line-height: 1.5;
  }

  &__time {
    font-size: 11px;
    color: $text-3;
    margin-top: 3px;
  }

  &__empty {
    padding: 22px;
    text-align: center;
    font-size: 12.5px;
    color: $text-3;
  }
}
.top__todo {
  position: relative;
  width: auto;
  gap: 6px;
  padding: 0 10px;
  border: 1px solid $border;
  border-radius: 7px;
  font-size: 12.5px;
  color: $text-2;

  &--overdue {
    border-color: rgba(229, 84, 75, .45);
    color: $red;
  }
}

.top__todo-text { white-space: nowrap; }

@media (max-width: 900px) {
  .top__todo { padding: 0 8px; }

  .top__todo-text { display: none; }
}

.top__todo-badge {
  min-width: 18px;
  height: 18px;
  padding: 0 5px;
  border-radius: 9px;
  background: $red;
  color: #fff;
  font-size: 11px;
  line-height: 18px;
  text-align: center;
}

.todo-pop {
  &__title {
    display: flex;
    justify-content: space-between;
    align-items: baseline;
    gap: 8px;
    padding-bottom: 8px;
    margin-bottom: 4px;
    border-bottom: 1px solid $border-soft;
    font-size: 12.5px;
    color: $text-1;
  }

  &__time { font-size: 11px; color: $text-3; }

  &__row {
    display: flex;
    align-items: center;
    gap: 8px;
    width: 100%;
    padding: 7px 4px;
    border: 0;
    border-radius: 6px;
    background: transparent;
    cursor: pointer;
    font-size: 12.5px;
    color: $text-1;
    text-align: left;

    &:hover { background: $panel-sub; }
    &:focus-visible { outline: 2px solid $primary; outline-offset: 1px; }
  }

  &__name { flex: none; width: 72px; color: $text-2; }
  &__num { flex: 1; color: $text-1; }
  &__over { flex: none; color: $red; font-size: 12px; }

  &__hint {
    margin: 6px 0 0;
    font-size: 11px;
    line-height: 1.5;
    color: $text-3;
  }
}
</style>
