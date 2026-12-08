<template>
  <div class="elder-shell">
    <header class="elder-header">
      <router-link class="elder-brand" to="/demo" aria-label="返回产品体验 Demo">
        <span class="elder-brand__mark"><AppIcon name="heart" :size="21" /></span>
        <span><strong>我的照护</strong><small>ELDER CARE</small></span>
      </router-link>
      <nav class="elder-nav" aria-label="老人端导航">
        <router-link to="/elder" :class="{ 'is-active': section === 'home' }">首页</router-link>
        <router-link to="/elder/health" :class="{ 'is-active': section === 'health' }">我的健康</router-link>
        <router-link to="/elder/service" :class="{ 'is-active': section === 'service' }">我的服务</router-link>
        <router-link to="/elder/followup" :class="{ 'is-active': section === 'followup' }">随访安排</router-link>
        <router-link to="/elder/emergency" :class="{ 'is-active': section === 'emergency' }">紧急求助</router-link>
        <router-link to="/elder/messages" :class="{ 'is-active': section === 'messages' }">通知消息</router-link>
      </nav>
      <div class="elder-user"><span>张</span><strong>张阿姨</strong><button type="button" aria-label="退出老人端演示" @click="logout"><AppIcon name="logout" :size="17" /></button></div>
    </header>

    <main class="elder-main">
      <div class="elder-greeting"><div><span class="elder-kicker">我的照护</span><h1>早上好，张阿姨</h1><p>今天请先看健康、服务和求助。模拟数据，只属于您本人。</p></div><span class="elder-time">{{ care.updatedAt.slice(-5) }}</span></div>
      <DataFreshness scope="本人" range="今天" :updated-at="care.updatedAt" @refresh="showToast('已刷新本人数据')" />

      <template v-if="section === 'home'">
        <section class="elder-status-card">
          <div class="elder-status-card__main"><span class="elder-status-icon"><AppIcon name="health" :size="24" /></span><div><span class="elder-label">当前健康状态</span><strong>{{ homeStatus }}</strong><small>最近一次：{{ latestVital }}</small></div></div>
          <router-link class="elder-button elder-button--soft" to="/elder/health">查看健康情况</router-link>
        </section>
        <div class="elder-two-col">
          <router-link class="elder-section elder-panel elder-entry" to="/elder/health"><span class="elder-kicker">健康</span><h2>我的健康</h2><p>{{ homeStatus }}</p></router-link>
          <router-link class="elder-section elder-panel elder-entry" to="/elder/service"><span class="elder-kicker">服务</span><h2>我的服务</h2><p>{{ activeOrder ? activeOrder.status : '可以申请服务' }}</p></router-link>
          <router-link class="elder-section elder-panel elder-entry" to="/elder/followup"><span class="elder-kicker">随访</span><h2>随访安排</h2><p>{{ followup ? followup.status + ' · ' + followup.due : '暂无随访' }}</p></router-link>
          <router-link class="elder-section elder-panel elder-entry" to="/elder/emergency"><span class="elder-kicker">安全</span><h2>紧急求助</h2><p>{{ openEvent ? '求助处理中' : '联系社区工作人员' }}</p></router-link>
        </div>
        <section class="elder-section elder-panel"><h2>今日提醒</h2><p class="elder-followup-note">{{ notices[0]?.detail || '今天没有新的提醒。' }}</p></section>
        <section class="elder-emergency"><div><span class="elder-kicker">紧急</span><h2>需要帮助吗？</h2><p>身体不适或遇到危险时，请直接发起求助。</p></div><router-link class="elder-button elder-button--danger" to="/elder/emergency">发起紧急求助</router-link></section>
      </template>

      <section v-else-if="section === 'health'" class="elder-section">
        <div class="elder-section__head"><div><h2>我的健康</h2></div><span class="elder-updated">更新于 {{ care.updatedAt }}</span></div>
        <div class="elder-health-grid">
          <article v-for="item in vitals" :key="item.label" class="elder-health-card" :class="`elder-health-card--${item.tone}`"><span><AppIcon :name="item.icon" :size="20" /><small>{{ item.label }}</small></span><strong>{{ item.value }}<em>{{ item.unit }}</em></strong><p>{{ item.status }} · {{ item.time }}</p><small class="elder-tip">{{ item.note }}</small></article>
        </div>
        <div class="elder-health-note"><AppIcon name="info" :size="18" /><span><strong>健康小提示</strong><small>这些数字只帮助您了解今天的情况，不能代替医生诊断。</small></span><button type="button" @click="showToast('已通知社区，工作人员会按授权查看提醒')">联系社区</button></div>
      </section>

      <OrderBoard v-else-if="section === 'service'" role="elder" :elder-id="mine" actor="老人本人" large />
      <FollowupBoard v-else-if="section === 'followup'" role="elder" :elder-id="mine" />
      <EventBoard v-else-if="section === 'emergency'" role="elder" :elder-id="mine" />

      <section v-else class="elder-section elder-panel elder-notice">
        <div class="elder-section__head"><div><h2>通知消息</h2></div><span class="elder-status elder-status--amber">{{ notices.length }} 条</span></div>
        <button v-for="notice in notices" :key="notice.id" class="elder-notice-row" type="button" @click="showToast(notice.detail)"><span class="elder-notice-row__icon"><AppIcon :name="notice.icon" :size="17" /></span><span><strong>{{ notice.title }}</strong><small>{{ notice.detail }}</small></span><em>{{ notice.time }}</em></button>
        <p v-if="!notices.length" class="elder-followup-note">暂时没有新消息。</p>
      </section>
    </main>
    <div v-if="toast" class="elder-toast" role="status" aria-live="polite">{{ toast }}</div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '@/components/AppIcon.vue'
