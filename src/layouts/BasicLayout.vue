<template>
  <div v-if="isPublicPortal" class="public-portal-layout">
    <router-view v-slot="{ Component, route }">
      <transition name="fade" mode="out-in">
        <component :is="Component" :key="route.path" />
      </transition>
    </router-view>
  </div>
  <div v-else class="layout">
    <SideNav />
    <div class="layout__main">
      <TopBar @refresh="onRefresh" />
      <main class="layout__content">
        <router-view v-slot="{ Component, route }">
          <transition name="fade" mode="out-in">
            <component :is="Component" :key="route.path" />
          </transition>
        </router-view>
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import SideNav from './components/SideNav.vue'
import TopBar from './components/TopBar.vue'
import { useAppStore } from '@/stores/app'
import { getNotices } from '@/api/modules/overview'

const store = useAppStore()
const route = useRoute()
const isPublicPortal = computed(() => route.path.startsWith('/portal'))
let eventAbort

function onRefresh() {
  store.refreshKey++
  loadNotices()
}

async function loadNotices() {
  // 访客没有令牌、或账号未被授予「数据驾驶舱」模块时跳过，避免 401/403 把页面弹回登录页
  if (!sessionStorage.getItem('ACCESS_TOKEN')) return
  if (!store.allowedModules.includes('overview')) return
  try {
    const res = await getNotices()
    store.setNotices(res)
  } catch (e) {
    /* 忽略：通知为非关键数据 */
  }
}

onMounted(() => {
  loadNotices()
  const useMock = String(import.meta.env.VITE_USE_MOCK ?? 'true') === 'true'
  const token = sessionStorage.getItem('ACCESS_TOKEN')
  // 事件流属于「紧急事件监测」模块，未获授权的账号不建立连接，避免无意义的 403
  if (!useMock && token && typeof fetch !== 'undefined' && store.allowedModules.includes('emergency')) {
    eventAbort = new AbortController()
    consumeEventStream(eventAbort.signal)
  }
})

async function consumeEventStream(signal) {
  const baseUrl = import.meta.env.VITE_API_BASE_URL || '/api/v1'
  const token = sessionStorage.getItem('ACCESS_TOKEN')
  const community = store.queryParams.community
  const query = community ? `?community=${encodeURIComponent(community)}` : ''
  let delay = 1000
  while (!signal.aborted && token) {
    try {
      const response = await fetch(`${baseUrl}/emergency/stream${query}`, {
        headers: { Authorization: `Bearer ${token}`, Accept: 'text/event-stream' },
        signal
      })
      if (!response.ok || !response.body) return
      delay = 1000
      const reader = response.body.getReader()
      const decoder = new TextDecoder()
      let buffer = ''
      while (!signal.aborted) {
        const { value, done } = await reader.read()
        if (done) break
        buffer += decoder.decode(value, { stream: true })
        const events = buffer.split('\n\n')
        buffer = events.pop() || ''
        for (const event of events) {
          if (event.split('\n').some((line) => line.trim() === 'event: change')) onEmergencyChange()
        }
      }
    } catch {
      if (signal.aborted) return
    }
    await new Promise((resolve) => setTimeout(resolve, delay))
    delay = Math.min(delay * 2, 30000)
  }
}

function onEmergencyChange() {
  store.refreshKey++
  loadNotices()
}

onBeforeUnmount(() => eventAbort?.abort())
</script>

<style lang="scss" scoped>
.layout {
  display: flex;
  height: 100dvh;
  min-height: 100vh;
  overflow: hidden;
}

@media (max-width: 900px) {
  .layout { flex-direction: column; }
  .layout__content { min-height: 0; }
}

.layout__main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.layout__content {
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;
  background:
    radial-gradient(1100px 380px at 88% -10%, rgba(58, 111, 240, .07), transparent 62%),
    radial-gradient(760px 300px at 4% 0%, rgba(18, 176, 164, .06), transparent 60%),
    $bg;
}

.public-portal-layout {
  min-height: 100dvh;
  background: $bg;
}
</style>
