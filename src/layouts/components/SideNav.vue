<template>
  <aside class="side" :class="{ 'side--collapsed': collapsed, 'side--mobile-open': mobileOpen }">
    <button class="side__mobile-toggle" type="button" aria-controls="primary-navigation" :aria-expanded="mobileOpen" @click="mobileOpen = !mobileOpen">{{ mobileOpen ? '收起导航' : '打开导航' }}</button>
    <div class="side__logo">
      <div class="side__mark">
        <svg viewBox="0 0 32 32" width="20" height="20" fill="none">
          <path d="M6 22V12l10-6 10 6v10" stroke="#fff" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
          <path d="M11 22v-6h4v6M17 22v-4h4v4" stroke="#fff" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/>
        </svg>
      </div>
      <div class="side__brand" v-show="!collapsed">
        <div class="side__name">社区养老服务</div>
        <div class="side__desc">健康监测可视化系统</div>
      </div>
    </div>

    <nav id="primary-navigation" class="side__nav" aria-label="主导航">
      <template v-for="group in groups" :key="group.key">
        <!-- 养老服务：只保留一个一级入口，悬停（或点击）展开子项 -->
        <div
          v-if="group.key === 'portal'"
          class="side__dropdown"
          :class="{ 'is-open': portalOpen }"
          @mouseenter="onPortalEnter"
          @mouseleave="onPortalLeave"
        >
          <button
            type="button"
            class="side__item side__item--trigger"
            :class="{ 'is-active': portalActive }"
            aria-controls="portal-submenu"
            :aria-expanded="portalOpen"
            @click="togglePortal"
          >
            <AppIcon name="service" :size="18" />
            <span class="side__text" v-show="!collapsed">养老服务</span>
            <span class="side__caret" :class="{ 'is-open': portalOpen }" v-show="!collapsed" aria-hidden="true"></span>
          </button>
          <div
            id="portal-submenu"
            class="side__submenu"
            :class="{ 'side__submenu--flyout': collapsed }"
            :style="collapsed ? flyoutStyle : null"
            v-show="portalOpen"
          >
            <router-link
              v-for="route in group.items"
              :key="route.path"
              :to="route.path"
              class="side__item side__item--sub"
              :class="{ 'is-active': isPathActive(route.path) }"
              @click="closePortal"
            >
              <span class="side__text">{{ route.meta.title }}</span>
            </router-link>
          </div>
        </div>

        <template v-else>
          <div class="side__group" v-show="!collapsed">{{ group.label }}</div>
          <router-link
            v-for="route in group.items"
            :key="route.path"
            :to="route.path"
            class="side__item"
            :class="{ 'is-active': isPathActive(route.path) }"
            @click="mobileOpen = false"
          >
            <AppIcon :name="route.meta.icon" :size="18" />
            <span class="side__text" v-show="!collapsed">{{ route.meta.title }}</span>
            <span class="side__dot" v-if="route.meta.icon === 'emergency' && store.todo.emergency?.pending > 0">
              {{ store.todo.emergency.pending }}
            </span>
          </router-link>
        </template>
      </template>
    </nav>

    <router-link v-if="!isLoggedIn" to="/login" class="side__item side__item--login">
      <AppIcon name="user" :size="18" />
      <span class="side__text" v-show="!collapsed">登录 / 注册</span>
    </router-link>

    <div class="side__footer" v-show="!collapsed">
      <div class="side__version">v1.1.0 · 养老服务平台</div>
      <div class="side__status">
        <span class="side__pulse"></span>
        {{ isLoggedIn ? '服务运行中' : '访客浏览模式' }}
      </div>
    </div>
  </aside>
</template>