import DataFreshness from '@/components/care/DataFreshness.vue'
import EventBoard from '@/components/care/EventBoard.vue'
import FollowupBoard from '@/components/care/FollowupBoard.vue'
import OrderBoard from '@/components/care/OrderBoard.vue'
import { USE_MOCK } from '@/api/request'
import { useCareLoopStore } from '@/stores/careLoop'
import { clearAuth } from '@/utils/authStorage'

const router = useRouter()
const route = useRoute()
const care = useCareLoopStore()
const section = computed(() => route.meta.section || 'home')
const toast = ref('')
const mine = computed(() => care.state.selfElderId || care.state.selectedElderId || (USE_MOCK ? care.SELF_ELDER_ID : ''))
const vitals = computed(() => care.vitalsOf(mine.value))
const notices = computed(() => care.noticesFor('elder', mine.value))
const activeOrder = computed(() => care.primaryOrder(mine.value))
const followup = computed(() => care.primaryFollowup(mine.value))
const openEvent = computed(() => care.openEvent(mine.value))
const latestVital = computed(() => {
  const item = vitals.value[0]
  return item ? `${item.label} ${item.value} ${item.unit}` : '暂无测量'
})
const homeStatus = computed(() => vitals.value.some((item) => item.status === '异常') ? '需要关注' : '基本稳定')

function showToast(message) { toast.value = message; window.setTimeout(() => { toast.value = '' }, 2800) }
function logout() {
  clearAuth()
  router.replace('/demo')
}
</script>

