<template>
  <div class="community-shell">
    <header class="community-header"><router-link class="community-brand" to="/demo" aria-label="返回产品体验 Demo"><span class="community-brand__mark"><AppIcon name="dashboard" :size="18" /></span><span><strong>社区运营驾驶舱</strong><small>COMMUNITY CONSOLE</small></span></router-link><nav class="community-nav" aria-label="社区端导航">
        <router-link to="/community" :class="{ 'is-active': section === 'home' }">社区驾驶舱</router-link>
        <router-link to="/community/elders" :class="{ 'is-active': section === 'elders' }">老人和家属</router-link>
        <router-link to="/community/staff" :class="{ 'is-active': section === 'staff' }">工作人员</router-link>
        <router-link to="/community/resources" :class="{ 'is-active': section === 'resources' }">服务资源</router-link>
        <router-link to="/community/orders" :class="{ 'is-active': section === 'orders' }">工单</router-link>
        <router-link to="/community/events" :class="{ 'is-active': section === 'events' }">事件</router-link>
        <router-link to="/community/reports" :class="{ 'is-active': section === 'reports' }">报表</router-link>
      </nav><div class="community-user"><span>管</span><strong>社区管理员</strong><button type="button" @click="logout">退出</button></div></header>
    <main class="community-main">
      <div class="community-toolbar"><div><span class="community-kicker">WEST LAKE COMMUNITY · DEC 08</span><h1>社区运营驾驶舱</h1><p>用数据找到今天最需要处理的老人、服务和事件。</p></div><div class="community-filters"><button type="button" @click="showToast('当前范围：西湖社区')">西湖社区⌄</button><button type="button" @click="showToast('时间范围：近 30 天')">近 30 天⌄</button><button type="button" @click="showToast('数据已刷新')"><AppIcon name="refresh" :size="15" />刷新</button></div></div>
      <div v-show="section === 'home'">
      <p class="community-live">样本待办：异常 {{ openFollowups }} · 待审核绑定 {{ pendingBindings }} · 待评估工单 {{ pendingOrders }} · 未结案事件 {{ openEvents }}。汇总指标为模拟口径。</p>
      <section id="overview" class="community-kpis"><article v-for="item in kpis" :key="item.label" class="community-kpi" :class="`community-kpi--${item.tone}`" role="button" tabindex="0" @click="openKpi(item.label)" @keydown.enter="openKpi(item.label)"><span class="community-kpi__icon"><AppIcon :name="item.icon" :size="18" /></span><span><small>{{ item.label }}</small><strong>{{ item.value }}</strong><em>{{ item.note }}</em></span></article></section>

      <section class="community-chart-row"><article class="community-panel trend-panel"><div class="community-panel__head"><div><span class="community-kicker">RISK TREND</span><h2>老人风险趋势</h2></div><button type="button" @click="drill('/community/elders')">查看明细 ↗</button></div><div class="chart-hit" role="button" tabindex="0" aria-label="查看老人风险明细" @click="drill('/community/elders')" @keydown.enter="drill('/community/elders')"><ChartBox :option="riskOption" label="老人风险趋势" height="220px" :loading="chartLoading" :error="chartError" @retry="reloadCharts" /></div><div class="chart-legend"><span><i></i>高风险老人数量</span><b>较上周期下降 8.4%</b></div></article><article class="community-panel distribution-panel"><div class="community-panel__head"><div><span class="community-kicker">RISK DISTRIBUTION</span><h2>当前风险分布</h2></div><span class="community-total">3,860 位</span></div><div class="chart-hit" role="button" tabindex="0" aria-label="查看风险分布" @click="drill('/community/elders')" @keydown.enter="drill('/community/elders')"><ChartBox :option="distOption" label="当前风险分布" height="210px" :loading="chartLoading" :error="chartError" @retry="reloadCharts" /></div><div class="distribution-list"><span><i class="is-green"></i>基本稳定 <b>3,320</b></span><span><i class="is-amber"></i>需要关注 <b>420</b></span><span><i class="is-red"></i>高风险 <b>120</b></span></div></article></section>

      <div class="community-grid"><section id="elders" class="community-panel drill-panel"><div class="community-panel__head"><div><span class="community-kicker">ELDER & FAMILY</span><h2>老人和家属</h2></div><button type="button" @click="drill('/community/elders')">查看全部 ↗</button></div><div class="drill-stats"><span><strong>3,860</strong><small>在册老人</small></span><span><strong>96%</strong><small>已绑定家属</small></span><span><strong>28</strong><small>待审核绑定</small></span></div><div class="drill-alert"><AppIcon name="alert" :size="17" /><span><strong>12 位高风险老人需要关注</strong><small>其中 3 位尚未安排下一次随访</small></span><button type="button" @click="showToast('已筛选高风险老人')">查看</button></div></section><section id="staff" class="community-panel drill-panel"><div class="community-panel__head"><div><span class="community-kicker">STAFF LOAD</span><h2>工作人员响应</h2></div><button type="button" @click="showToast('已打开工作人员负荷列表')">查看全部 ↗</button></div><div class="load-list"><div v-for="item in staffLoad" :key="item.name"><span><b>{{ item.name }}</b><small>{{ item.role }}</small></span><span class="load-bar"><i :style="{ width: `${item.load}%` }"></i></span><em>{{ item.load }}%</em></div></div></section></div>

      <section class="community-grid"><section id="resources" class="community-panel drill-panel"><div class="community-panel__head"><div><span class="community-kicker">SERVICE RESOURCES</span><h2>服务资源</h2></div><button type="button" @click="showToast('已打开服务资源列表')">管理资源 ↗</button></div><div class="resource-cards"><div v-for="item in resources" :key="item.label"><AppIcon :name="item.icon" :size="18" /><strong>{{ item.value }}</strong><span>{{ item.label }}</span><small>{{ item.note }}</small></div></div></section><section id="orders" class="community-panel drill-panel"><div class="community-panel__head"><div><span class="community-kicker">SERVICE ORDERS</span><h2>工单监督</h2></div><button type="button" @click="drill('/community/orders')">进入工单 ↗</button></div><div class="order-summary"><span><strong>17</strong><small>待处理</small></span><span><strong>94.6%</strong><small>完成率</small></span><span><strong>6.2 分</strong><small>平均响应</small></span></div><div class="progress-line"><span style="width: 78%"></span></div><p>本周期服务需求 1,284 项，当前还有 17 项待社区评估或派单。</p></section></section>

      <section id="events" class="community-panel event-panel"><div class="community-panel__head"><div><span class="community-kicker">EMERGENCY MONITOR</span><h2>紧急事件监测</h2></div><span class="danger-badge">1 项待受理</span></div><div class="event-row"><span class="event-icon"><AppIcon name="alert" :size="19" /></span><span><strong>张阿姨 · 健康异常求助</strong><small>西湖社区 · 10 分钟前 · 收缩压 156 mmHg</small></span><em>待受理</em><button type="button" @click="drill('/community/events')">立即处理</button></div></section>

      <section id="reports" class="community-panel reports-panel"><div class="community-panel__head"><div><span class="community-kicker">COMMUNITY REPORTS</span><h2>社区报表</h2></div><button type="button" @click="showToast('报表导出任务已创建')">导出当前报表</button></div><div class="report-links"><button v-for="item in reports" :key="item" type="button" @click="showToast(`已打开${item}`)"><AppIcon name="file" :size="17" /><span>{{ item }}</span><b>↗</b></button></div></section>
      <section class="community-grid community-ops-grid"><article id="followups" class="community-panel drill-panel"><div class="community-panel__head"><div><span class="community-kicker">HEALTH & FOLLOW-UP</span><h2>健康异常和随访计划</h2></div><button type="button" @click="showToast('已打开健康随访计划')">查看计划 ↗</button></div><div class="health-follow-list"><div v-for="item in followupPlans" :key="item.name"><span class="health-follow-icon" :class="item.tone"><AppIcon :name="item.icon" :size="16" /></span><span><strong>{{ item.name }} · {{ item.title }}</strong><small>{{ item.detail }}</small></span><em :class="item.tone">{{ item.status }}</em><button type="button" @click="showToast('已打开' + item.name + '的随访详情')">处理</button></div></div></article><article id="exports" class="community-panel drill-panel"><div class="community-panel__head"><div><span class="community-kicker">DATA EXPORT</span><h2>社区范围内的数据导出</h2></div><span class="community-total">权限内可导出</span></div><div class="export-list"><button v-for="item in exportItems" :key="item.title" type="button" @click="openExport(item)"><span class="export-icon"><AppIcon :name="item.icon" :size="16" /></span><span><strong>{{ item.title }}</strong><small>{{ item.detail }}</small></span><b>导出 ↗</b></button></div></article></section>
      </div>
      <BindingPanel v-if="section === 'elders'" role="community" />
      <section v-else-if="section === 'staff'" class="community-panel"><h2>工作人员安排</h2><p>本阶段只查看负荷，手工调整会留下操作人。不提供自动排班。</p><div class="load-list"><div v-for="item in staffLoad" :key="item.name"><span><b>{{ item.name }}</b><small>{{ item.role }}</small></span><span class="load-bar"><i :style="{ width: `${item.load}%` }"></i></span><em>{{ item.load }}%</em></div></div></section>
      <section v-else-if="section === 'resources'" class="community-panel"><h2>服务资源</h2><p>社区可使用的服务项目、机构和课程。平台级入驻审核在系统管理端。</p><div class="resource-cards"><div v-for="item in resources" :key="item.label"><AppIcon :name="item.icon" :size="18" /><strong>{{ item.value }}</strong><span>{{ item.label }}</span><small>{{ item.note }}</small></div></div></section>
      <OrderBoard v-else-if="section === 'orders'" role="community" actor="陈晓梅" />
      <EventBoard v-else-if="section === 'events'" role="community" />
      <section v-else-if="section === 'reports'" class="community-panel"><h2>社区报表</h2><p>导出继承当前筛选：{{ care.filters.community }} · {{ care.filters.range }}。敏感字段默认不导出。</p><div class="report-links"><button v-for="item in reports" :key="item" type="button" @click="openExport({ title: item, detail: care.filters.range })"><AppIcon name="file" :size="17" /><span>{{ item }}</span><b>导出</b></button></div></section>
    </main>
    <div v-if="exportItem" class="community-modal" role="dialog" aria-modal="true" aria-labelledby="export-title"><div><h3 id="export-title">确认导出</h3><p>{{ exportItem.title }}。范围：西湖社区 · 近 30 天。字段：姓名、风险、服务状态。不含电话、住址和原始体征。</p><button type="button" @click="exportItem = null">取消</button><button type="button" @click="confirmExport">确认导出</button></div></div>
    <div v-if="toast" class="community-toast" role="status" aria-live="polite">{{ toast }}</div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '@/components/AppIcon.vue'