<script setup>
import { computed, onBeforeUnmount, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '@/components/AppIcon.vue'
import { useAppStore } from '@/stores/app'
import { USE_MOCK } from '@/api/request'

const route = useRoute()
const router = useRouter()
const store = useAppStore()
const collapsed = computed(() => store.collapsed)
const mobileOpen = ref(false)

/* —— 养老服务下拉：悬停展开，移出后延时收起，避免移向子项时闪断 —— */
const portalOpen = ref(false)
const flyoutStyle = ref(null)
let closeTimer = null
// 触屏/无悬停设备只用点击切换，避免 mouseenter 与 click 相互抵消
const canHover = typeof window !== 'undefined' && window.matchMedia('(hover: hover) and (pointer: fine)').matches

function openPortal() {
  if (closeTimer) { clearTimeout(closeTimer); closeTimer = null }
  // 折叠态宽度只有 66px，内联子菜单会被裁切，改为定位到侧栏右侧的浮层
  if (collapsed.value) {
    const trigger = document.querySelector('.side__item--trigger')
    if (trigger) {
      const rect = trigger.getBoundingClientRect()
      const flyoutHeight = 260
      flyoutStyle.value = {
        top: `${Math.max(8, Math.min(rect.top, window.innerHeight - flyoutHeight - 8))}px`,
        left: `${rect.right + 10}px`
      }
    }
  } else {
    flyoutStyle.value = null
  }
  portalOpen.value = true
}

function onPortalEnter() {
  if (canHover) openPortal()
}

function onPortalLeave() {
  if (!canHover) return
  if (closeTimer) clearTimeout(closeTimer)
  closeTimer = setTimeout(() => { portalOpen.value = false; closeTimer = null }, 160)
}

function togglePortal() {
  if (portalOpen.value) { portalOpen.value = false } else { openPortal() }
}

function closePortal() {
  if (closeTimer) { clearTimeout(closeTimer); closeTimer = null }
  portalOpen.value = false
  mobileOpen.value = false
}

onBeforeUnmount(() => { if (closeTimer) clearTimeout(closeTimer) })

const SCOPE_LABELS = {
  portal: '养老服务',
  workspace: '社区工作台',
  personal: '我的',
  admin: '社区管理'
}

const isLoggedIn = computed(() => !!store.authorization?.role)
const role = computed(() => store.authorization?.role || '')
const grantedModules = computed(() => store.authorization?.modules || [])

/** 社区管理员可见全部工作台模块；个人账号按社区管理员分配的模块显示 */
function canSee(route) {
  // 静态演示没有后端，隐藏依赖后端写操作的个人中心与社区管理
  if (USE_MOCK && (route.meta.module === 'my' || route.meta.module === 'admin')) return false
  if (route.meta.scope === 'portal') return true
  if (!isLoggedIn.value) return false
  if (route.meta.scope === 'admin') return role.value === 'community_admin'
  if (route.meta.scope === 'personal') return true
  if (route.meta.module) {
    return role.value === 'community_admin' || grantedModules.value.includes(route.meta.module)
  }
  return true
}

const groups = computed(() => {
  const map = new Map()
  router.options.routes.forEach((r) => {
    const children = r.children && r.children.length ? r.children : r.meta ? [r] : []
    children.forEach((item) => {
      if (!item.meta || !item.meta.group) return
      // 详情页等带动态参数的路由不作为导航项（如 /portal/institutions/:id）
      if (item.path.includes(':')) return
      if (!canSee(item)) return
      const scope = item.meta.scope || 'workspace'
      if (!map.has(scope)) map.set(scope, [])
      const parent = r.path === '/' ? '' : r.path
      map.get(scope).push({ ...item, path: `${parent}/${item.path}`.replace(/\/+/g, '/') })
    })
  })
  const order = ['workspace', 'personal', 'portal']
  const list = order
    .filter((scope) => map.has(scope))
    .map((scope) => ({ key: scope, label: SCOPE_LABELS[scope] || scope, items: map.get(scope) }))
  // 社区管理并入社区工作台，并固定排在首位；是否可见仍由 canSee 决定
  const admin = map.get('admin')
  if (admin && admin.length) {
    const workspace = list.find((group) => group.key === 'workspace')
    if (workspace) workspace.items.unshift(...admin)
    else list.unshift({ key: 'workspace', label: SCOPE_LABELS.workspace || '社区工作台', items: [...admin] })
  }
  return list
})

/** 详情页等子路径也归属于对应的一级菜单 */
function isPathActive(path) {
  if (route.path === path) return true
  // /portal 是养老服务首页，避免它把 /portal/* 全部点亮
  return path !== '/portal' && route.path.startsWith(`${path}/`)
}

const portalActive = computed(() => {
  const portal = groups.value.find((group) => group.key === 'portal')
  return !!portal && portal.items.some((item) => isPathActive(item.path))
})
</script>

<style lang="scss" scoped>
.side {
  width: 218px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  background: linear-gradient(180deg, #1e3a80 0%, #1b336e 55%, #172c5e 100%);
  color: #fff;
  transition: width .22s ease;
  overflow: hidden;
}

@media (max-width: 900px) {
  .side { width: 100%; max-height: 54px; flex-direction: column; overflow: hidden; position: relative; }
  .side--mobile-open { max-height: 70vh; overflow-y: auto; }
  .side__logo { padding: 9px 12px; border: 0; }
  .side__mobile-toggle { position: absolute; right: 12px; top: 10px; border: 1px solid rgba(255,255,255,.35); border-radius: 6px; padding: 6px 10px; background: transparent; color: white; }
  .side__mobile-toggle { display: block; z-index: 2; cursor: pointer; }
  .side__nav { display: none; }
  .side--mobile-open .side__nav { display: block; }
  .side__footer { display: none; }
}
.side__mobile-toggle { display: none; }

.side--collapsed {
  width: 66px;
}

.side__logo {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 17px 16px;
  border-bottom: 1px solid rgba(255, 255, 255, .09);
  flex-shrink: 0;
}

.side__mark {
  width: 34px;
  height: 34px;
  border-radius: 9px;
  background: linear-gradient(135deg, $primary, $teal);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  box-shadow: 0 3px 10px rgba(0, 0, 0, .2);
}

.side__brand {
  min-width: 0;
}

.side__name {
  font-size: 14px;
  font-weight: 700;
  letter-spacing: .5px;
  white-space: nowrap;
}

.side__desc {
  font-size: 11px;
  color: rgba(255, 255, 255, .5);
  margin-top: 2px;
  white-space: nowrap;
}

.side__nav {
  flex: 1;
  padding: 12px 10px;
  overflow-y: auto;
  overflow-x: hidden;
}

.side__group {
  font-size: 11px;
  color: rgba(255, 255, 255, .38);
  padding: 12px 10px 6px;
  letter-spacing: 1px;
  white-space: nowrap;
}

.side__item {
  position: relative;
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 10px 11px;
  margin-bottom: 3px;
  border-radius: 9px;
  font-size: 13.5px;
  color: rgba(255, 255, 255, .72);
  transition: background .18s ease, color .18s ease;
  white-space: nowrap;

  &:hover {
    background: rgba(255, 255, 255, .08);
    color: #fff;
  }

  &.is-active {
    background: linear-gradient(90deg, rgba(58, 111, 240, .95), rgba(58, 111, 240, .55));
    color: #fff;
    font-weight: 600;
    box-shadow: 0 3px 12px rgba(58, 111, 240, .38);

    .side__text {
      text-shadow: 0 1px 2px rgba(0, 0, 0, .18);
    }
  }
}

.side--collapsed .side__item {
  justify-content: center;
  padding: 11px 0;
}

/* —— 养老服务一级入口与悬停子菜单 —— */
.side__dropdown {
  position: relative;
}

.side__item--trigger {
  width: 100%;
  border: 0;
  background: transparent;
  appearance: none;
  font-family: inherit;
  text-align: left;
  cursor: pointer;
}

.side__caret {
  flex: none;
  margin-left: auto;
  width: 0;
  height: 0;
  border-left: 4px solid transparent;
  border-right: 4px solid transparent;
  border-top: 5px solid currentColor;
  opacity: .55;
  transition: transform .18s ease;
}

.side__caret.is-open {
  transform: rotate(180deg);
}

.side__submenu {
  margin: 2px 0 4px 20px;
  padding-left: 8px;
  border-left: 1px solid rgba(255, 255, 255, .16);
}

.side__submenu .side__item--sub {
  padding: 8px 10px;
  margin-bottom: 1px;
  font-size: 13px;
}

/* 折叠态：浮层放到侧栏右侧，避免子项文字被 66px 的宽度裁切 */
.side__submenu--flyout {
  position: fixed;
  z-index: 1200;
  width: 190px;
  margin: 0;
  padding: 6px;
  border-left: 0;
  border-radius: 10px;
  background: #1b336e;
  box-shadow: 0 12px 30px rgba(4, 12, 32, .28), 0 0 0 1px rgba(255, 255, 255, .08);

  .side__item--sub {
    padding: 9px 12px;
    font-size: 13px;
  }
}

.side__dot {
  position: absolute;
  right: 8px;
  top: 6px;
  min-width: 18px;
  height: 18px;
  padding: 0 5px;
  border-radius: 9px;
  background: $red;
  color: #fff;
  font-size: 11px;
  line-height: 18px;
  text-align: center;
  box-shadow: 0 0 0 3px rgba(229, 84, 75, .22);
}

.side__footer {
  padding: 12px 16px 16px;
  border-top: 1px solid rgba(255, 255, 255, .09);
  flex-shrink: 0;
}

.side__version {
  font-size: 11px;
  color: rgba(255, 255, 255, .4);
}

.side__status {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 7px;
  font-size: 11.5px;
  color: rgba(255, 255, 255, .62);
}

.side__pulse {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #35d6a4;
  box-shadow: 0 0 0 3px rgba(53, 214, 164, .2);
  animation: pulse 1.8s ease-in-out infinite;
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: .35; }
}
</style>