<style lang="scss" scoped>
.elder-shell { min-height: 100dvh; color: $text-1; background: $bg; }
.elder-header { min-height: 72px; display: flex; align-items: center; justify-content: space-between; gap: 24px; padding: 0 max(28px, calc((100vw - 1080px) / 2)); border-bottom: 1px solid $border; background: $panel; }
.elder-brand { display: flex; align-items: center; gap: 10px; color: $text-1; }.elder-brand__mark { display: grid; place-items: center; width: 37px; height: 37px; border-radius: 12px; color: $panel; background: $teal; }.elder-brand strong,.elder-brand small { display: block; }.elder-brand strong { font-size: 14px; }.elder-brand small { margin-top: 2px; color: $text-3; font-size: 8px; letter-spacing: .15em; }
.elder-nav { display: flex; gap: 22px; }.elder-nav a { padding: 26px 0 23px; border-bottom: 3px solid transparent; color: $text-3; font-size: 12px; white-space: nowrap; }.elder-nav a:hover,.elder-nav a.is-active { color: $teal; border-bottom-color: $teal; }
.elder-user { display: flex; align-items: center; gap: 8px; color: $text-2; font-size: 12px; }.elder-user > span { display: grid; place-items: center; width: 28px; height: 28px; border-radius: 50%; color: $panel; background: $teal; font-weight: 700; }.elder-user button { display: grid; place-items: center; width: 34px; height: 34px; border: 1px solid $border; border-radius: 8px; color: $text-2; background: $panel; cursor: pointer; }
.elder-main { width: min(1080px, calc(100% - 48px)); margin: auto; padding: 38px 0 70px; }.elder-greeting { display: flex; justify-content: space-between; align-items: end; gap: 20px; margin-bottom: 24px; }.elder-kicker { color: $teal; font-size: 10px; font-weight: 700; letter-spacing: .16em; }.elder-greeting h1 { margin: 9px 0 8px; font-size: 30px; letter-spacing: -.04em; }.elder-greeting p { margin: 0; color: $text-2; font-size: 14px; line-height: 1.6; }.elder-time { color: $text-1; font-family: 'DIN Alternate',Arial,sans-serif; font-size: 28px; }
.elder-status-card { display: flex; align-items: center; justify-content: space-between; gap: 20px; margin-bottom: 24px; padding: 24px 28px; border: 1px solid color-mix(in srgb,$teal 25%,$border); border-radius: 16px; background: color-mix(in srgb,$teal 8%,$panel); }.elder-status-card__main { display: flex; align-items: center; gap: 15px; }.elder-status-icon { display: grid; place-items: center; width: 50px; height: 50px; border-radius: 15px; color: $teal; background: color-mix(in srgb,$teal 16%,transparent); }.elder-label,.elder-status-card strong,.elder-status-card small { display: block; }.elder-status-card strong { margin-top: 4px; font-size: 24px; }.elder-status-card small { margin-top: 4px; color: $text-3; font-size: 11px; }.elder-button { min-height: 44px; display: inline-flex; align-items: center; justify-content: center; gap: 7px; padding: 0 16px; border: 1px solid transparent; border-radius: 9px; cursor: pointer; font: inherit; font-size: 13px; font-weight: 600; }.elder-button--primary { color: $panel; background: $primary; }.elder-button--soft { border-color: $border; color: $text-2; background: $panel; }.elder-button--danger { color: $panel; background: $red; }.elder-button:hover { filter: brightness(.96); }
.elder-section { margin-top: 24px; }.elder-section__head { display: flex; justify-content: space-between; align-items: start; gap: 15px; margin-bottom: 16px; }.elder-section__head h2 { margin: 6px 0 0; font-size: 22px; }.elder-updated { color: $text-3; font-size: 11px; }.elder-health-grid { display: grid; grid-template-columns: repeat(4,1fr); gap: 12px; }.elder-health-card { padding: 17px; border: 1px solid $border; border-radius: 12px; background: $panel; box-shadow: $shadow-sm; }.elder-health-card > span { display: flex; align-items: center; gap: 7px; color: $text-2; }.elder-health-card > span small { font-size: 12px; }.elder-health-card strong { display: block; margin: 18px 0 7px; font-family: 'DIN Alternate',Arial,sans-serif; font-size: 25px; }.elder-health-card strong em { margin-left: 4px; color: $text-3; font-size: 10px; font-style: normal; font-family: inherit; }.elder-health-card p { margin: 0; color: var(--c-green-ink); font-size: 11px; }.elder-health-card--amber p { color: var(--c-amber-ink); }.elder-health-card--teal > span { color: $teal; }.elder-health-card--blue > span { color: $primary; }.elder-health-card--purple > span { color: $purple; }.elder-health-card--amber > span { color: var(--c-amber-ink); }.elder-health-note { display: flex; align-items: center; gap: 10px; margin-top: 12px; padding: 13px 15px; border-radius: 10px; color: $teal; background: color-mix(in srgb,$teal 7%,$panel); }.elder-health-note span { flex: 1; }.elder-health-note strong,.elder-health-note small { display: block; }.elder-health-note strong { font-size: 12px; }.elder-health-note small { margin-top: 3px; color: $text-2; font-size: 11px; }.elder-health-note button,.elder-link-button { border: 0; color: $teal; background: transparent; cursor: pointer; font: inherit; font-size: 11px; font-weight: 600; }
.elder-two-col { display: grid; grid-template-columns: 1.1fr .9fr; gap: 16px; }.elder-panel { padding: 20px; border: 1px solid $border; border-radius: 12px; background: $panel; box-shadow: $shadow-sm; }.elder-status { padding: 5px 9px; border-radius: 6px; font-size: 10px; }.elder-status--teal { color: var(--c-green-ink); background: color-mix(in srgb,$green 12%,transparent); }.elder-status--amber { color: var(--c-amber-ink); background: color-mix(in srgb,$amber 15%,transparent); }.elder-service-card { display: flex; justify-content: space-between; align-items: center; padding: 16px; border-radius: 10px; background: $panel-sub; }.elder-service-card strong,.elder-service-card small { display: block; }.elder-service-card strong { margin-top: 5px; font-size: 18px; }.elder-service-card small { margin-top: 4px; color: $text-3; font-size: 11px; }.elder-service-card > .icon { color: $teal; }.elder-progress { display: grid; grid-template-columns: repeat(4,1fr); gap: 4px; margin: 22px 0; }.elder-progress span { position: relative; text-align: center; }.elder-progress span:not(:last-child)::after { content: ''; position: absolute; top: 11px; left: 58%; width: 85%; height: 2px; background: $border; }.elder-progress span.is-done:not(:last-child)::after { background: $teal; }.elder-progress i { position: relative; z-index: 1; display: grid; place-items: center; width: 23px; height: 23px; margin: auto; border-radius: 50%; color: $text-3; background: $border; font-size: 10px; font-style: normal; }.elder-progress .is-done i { color: $panel; background: $teal; }.elder-progress .is-current i { color: $panel; background: $primary; }.elder-progress small { display: block; margin-top: 6px; color: $text-3; font-size: 9px; }.elder-actions { display: flex; gap: 9px; }.elder-followup-date { display: flex; align-items: center; gap: 11px; padding: 16px; border-radius: 10px; background: $panel-sub; }.elder-followup-date > strong { color: $teal; font-family: 'DIN Alternate',Arial,sans-serif; font-size: 34px; }.elder-followup-date > span { color: $text-3; font-size: 10px; line-height: 1.5; }.elder-followup-date > span small { display: block; }.elder-followup-date > div { margin-left: auto; }.elder-followup-date b,.elder-followup-date div small { display: block; }.elder-followup-date b { font-size: 13px; }.elder-followup-date div small { margin-top: 5px; color: $text-3; font-size: 10px; }.elder-followup-note { margin: 17px 0; color: $text-2; font-size: 11px; line-height: 1.7; }
.elder-emergency { display: flex; align-items: center; justify-content: space-between; gap: 20px; margin-top: 16px; padding: 22px 24px; border: 1px solid color-mix(in srgb,$red 24%,$border); border-radius: 12px; background: color-mix(in srgb,$red 6%,$panel); }.elder-emergency h2 { margin: 7px 0 4px; font-size: 20px; }.elder-emergency p { margin: 0; color: $text-2; font-size: 12px; }.elder-notice { margin-top: 16px; }.elder-notice-row { width: 100%; display: grid; grid-template-columns: 34px minmax(0,1fr) auto; align-items: center; gap: 10px; padding: 13px 0; border: 0; border-bottom: 1px solid $border-soft; color: inherit; background: transparent; cursor: pointer; text-align: left; }.elder-notice-row:last-child { border-bottom: 0; }.elder-notice-row__icon { display: grid; place-items: center; width: 30px; height: 30px; border-radius: 9px; color: $teal; background: color-mix(in srgb,$teal 12%,transparent); }.elder-notice-row strong,.elder-notice-row small { display: block; }.elder-notice-row strong { font-size: 12px; }.elder-notice-row small { margin-top: 4px; color: $text-3; font-size: 10px; }.elder-notice-row em { color: $text-3; font-size: 10px; font-style: normal; white-space: nowrap; }.elder-modal { position: fixed; inset: 0; z-index: 50; display: grid; place-items: center; padding: 20px; background: color-mix(in srgb,$text-1 54%,transparent); }.elder-modal__card { position: relative; width: min(100%,430px); padding: 28px; border-radius: 15px; background: $panel; box-shadow: $shadow-xl; }.elder-modal__close { position: absolute; top: 11px; right: 13px; width: 34px; height: 34px; border: 0; color: $text-2; background: transparent; cursor: pointer; font-size: 25px; }.elder-modal h2 { margin: 10px 0 8px; font-size: 22px; }.elder-modal p { margin: 0; color: $text-2; font-size: 13px; line-height: 1.7; }.elder-modal__actions { display: flex; justify-content: flex-end; gap: 9px; margin-top: 24px; }.elder-toast { position: fixed; left: 24px; bottom: 24px; z-index: 70; padding: 12px 15px; border-radius: 9px; color: var(--c-green-ink); background: $panel; box-shadow: $shadow-lg; font-size: 16px; }
.elder-entry { color: inherit; text-decoration: none; }
.elder-entry h2 { margin: 8px 0; font-size: 22px; }
.elder-entry p, .elder-greeting p, .elder-emergency p, .elder-followup-note, .elder-health-card p { font-size: 18px; }
.elder-button { min-height: 48px; font-size: 18px; }
.elder-tip { display: block; margin-top: 8px; color: $text-2; font-size: 16px; }
@media (max-width: 860px) { .elder-header { flex-wrap: wrap; padding: 12px 20px; }.elder-nav { order: 3; width: 100%; justify-content: space-between; overflow-x: auto; }.elder-nav a { padding: 8px 0 7px; }.elder-main { width: min(100% - 32px,620px); }.elder-health-grid { grid-template-columns: repeat(2,1fr); }.elder-two-col { grid-template-columns: 1fr; } }
@media (max-width: 520px) { .elder-greeting,.elder-status-card,.elder-emergency { display: block; }.elder-time { display: block; margin-top: 15px; }.elder-status-card .elder-button,.elder-emergency .elder-button { width: 100%; margin-top: 16px; }.elder-health-grid { grid-template-columns: 1fr; }.elder-health-card strong { margin-top: 12px; }.elder-actions { flex-wrap: wrap; }.elder-actions .elder-button { flex: 1; }.elder-toast { right: 14px; bottom: 14px; left: 14px; } }
@media (prefers-reduced-motion: reduce) { .elder-button { transition: none; } }
</style>