import ChartBox from '@/components/ChartBox.vue'
import BindingPanel from '@/components/care/BindingPanel.vue'
import EventBoard from '@/components/care/EventBoard.vue'
import OrderBoard from '@/components/care/OrderBoard.vue'
import { USE_MOCK } from '@/api/request'
import { summary as loadCareSummary } from '@/api/modules/care'
import { theme } from '@/composables/useTheme'
import { useCareLoopStore } from '@/stores/careLoop'
import { clearAuth } from '@/utils/authStorage'

const route = useRoute()
const router = useRouter()
const care = useCareLoopStore()
const section = computed(() => route.meta.section || 'home')
const toast = ref('')
const exportItem = ref(null)
const chartLoading = ref(true)
const chartError = ref('')
const openFollowups = computed(() => care.followups.filter((item) => !['已完成', '已关闭'].includes(item.status)).length)
const pendingBindings = computed(() => care.bindings.filter((item) => item.status === '待审核').length)
const pendingOrders = computed(() => care.orders.filter((item) => item.status === '待评估').length)
const openEvents = computed(() => care.events.filter((item) => !['已结案', '误报'].includes(item.status)).length)

function cssVar(name) {
  return getComputedStyle(document.documentElement).getPropertyValue(name).trim()
}
const kpis = ref([{ label: '在册老人', value: '3,860', note: '较上月 +2.4%', icon: 'user', tone: 'blue' }, { label: '高风险老人', value: '120', note: '需要优先关注', icon: 'alert', tone: 'red' }, { label: '服务完成率', value: '94.6%', note: '模拟汇总', icon: 'service', tone: 'teal' }, { label: '紧急事件', value: '3', note: '1 项待受理', icon: 'emergency', tone: 'amber' }])
if (!USE_MOCK) {
  loadCareSummary('C01').then((data) => {
    kpis.value = [
      { label: '在册老人', value: String(data.elders), note: '档案实数', icon: 'user', tone: 'blue' },
      { label: '高风险老人', value: String(data.highRisk), note: '高风险与极高风险', icon: 'alert', tone: 'red' },
      { label: '未完成工单', value: String(data.openOrders), note: '不含已完成和已取消', icon: 'service', tone: 'teal' },
      { label: '未结案事件', value: String(data.openEvents), note: `随访 ${data.openFollowups} · 待审绑定 ${data.pendingBindings}`, icon: 'emergency', tone: 'amber' }
    ]
  }).catch(() => {})
}
const riskTrend = [{ day: '11/09', value: 52 }, { day: '11/14', value: 64 }, { day: '11/19', value: 45 }, { day: '11/24', value: 70 }, { day: '11/29', value: 48 }, { day: '12/04', value: 56 }, { day: '12/08', value: 39 }]
const staffLoad = [{ name: '王老师', role: '健康随访员', load: 82 }, { name: '李师傅', role: '护理服务员', load: 64 }, { name: '陈老师', role: '应急处置员', load: 46 }]
const resources = [{ label: '服务人员', value: '86', note: '今日在岗', icon: 'staff' }, { label: '服务项目', value: '24', note: '可申请', icon: 'service' }, { label: '养老机构', value: '12', note: '合作中', icon: 'building' }, { label: '课程资源', value: '36', note: '本月开放', icon: 'calendar' }]
const reports = ['老人风险与健康报表', '服务需求与完成报表', '紧急事件处理报表']
const followupPlans = [{ name: '张阿姨', title: '收缩压异常', detail: '156 mmHg · 需要电话复核', status: '待跟进', tone: 'red', icon: 'health' }, { name: '王叔叔', title: '血糖复测', detail: '复测已完成 · 等待记录', status: '待记录', tone: 'amber', icon: 'file' }, { name: '李奶奶', title: '计划随访', detail: '下一次随访：12 月 10 日', status: '已排期', tone: 'teal', icon: 'calendar' }]
const exportItems = [{ title: '老人档案与风险名单', detail: '3,860 位老人 · 脱敏 Excel', icon: 'archive' }, { title: '服务工单与完成情况', detail: '近 30 天 · CSV / Excel', icon: 'service' }, { title: '健康异常与随访记录', detail: '授权范围内 · 脱敏 Excel', icon: 'health' }]
const riskOption = computed(() => {
  theme.value
  const text = cssVar('--c-text-2')
  return {
    color: [cssVar('--c-teal'), cssVar('--c-primary')],
    tooltip: { trigger: 'axis' },
    grid: { left: 36, right: 12, top: 16, bottom: 28 },
    xAxis: { type: 'category', data: riskTrend.map((item) => item.day), axisLabel: { color: text } },
    yAxis: { type: 'value', axisLabel: { color: text }, splitLine: { lineStyle: { color: cssVar('--c-border') } } },
    series: [{ name: '高风险样本指数', type: 'line', smooth: true, data: riskTrend.map((item) => item.value), areaStyle: { opacity: 0.15 } }]
  }
})
const distOption = computed(() => {
  theme.value
  return {
    color: [cssVar('--c-green'), cssVar('--c-amber'), cssVar('--c-red')],
    tooltip: { trigger: 'item' },
    series: [{
      type: 'pie', radius: ['58%', '76%'],
      label: { color: cssVar('--c-text-2') },
      data: [
        { name: '基本稳定', value: 3320 },
        { name: '需要关注', value: 420 },
        { name: '高风险', value: 120 }
      ]
    }]
  }
})
function reloadCharts() {
  chartLoading.value = true
  chartError.value = ''
  window.setTimeout(() => { chartLoading.value = false }, 280)
}
function openKpi(label) {
  const path = { 在册老人: '/community/elders', 高风险老人: '/community/elders', 服务完成率: '/community/orders', 紧急事件: '/community/events' }[label]
  if (path) drill(path)
}
function drill(path) {
  care.setFilters({ community: '西湖社区', range: '近 30 天' })
  router.push({ path, query: { community: '西湖社区', range: '30' } })
}
function openExport(item) { exportItem.value = item }
function confirmExport() {
  const item = exportItem.value
  if (!item) return
  const result = care.recordExport({
    title: item.title,
    range: '西湖社区 · 近 30 天',
    fields: '姓名、风险、服务状态',
    actor: '陈晓梅'
  })
  exportItem.value = null
  showToast(result.message)
}
function logout() { clearAuth(); router.replace('/demo') }
function showToast(message) { toast.value = message; window.setTimeout(() => { toast.value = '' }, 2800) }
reloadCharts()
</script>

<style lang="scss" scoped>
.community-shell { min-height: 100dvh; color: $text-1; background: $bg; }.community-header { min-height: 70px; display: flex; align-items: center; justify-content: space-between; gap: 22px; padding: 0 max(24px, calc((100vw - 1240px) / 2)); border-bottom: 1px solid $border; background: $panel; }.community-brand { display: flex; align-items: center; gap: 10px; color: $text-1; }.community-brand__mark { display: grid; place-items: center; width: 34px; height: 34px; border-radius: 10px; color: $panel; background: $teal; }.community-brand strong,.community-brand small { display: block; }.community-brand strong { font-size: 13px; }.community-brand small { color: $text-3; font-size: 8px; letter-spacing: .12em; }.community-nav { display: flex; gap: 17px; }.community-nav a { padding: 25px 0 22px; border-bottom: 3px solid transparent; color: $text-3; font-size: 11px; white-space: nowrap; }.community-nav a:hover,.community-nav a.is-active { color: $teal; border-bottom-color: $teal; }.community-user { display: flex; align-items: center; gap: 7px; color: $text-2; font-size: 11px; }.community-user span { display: grid; place-items: center; width: 28px; height: 28px; border-radius: 50%; color: $panel; background: $teal; font-weight: 700; }.community-main { width: min(1240px, calc(100% - 48px)); margin: auto; padding: 28px 0 65px; }.community-toolbar { display: flex; justify-content: space-between; align-items: end; gap: 20px; margin-bottom: 22px; }.community-kicker { color: $teal; font-size: 10px; font-weight: 700; letter-spacing: .15em; }.community-toolbar h1 { margin: 8px 0 6px; font-size: 25px; }.community-toolbar p { margin: 0; color: $text-3; font-size: 11px; }.community-filters { display: flex; gap: 8px; }.community-filters button,.community-panel__head button { display: inline-flex; align-items: center; gap: 5px; min-height: 34px; padding: 0 10px; border: 1px solid $border; border-radius: 8px; color: $text-2; background: $panel; cursor: pointer; font: inherit; font-size: 10px; }.community-kpis { display: grid; grid-template-columns: repeat(4,1fr); gap: 12px; }.community-kpi { display: flex; align-items: center; gap: 11px; padding: 16px; border: 1px solid $border; border-radius: 11px; background: $panel; box-shadow: $shadow-sm; }.community-kpi__icon { display: grid; place-items: center; width: 36px; height: 36px; border-radius: 10px; color: $primary; background: $primary-soft; }.community-kpi--red .community-kpi__icon { color: $red; background: color-mix(in srgb,$red 12%,transparent); }.community-kpi--teal .community-kpi__icon { color: $teal; background: color-mix(in srgb,$teal 12%,transparent); }.community-kpi--amber .community-kpi__icon { color: var(--c-amber-ink); background: color-mix(in srgb,$amber 14%,transparent); }.community-kpi small,.community-kpi strong,.community-kpi em { display: block; }.community-kpi small { color: $text-3; font-size: 10px; }.community-kpi strong { margin-top: 4px; font-family: 'DIN Alternate',Arial,sans-serif; font-size: 24px; }.community-kpi em { margin-top: 3px; color: $text-3; font-size: 9px; font-style: normal; }.community-chart-row,.community-grid { display: grid; grid-template-columns: 1.2fr .8fr; gap: 16px; margin-top: 16px; }.community-panel { padding: 19px; border: 1px solid $border; border-radius: 12px; background: $panel; box-shadow: $shadow-sm; }.community-panel__head { display: flex; justify-content: space-between; align-items: start; gap: 12px; padding-bottom: 13px; border-bottom: 1px solid $border-soft; }.community-panel__head h2 { margin: 6px 0 0; font-size: 17px; }.community-panel__head button { color: $primary; border: 0; background: transparent; }.trend-chart { display: flex; align-items: end; justify-content: space-around; height: 185px; gap: 16px; padding: 18px 7px 0; border-bottom: 1px solid $border; background: repeating-linear-gradient(to top, transparent 0 44px, $border-soft 45px 46px); }.trend-column { display: flex; flex: 1; flex-direction: column; align-items: center; justify-content: end; height: 100%; gap: 7px; }.trend-column span { width: min(30px,70%); min-height: 12px; border-radius: 7px 7px 0 0; background: linear-gradient($teal,$primary); }.trend-column small { color: $text-3; font-size: 9px; }.chart-legend { display: flex; justify-content: space-between; gap: 10px; margin-top: 12px; color: $text-3; font-size: 10px; }.chart-legend span { display: inline-flex; align-items: center; gap: 5px; }.chart-legend i { width: 7px; height: 7px; border-radius: 50%; background: $teal; }.chart-legend b { color: var(--c-green-ink); font-weight: 600; }.community-total { color: $text-3; font-size: 10px; }.risk-donut { display: grid; place-items: center; width: 145px; height: 145px; margin: 17px auto 14px; border-radius: 50%; background: conic-gradient($green 0 86%, $amber 86% 97%, $red 97%); }.risk-donut > div { display: grid; place-items: center; width: 100px; height: 100px; border-radius: 50%; background: $panel; }.risk-donut strong { font-family: 'DIN Alternate',Arial,sans-serif; font-size: 25px; }.risk-donut small { color: $text-3; font-size: 9px; }.distribution-list { display: grid; gap: 7px; }.distribution-list span { display: flex; align-items: center; gap: 6px; color: $text-2; font-size: 10px; }.distribution-list b { margin-left: auto; color: $text-1; font-family: 'DIN Alternate',Arial,sans-serif; }.distribution-list i { width: 7px; height: 7px; border-radius: 50%; background: $green; }.distribution-list i.is-amber { background: $amber; }.distribution-list i.is-red { background: $red; }.drill-stats { display: grid; grid-template-columns: repeat(3,1fr); gap: 8px; margin: 17px 0; }.drill-stats span { padding: 12px; border-radius: 8px; background: $panel-sub; }.drill-stats strong,.drill-stats small { display: block; }.drill-stats strong { font-family: 'DIN Alternate',Arial,sans-serif; font-size: 20px; }.drill-stats small { margin-top: 4px; color: $text-3; font-size: 9px; }.drill-alert { display: flex; align-items: center; gap: 8px; padding: 12px; border-radius: 9px; color: var(--c-amber-ink); background: color-mix(in srgb,$amber 9%,$panel); }.drill-alert > span { flex: 1; }.drill-alert strong,.drill-alert small { display: block; }.drill-alert strong { color: $text-1; font-size: 11px; }.drill-alert small { margin-top: 3px; color: $text-3; font-size: 9px; }.drill-alert button { border: 0; color: var(--c-amber-ink); background: transparent; cursor: pointer; font: inherit; font-size: 10px; font-weight: 600; }.load-list { display: grid; gap: 15px; margin-top: 18px; }.load-list > div { display: grid; grid-template-columns: 80px 1fr 38px; align-items: center; gap: 10px; }.load-list b,.load-list small { display: block; }.load-list b { font-size: 10px; }.load-list small { margin-top: 3px; color: $text-3; font-size: 8px; }.load-list em { color: $text-2; font-size: 10px; font-style: normal; }.load-bar { height: 8px; overflow: hidden; border-radius: 10px; background: $panel-sub; }.load-bar i { display: block; height: 100%; border-radius: inherit; background: linear-gradient(90deg,$teal,$primary); }.resource-cards { display: grid; grid-template-columns: repeat(4,1fr); gap: 8px; margin-top: 17px; }.resource-cards > div { display: grid; gap: 5px; padding: 11px; border-radius: 8px; background: $panel-sub; }.resource-cards .icon { color: $teal; }.resource-cards strong { font-family: 'DIN Alternate',Arial,sans-serif; font-size: 20px; }.resource-cards span { font-size: 10px; }.resource-cards small { color: $text-3; font-size: 8px; }.order-summary { display: flex; justify-content: space-around; margin: 20px 0 13px; text-align: center; }.order-summary strong,.order-summary small { display: block; }.order-summary strong { font-family: 'DIN Alternate',Arial,sans-serif; font-size: 21px; }.order-summary small { margin-top: 4px; color: $text-3; font-size: 9px; }.progress-line { height: 8px; overflow: hidden; border-radius: 8px; background: $panel-sub; }.progress-line span { display: block; height: 100%; border-radius: inherit; background: $teal; }.order-summary + .progress-line + p { margin: 12px 0 0; color: $text-2; font-size: 10px; line-height: 1.6; }.event-panel,.reports-panel { margin-top: 16px; }.danger-badge { padding: 5px 8px; border-radius: 5px; color: var(--c-red-ink); background: color-mix(in srgb,$red 11%,transparent); font-size: 10px; }.event-row { display: flex; align-items: center; gap: 10px; padding-top: 16px; }.event-icon { display: grid; place-items: center; width: 34px; height: 34px; border-radius: 9px; color: $red; background: color-mix(in srgb,$red 11%,transparent); }.event-row span:nth-child(2) { flex: 1; }.event-row strong,.event-row small { display: block; }.event-row strong { font-size: 12px; }.event-row small { margin-top: 4px; color: $text-3; font-size: 10px; }.event-row em { color: var(--c-red-ink); font-size: 10px; font-style: normal; }.event-row button { padding: 7px 9px; border: 1px solid $red; border-radius: 6px; color: $red; background: transparent; cursor: pointer; font: inherit; font-size: 10px; }.report-links { display: grid; grid-template-columns: repeat(3,1fr); gap: 10px; margin-top: 15px; }.report-links button { display: flex; align-items: center; gap: 8px; padding: 13px; border: 1px solid $border; border-radius: 9px; color: $text-2; background: $panel-sub; cursor: pointer; text-align: left; }.report-links button .icon { color: $primary; }.report-links button span { flex: 1; font-size: 10px; }.report-links button b { color: $text-3; }.community-toast { position: fixed; left: 24px; bottom: 24px; z-index: 50; padding: 12px 15px; border-radius: 9px; color: var(--c-green-ink); background: $panel; box-shadow: $shadow-lg; font-size: 12px; }
.community-live { margin: 0 0 12px; color: $text-3; font-size: 12px; }
.chart-hit, .community-kpi { cursor: pointer; }
.community-user button { margin-left: 8px; border: 0; color: $primary; background: transparent; cursor: pointer; font: inherit; }
.community-modal { position: fixed; inset: 0; z-index: 70; display: grid; place-items: center; padding: 16px; background: color-mix(in srgb, $text-1 40%, transparent); }
.community-modal > div { width: min(440px, 94vw); padding: 20px; border-radius: 12px; background: $panel; }
.community-modal button { min-height: 36px; margin-right: 8px; padding: 0 12px; border: 1px solid $border; border-radius: 8px; background: $panel; cursor: pointer; }
.community-shell { display: grid; grid-template-columns: 220px minmax(0, 1fr); }.community-header { grid-column: 1; grid-row: 1; min-height: 100dvh; position: sticky; top: 0; flex-direction: column; align-items: stretch; justify-content: flex-start; padding: 24px 16px; }.community-nav { flex-direction: column; gap: 4px; margin-top: 28px; }.community-nav a { display: flex; align-items: center; padding: 11px 12px; border: 0; border-left: 3px solid transparent; border-radius: 8px; }.community-nav a:hover,.community-nav a.is-active { border-bottom: 0; border-left-color: $teal; background: color-mix(in srgb,$teal 8%,$panel); }.community-user { margin-top: auto; }.community-main { grid-column: 2; width: min(100%, 1240px); margin: 0; padding: 30px 28px 70px; }.health-follow-list { display: grid; margin-top: 7px; }.health-follow-list > div { display: grid; grid-template-columns: 32px minmax(0,1fr) auto auto; align-items: center; gap: 9px; padding: 12px 0; border-bottom: 1px solid $border-soft; }.health-follow-list > div:last-child { border-bottom: 0; }.health-follow-icon,.export-icon { display: grid; place-items: center; width: 30px; height: 30px; border-radius: 8px; color: $teal; background: color-mix(in srgb,$teal 11%,transparent); }.health-follow-icon.red { color: $red; background: color-mix(in srgb,$red 11%,transparent); }.health-follow-icon.amber { color: var(--c-amber-ink); background: color-mix(in srgb,$amber 12%,transparent); }.health-follow-list strong,.health-follow-list small { display: block; }.health-follow-list strong { font-size: 11px; }.health-follow-list small { margin-top: 3px; color: $text-3; font-size: 9px; }.health-follow-list em { color: $teal; font-size: 9px; font-style: normal; }.health-follow-list em.red { color: var(--c-red-ink); }.health-follow-list em.amber { color: var(--c-amber-ink); }.health-follow-list button { border: 0; color: $primary; background: transparent; cursor: pointer; font: inherit; font-size: 10px; }.export-list { display: grid; gap: 8px; margin-top: 12px; }.export-list button { display: flex; align-items: center; gap: 9px; padding: 10px; border: 1px solid $border; border-radius: 8px; color: $text-1; background: $panel-sub; cursor: pointer; text-align: left; }.export-list button:hover { border-color: $primary; }.export-list button > span:nth-child(2) { flex: 1; }.export-list strong,.export-list small { display: block; }.export-list strong { font-size: 10px; }.export-list small { margin-top: 3px; color: $text-3; font-size: 8px; }.export-list b { color: $primary; font-size: 9px; white-space: nowrap; }
@media (max-width: 1060px) { .community-shell { display: block; }.community-header { min-height: 70px; position: relative; flex-direction: row; align-items: center; padding: 12px 20px; }.community-nav { flex-direction: row; order: 3; width: 100%; margin-top: 0; justify-content: space-between; overflow-x: auto; }.community-nav a { padding: 8px 0 7px; border-left: 0; border-bottom: 3px solid transparent; border-radius: 0; }.community-nav a:hover,.community-nav a.is-active { border-left-color: transparent; border-bottom-color: $teal; background: transparent; }.community-chart-row,.community-grid { grid-template-columns: 1fr; }.community-main { width: min(100% - 36px,760px); padding: 28px 0 65px; } }
@media (max-width: 640px) { .community-toolbar { display: block; }.community-filters { margin-top: 14px; flex-wrap: wrap; }.community-kpis { grid-template-columns: repeat(2,1fr); }.resource-cards,.report-links { grid-template-columns: repeat(2,1fr); }.event-row { flex-wrap: wrap; }.event-row span:nth-child(2) { min-width: 70%; }.health-follow-list > div { grid-template-columns: 32px minmax(0,1fr) auto; }.health-follow-list button { grid-column: 2 / -1; justify-self: start; }.community-toast { right: 14px; bottom: 14px; left: 14px; } }
</style>
