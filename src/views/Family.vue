<template>
  <div class="family-shell">
    <header class="family-header">
      <router-link class="family-brand" to="/demo" aria-label="返回产品体验 Demo">
        <span class="family-brand__mark"><AppIcon name="heart" :size="18" /></span>
        <span><strong>家庭照护</strong><small>FAMILY CARE</small></span>
      </router-link>

      <nav class="family-nav" aria-label="子女端导航">
        <router-link to="/family" :class="{ 'is-active': section === 'home' }">照护</router-link>
        <router-link to="/family/elders" :class="{ 'is-active': section === 'elders' }">我的老人</router-link>
        <router-link to="/family/health" :class="{ 'is-active': section === 'health' }">健康摘要</router-link>
        <router-link to="/family/services" :class="{ 'is-active': section === 'services' }">服务</router-link>
        <router-link to="/family/notifications" :class="{ 'is-active': section === 'notifications' }">通知</router-link>
        <router-link to="/family/courses">课程</router-link>
        <router-link to="/family/products">商品</router-link>
        <router-link to="/family/profile">个人中心</router-link>
      </nav>

      <div class="family-header__right">
        <span class="demo-pill"><i></i>体验模式</span>
        <span class="family-user"><span>林</span> 林女士</span>
        <button class="icon-button" type="button" aria-label="退出子女端演示" title="退出演示" @click="logout">
          <AppIcon name="logout" :size="17" />
        </button>
      </div>
    </header>

    <main class="family-main">
      <div class="family-breadcrumb"><router-link to="/demo">产品体验</router-link><span>/</span><strong>子女端</strong></div>

      <section v-show="section === 'home' || section === 'elders'" class="family-welcome">
        <div class="welcome-copy">
          <p class="family-eyebrow">MY FAMILY · XIHU COMMUNITY</p>
          <h1>照顾她，<em>也让自己安心</em></h1>
          <p>健康变化、随访安排和社区服务都在这里汇合。你可以从一条异常提醒开始，跟进完整的照护流程。</p>
          <div class="welcome-actions">
            <button class="family-button family-button--primary" type="button" @click="scrollTo('health')">查看健康状态 <span>↓</span></button>
            <button class="family-button family-button--soft" type="button" @click="serviceFormOpen = true">申请上门服务 <span>＋</span></button>
          </div>
        </div>

        <div class="elder-card">
        <div class="elder-card__head">
            <span class="elder-card__label">当前老人</span>
            <router-link class="switch-button" to="/family/elders">管理绑定</router-link>
          </div>
          <ElderSwitcher :elders="boundElders" :model-value="care.selectedElderId" @update:model-value="onSwitchElder" />
          <div class="elder-card__profile">
            <span class="elder-avatar">{{ care.selectedElder?.name?.slice(0, 1) || '老' }}</span>
            <span><strong>{{ care.selectedElder?.name || '未绑定' }}</strong><small>{{ care.bindingOf(care.selectedElderId)?.relation || '家属' }} · {{ care.selectedElder?.community }}</small></span>
          </div>
          <div class="elder-card__status"><i></i><span>{{ care.selectedElder?.risk || '未知' }}</span><small>模拟数据 · {{ care.updatedAt }}</small></div>
          <div class="elder-card__scope"><AppIcon name="shield" :size="13" /> {{ (care.bindingOf(care.selectedElderId)?.scopes || []).join('、') || '尚未授权' }}</div>
        </div>
      </section>

      <section v-show="section === 'home'" class="family-kpis" aria-label="老人照护摘要">
        <article v-for="item in kpis" :key="item.label" class="family-kpi" :class="`family-kpi--${item.tone}`">
          <span class="family-kpi__icon"><AppIcon :name="item.icon" :size="18" /></span>
          <span class="family-kpi__body"><small>{{ item.label }}</small><strong>{{ item.value }}</strong><em>{{ item.note }}</em></span>
        </article>
      </section>

      <BindingPanel v-if="section === 'elders'" role="family" />
      <div v-show="section !== 'elders'" class="family-content" :class="{ 'is-single': section !== 'home' }">
        <div class="family-content__main">
          <section v-show="section === 'home' || section === 'health'" id="health" class="family-panel health-panel" aria-labelledby="health-title">
            <div class="family-panel__head">
              <div><span class="panel-kicker">MODULE 02 · 03</span><h2 id="health-title">健康档案与随访</h2></div>
              <span class="status-tag" :class="care.selectedElder?.risk === '正常' ? 'status-tag--green' : 'status-tag--amber'"><i></i> {{ care.selectedElder?.risk || '未知' }}</span>
            </div>
            <div class="health-grid">
              <div v-for="vital in vitals" :key="vital.label" class="vital-card">
                <span class="vital-card__top"><span>{{ vital.label }}</span><small>{{ vital.time }}</small></span>
                <strong>{{ vital.value }}<small>{{ vital.unit }}</small></strong>
                <span class="vital-card__status" :class="vital.statusTone"><i></i>{{ vital.status }}</span>
              </div>
            </div>
            <p class="field-note">原始体征：{{ rawText }}。上面是授权范围内的摘要，不是完整测量明细。</p>
            <div class="health-alert">
              <span class="health-alert__icon"><AppIcon name="alert" :size="18" /></span>
              <span class="health-alert__copy"><strong>最近一次异常已进入随访</strong><small>收缩压 156 mmHg · 工作人员将在今天联系张阿姨</small></span>
              <button type="button" @click="showFollowup = !showFollowup">{{ showFollowup ? '收起记录' : '查看进度' }} <span>↗</span></button>
            </div>
            <div v-if="showFollowup" class="followup-timeline" aria-live="polite">
              <div v-for="item in followupSteps" :key="item.title" class="followup-step" :class="{ 'is-done': item.done, 'is-current': item.current }">
                <span class="followup-step__dot"><AppIcon :name="item.done ? 'check' : 'clock'" :size="13" /></span>
                <span><strong>{{ item.title }}</strong><small>{{ item.detail }}</small></span>
              </div>
            </div>
          </section>

          <section v-show="section === 'home' || section === 'services'" id="service" class="family-panel service-panel" aria-labelledby="service-title">
            <div class="family-panel__head">
              <div><span class="panel-kicker">MODULE 04</span><h2 id="service-title">服务进度</h2></div>
              <span class="order-code">{{ activeOrder?.id || '暂无工单' }}</span>
            </div>
            <div class="service-summary">
              <div><span class="service-summary__label">{{ activeOrder?.type || '暂无服务' }}</span><strong>{{ activeOrder?.status || '可以提交新需求' }}</strong><small>{{ activeOrder?.expectAt || '等待安排' }} · 西湖社区</small></div>
              <span class="service-summary__badge">{{ activeOrder?.status || '空' }}</span>
            </div>
            <div class="service-steps">
              <div v-for="(step, index) in serviceSteps" :key="step.label" class="service-step" :class="{ 'is-done': step.done, 'is-current': step.current }">
                <span class="service-step__dot">{{ step.done ? '✓' : index + 1 }}</span>
                <span><strong>{{ step.label }}</strong><small>{{ step.detail }}</small></span>
              </div>
            </div>
            <div class="service-panel__actions">
              <button class="family-button family-button--primary" type="button" @click="serviceFormOpen = true">申请新的服务</button>
              <button class="text-button" type="button" @click="showToast(activeOrder ? activeOrder.id + ' · ' + activeOrder.status : '还没有服务记录')">查看服务记录 <span>↗</span></button>
            </div>
            <div class="service-panel__feedback">
              <span>服务完成后，由家属确认结果并留下反馈</span>
              <div>
                <button class="text-button" type="button" @click="confirmService">{{ activeOrder?.status === '待评价' || activeOrder?.status === '已完成' ? '已确认' : '确认服务完成' }}</button>
                <button class="text-button" type="button" @click="feedbackOpen = true">评价或投诉 <span>↗</span></button>
              </div>
            </div>
          </section>
        </div>

        <aside v-show="section === 'home' || section === 'notifications' || section === 'health'" class="family-content__aside">
          <section id="notice" class="family-panel notice-panel" aria-labelledby="notice-title">
            <div class="family-panel__head"><div><span class="panel-kicker">MY NOTICES</span><h2 id="notice-title">通知消息</h2></div><span class="notice-count">{{ notices.length }}</span></div>
            <div class="notice-list">
              <button v-for="notice in notices" :key="notice.id" class="notice-row" type="button" @click="openNotice(notice)">
                <span class="notice-row__icon" :class="`notice-row__icon--${notice.tone}`"><AppIcon :name="notice.icon" :size="15" /></span>
                <span><strong>{{ notice.title }}</strong><small>{{ notice.detail }}</small></span>
                <em>{{ notice.time }}</em>
              </button>
            </div>
            <router-link class="panel-link" to="/family/notifications">查看全部通知 <span>↗</span></router-link>
          </section>

          <section class="family-panel next-panel" aria-labelledby="next-title">
            <div class="family-panel__head"><div><span class="panel-kicker">UP NEXT</span><h2 id="next-title">下一步安排</h2></div><AppIcon name="calendar" :size="18" /></div>
            <div class="next-date"><strong>15</strong><span>DEC<br /><small>周二</small></span></div>
            <div class="next-copy"><strong>健康复测</strong><small>社区护理员 王老师 · 上午 09:30</small></div>
            <button class="next-action" type="button" @click="showToast('已将复测安排加入家庭提醒')"><AppIcon name="bell" :size="14" /> 加入我的提醒</button>
          </section>

        </aside>
      </div>

      <section v-show="section === 'home'" class="portal-strip" aria-labelledby="portal-title">
        <div class="portal-strip__head"><div><span class="family-eyebrow">FAMILY SERVICE</span><h2 id="portal-title">课程与商品</h2><p>为老人选择合适的课程和适老商品，详细记录统一在对应业务页面中管理。</p></div><router-link to="/family/profile">查看我的记录 <span>↗</span></router-link></div>
        <div class="portal-cards">
          <router-link v-for="service in portalServices" :id="service.anchor" :key="service.title" :to="service.to" class="portal-card">
            <span class="portal-card__icon" :class="`portal-card__icon--${service.tone}`"><AppIcon :name="service.icon" :size="18" /></span>
            <span><strong>{{ service.title }}</strong><small>{{ service.detail }}</small></span>
            <span class="portal-card__arrow">↗</span>
          </router-link>
        </div>
      </section>
    </main>

    <div v-if="serviceFormOpen" class="service-modal" role="dialog" aria-modal="true" aria-labelledby="service-modal-title">
      <div class="service-modal__card">
        <button class="service-modal__close" type="button" aria-label="关闭申请服务窗口" @click="serviceFormOpen = false">×</button>
        <span class="panel-kicker">MODULE 04 · SERVICE REQUEST</span>
        <h2 id="service-modal-title">申请社区上门服务</h2>
        <p>填写需求后，社区工作人员会先进行评估，再为张阿姨安排合适的服务人员。</p>
        <label>服务类型<select v-model="serviceForm.type"><option>上门护理</option><option>助餐助浴</option><option>健康体检</option></select></label>
        <label>期望时间<input v-model="serviceForm.expectAt" type="datetime-local" /></label>
        <label>需求说明<textarea v-model="serviceForm.note" rows="3" placeholder="例如需要协助测量血压并提醒服药"></textarea></label>
        <div class="service-modal__actions"><button class="family-button family-button--soft" type="button" @click="serviceFormOpen = false">稍后再填</button><button class="family-button family-button--primary" type="button" @click="submitService">提交服务需求</button></div>
      </div>
    </div>

    <div v-if="feedbackOpen" class="service-modal" role="dialog" aria-modal="true" aria-labelledby="feedback-modal-title">
      <div class="service-modal__card">
        <button class="service-modal__close" type="button" aria-label="关闭评价窗口" @click="feedbackOpen = false">×</button>
        <span class="panel-kicker">SERVICE FEEDBACK</span>
        <h2 id="feedback-modal-title">评价或提交投诉</h2>
        <p>你的反馈会关联到当前工单，帮助社区改进服务质量。</p>
        <label>反馈类型<select v-model="feedbackForm.type"><option>服务评价</option><option>投诉建议</option></select></label>
        <label>反馈内容<textarea v-model="feedbackForm.note" rows="3" placeholder="请填写本次服务的体验或需要改进的地方"></textarea></label>
        <div class="service-modal__actions"><button class="family-button family-button--soft" type="button" @click="feedbackOpen = false">取消</button><button class="family-button family-button--primary" type="button" @click="submitFeedback">提交反馈</button></div>
      </div>
    </div>

    <div v-if="toast" class="family-toast" role="status" aria-live="polite">{{ toast }}</div>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '@/components/AppIcon.vue'
import BindingPanel from '@/components/care/BindingPanel.vue'
import ElderSwitcher from '@/components/care/ElderSwitcher.vue'
import { useCareLoopStore } from '@/stores/careLoop'
import { clearAuth } from '@/utils/authStorage'

const router = useRouter()
const route = useRoute()
const care = useCareLoopStore()
// 子路由复用本页，用 section 决定只展开哪一块，避免子女端把全部流程堆在首页。
const section = computed(() => route.meta.section || 'home')
const showFollowup = ref(false)
const serviceFormOpen = ref(false)
const feedbackOpen = ref(false)
const toast = ref('')
const serviceForm = reactive({ type: '上门护理', expectAt: '', note: '' })
const feedbackForm = reactive({ type: '服务评价', note: '' })

const boundElders = computed(() => care.activeBindings.map((item) => {
  const elder = care.elderById(item.elderId)
  return elder ? { ...elder, relation: item.relation } : null
}).filter(Boolean))
const activeOrder = computed(() => care.primaryOrder(care.selectedElderId))
const activeFollowup = computed(() => care.primaryFollowup(care.selectedElderId))
const rawText = computed(() => care.fieldText(care.selectedElderId, 'raw', 'family'))
const notices = computed(() => care.noticesFor('family', care.selectedElderId))

const kpis = computed(() => {
  const elder = care.selectedElder
  const bp = care.vitalsOf(care.selectedElderId).find((item) => item.label === '血压')
  return [
    { label: '健康风险', value: elder?.risk || '未知', note: '授权范围内的摘要', icon: 'heart', tone: 'teal' },
    { label: '最近血压', value: bp?.value || '--', note: bp?.time || '暂无', icon: 'chart', tone: 'blue' },
    { label: '待办事项', value: `${notices.value.filter((item) => !item.read).length} 项`, note: '需要你的关注', icon: 'bell', tone: 'amber' },
    { label: '当前服务', value: activeOrder.value?.status || '无', note: activeOrder.value?.type || '尚未申请', icon: 'check', tone: 'purple' }
  ]
})

const vitals = computed(() => care.vitalsOf(care.selectedElderId).map((item) => ({
  ...item,
  statusTone: item.status === '正常' ? 'is-green' : 'is-amber'
})))

const followupSteps = computed(() => {
  const task = activeFollowup.value
  if (!task) return []
  return task.timeline.map((item, index) => ({
    title: item.title,
    detail: `${item.at} · ${item.detail}`,
    done: index < task.timeline.length - 1 || ['已完成', '已关闭'].includes(task.status),
    current: index === task.timeline.length - 1 && !['已完成', '已关闭'].includes(task.status)
  }))
})

const portalServices = [
  { title: '老年大学', detail: '浏览课程、报名与报名记录', icon: 'service', tone: 'teal', to: '/family/courses', anchor: 'courses' },
  { title: '养老商品', detail: '浏览商品、购买与购买记录', icon: 'health', tone: 'amber', to: '/family/products', anchor: 'products' }
]

const serviceSteps = computed(() => {
  const order = activeOrder.value
  const labels = [
    ['提交需求', '待评估'],
    ['社区评估', '待派单'],
    ['派单与服务', '服务中'],
    ['确认与评价', '待确认']
  ]
  const rank = { 待评估: 0, 已驳回: 0, 待派单: 1, 待接单: 1, 已接单: 2, 服务中: 2, 未完成: 2, 待确认: 3, 待评价: 3, 投诉处理中: 3, 已完成: 4 }
  const current = rank[order?.status] ?? 0
  return labels.map((item, index) => ({
    label: item[0],
    detail: order ? (index === 0 ? order.creator : item[1]) : '尚未开始',
    done: index < current,
    current: index === current
  }))
})

function scrollTo(id) {
  document.querySelector(`#${id}`)?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

function onSwitchElder(id) {
  const result = care.setSelectedElder(id)
  showToast(result.ok ? `已切换到 ${care.elderName(id)}` : result.message)
}

function openNotice(notice) {
  care.markNoticeRead(notice.id)
  showToast(notice.detail)
}

async function submitService() {
  if (!serviceForm.expectAt) {
    showToast('请选择期望时间')
    return
  }
  const result = await care.createOrder({
    elderId: care.selectedElderId,
    type: serviceForm.type,
    expectAt: serviceForm.expectAt,
    note: serviceForm.note,
    creator: care.FAMILY_NAME
  })
  if (!result.ok) {
    showToast(result.message)
    return
  }
  serviceFormOpen.value = false
  serviceForm.note = ''
  showToast(result.message)
}

async function confirmService() {
  if (!activeOrder.value) {
    showToast('还没有可确认的服务')
    return
  }
  const result = await care.confirmOrder(activeOrder.value.id, { by: care.FAMILY_NAME, ok: true, reason: '' })
  showToast(result?.message || '确认失败')
}

async function submitFeedback() {
  if (!activeOrder.value) {
    showToast('还没有可反馈的服务')
    return
  }
  const result = await care.feedbackOrder(activeOrder.value.id, {
    by: care.FAMILY_NAME,
    kind: feedbackForm.type === '投诉建议' ? '投诉' : '评价',
    note: feedbackForm.note,
    score: 5
  })
  if (!result.ok) {
    showToast(result.message)
    return
  }
  feedbackOpen.value = false
  feedbackForm.note = ''
  showToast(result.message)
}

function showToast(message) {
  toast.value = message
  window.setTimeout(() => {
    toast.value = ''
  }, 2800)
}

function logout() {
  clearAuth()
  sessionStorage.removeItem('FAMILY_DEMO_AUTH')
  router.replace('/demo')
}
</script>

<style lang="scss" scoped>
.family-shell { min-height: 100dvh; overflow-x: hidden; color: $text-1; background: radial-gradient(900px 420px at 82% 0%, color-mix(in srgb, $teal 8%, transparent), transparent 68%), $bg; }
.family-header { min-height: 72px; display: flex; align-items: center; justify-content: space-between; gap: 28px; padding: 0 max(28px, calc((100vw - 1280px) / 2)); border-bottom: 1px solid $border; background: color-mix(in srgb, $panel 92%, transparent); }
.family-brand { display: inline-flex; align-items: center; gap: 10px; color: $text-1; }
.family-brand__mark { display: grid; place-items: center; width: 34px; height: 34px; border-radius: 11px; color: #fff; background: linear-gradient(135deg, $teal, $primary); }
.family-brand strong, .family-brand small { display: block; }
.family-brand strong { font-size: 13px; }
.family-brand small { margin-top: 2px; color: $text-3; font-size: 8px; letter-spacing: .14em; }
.family-nav { display: flex; align-items: center; gap: 20px; max-width: min(690px, 58vw); overflow-x: auto; font-size: 12px; scrollbar-width: none; }
.family-nav::-webkit-scrollbar { display: none; }
.family-nav a { padding: 26px 0 23px; color: $text-3; border-bottom: 3px solid transparent; white-space: nowrap; }
.family-nav a:hover, .family-nav a.is-active { color: $text-1; border-bottom-color: $teal; }
.family-header__right { display: flex; align-items: center; gap: 15px; font-size: 11px; }
.demo-pill { display: inline-flex; align-items: center; gap: 6px; color: var(--c-green-ink); }
.demo-pill i { width: 6px; height: 6px; border-radius: 50%; background: $green; }
.family-user { display: inline-flex; align-items: center; gap: 7px; color: $text-2; }
.family-user > span { display: grid; place-items: center; width: 26px; height: 26px; border-radius: 50%; color: #fff; background: $teal; font-size: 11px; font-weight: 700; }
.icon-button { width: 36px; height: 36px; display: grid; place-items: center; border: 1px solid $border; border-radius: 9px; color: $text-2; background: $panel; cursor: pointer; }
.icon-button:hover { color: $red; border-color: color-mix(in srgb, $red 35%, $border); }
.family-main { width: min(1180px, calc(100% - 56px)); margin: 0 auto; padding: 25px 0 70px; }
.family-breadcrumb { display: flex; align-items: center; gap: 9px; color: $text-3; font-size: 11px; }
.family-breadcrumb a { color: $primary; }
.family-breadcrumb strong { color: $text-2; font-weight: 600; }
.family-welcome { display: grid; grid-template-columns: minmax(0, 1fr) 340px; align-items: center; gap: 44px; padding: 48px 0 38px; }
.family-eyebrow, .panel-kicker { color: $teal; font-size: 10px; font-weight: 700; letter-spacing: .16em; }
.welcome-copy h1 { margin: 16px 0 15px; font-size: clamp(35px, 4vw, 52px); line-height: 1.1; letter-spacing: -.06em; }
.welcome-copy h1 em { color: $teal; font-style: normal; }
.welcome-copy > p:not(.family-eyebrow) { max-width: 570px; margin: 0; color: $text-2; font-size: 14px; line-height: 1.85; }
.welcome-actions { display: flex; gap: 10px; margin-top: 25px; }
.family-button { min-height: 42px; display: inline-flex; align-items: center; justify-content: center; gap: 10px; padding: 0 15px; border: 1px solid transparent; border-radius: 9px; cursor: pointer; font: inherit; font-size: 12px; font-weight: 600; transition: transform .2s ease, box-shadow .2s ease, background .2s ease; }
.family-button:hover { transform: translateY(-2px); }
.family-button--primary { color: #fff; background: $teal; box-shadow: 0 9px 20px color-mix(in srgb, $teal 20%, transparent); }
.family-button--primary:hover { background: color-mix(in srgb, $teal 86%, $text-1); }
.family-button--soft { color: $text-1; border-color: $border; background: $panel; }
.elder-card { padding: 20px; border: 1px solid color-mix(in srgb, $teal 18%, $border); border-radius: 14px; background: linear-gradient(145deg, color-mix(in srgb, $teal 10%, $panel), $panel 72%); box-shadow: $shadow-md; }
.elder-card__head { display: flex; align-items: center; justify-content: space-between; }
.elder-card__label { color: $text-3; font-size: 11px; }
.switch-button { padding: 0; border: 0; color: $teal; background: transparent; cursor: pointer; font-size: 11px; }
.elder-card__profile { display: flex; align-items: center; gap: 12px; margin: 25px 0; }
.elder-avatar { display: grid; place-items: center; width: 52px; height: 52px; border-radius: 15px; color: #fff; background: linear-gradient(135deg, $teal, $primary); font-size: 20px; font-weight: 700; }
.elder-card__profile strong, .elder-card__profile small { display: block; }
.elder-card__profile strong { color: $text-1; font-size: 19px; }
.elder-card__profile small { margin-top: 5px; color: $text-3; font-size: 11px; }
.elder-card__status { display: grid; grid-template-columns: 7px 1fr; gap: 7px; align-items: center; padding-top: 14px; border-top: 1px solid color-mix(in srgb, $teal 16%, $border); color: var(--c-green-ink); font-size: 11px; }
.elder-card__status i { width: 7px; height: 7px; border-radius: 50%; background: $green; }
.elder-card__status small { grid-column: 2; color: $text-3; font-size: 10px; }
.elder-card__scope { display: flex; align-items: center; gap: 5px; margin-top: 12px; color: $text-3; font-size: 10px; }
.family-kpis { display: grid; grid-template-columns: repeat(4, 1fr); gap: 12px; }
.family-kpi { display: flex; align-items: center; gap: 12px; padding: 16px; border: 1px solid $border; border-radius: 12px; background: $panel; box-shadow: $shadow-sm; }
.family-kpi__icon { display: grid; place-items: center; width: 36px; height: 36px; border-radius: 10px; color: var(--tone); background: color-mix(in srgb, var(--tone) 13%, transparent); }
.family-kpi__body small, .family-kpi__body strong, .family-kpi__body em { display: block; }
.family-kpi__body small { color: $text-3; font-size: 10px; }
.family-kpi__body strong { margin: 4px 0; color: $text-1; font-size: 19px; }
.family-kpi__body em { color: $text-3; font-size: 10px; font-style: normal; }
.family-kpi--teal { --tone: #12b0a4; }
.family-kpi--blue { --tone: #3a6ff0; }
.family-kpi--amber { --tone: #f2a63b; }
.family-kpi--purple { --tone: #7a5bf0; }
.family-content { display: grid; grid-template-columns: minmax(0, 1.4fr) minmax(300px, .6fr); gap: 16px; margin-top: 16px; }
.family-content.is-single { grid-template-columns: 1fr; }
.field-note { margin: 10px 0 0; color: $text-3; font-size: 12px; }
.family-content__main, .family-content__aside { display: grid; gap: 16px; align-content: start; }
.family-panel { padding: 20px; border: 1px solid $border; border-radius: 12px; background: $panel; box-shadow: $shadow-sm; }
.family-panel__head { display: flex; align-items: flex-start; justify-content: space-between; gap: 15px; padding-bottom: 16px; border-bottom: 1px solid $border-soft; }
.family-panel__head h2 { margin: 7px 0 0; color: $text-1; font-size: 17px; letter-spacing: -.025em; }
.status-tag { display: inline-flex; align-items: center; gap: 6px; padding: 6px 9px; border-radius: 99px; font-size: 10px; }
.status-tag--green { color: var(--c-green-ink); background: color-mix(in srgb, $green 12%, transparent); }
.status-tag--amber { color: var(--c-amber-ink); background: color-mix(in srgb, $amber 16%, transparent); }
.status-tag i { width: 6px; height: 6px; border-radius: 50%; background: $green; }
.health-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 9px; padding: 17px 0; }
.vital-card { padding: 13px; border: 1px solid $border-soft; border-radius: 9px; background: $panel-sub; }
.vital-card__top { display: flex; justify-content: space-between; gap: 7px; color: $text-3; font-size: 10px; }
.vital-card__top small { font-size: 9px; }
.vital-card > strong { display: block; margin: 13px 0 9px; color: $text-1; font-family: 'DIN Alternate', 'Bahnschrift', Arial, sans-serif; font-size: 24px; }
.vital-card > strong small { margin-left: 3px; color: $text-3; font-family: inherit; font-size: 10px; font-weight: 400; }
.vital-card__status { display: inline-flex; align-items: center; gap: 5px; font-size: 9px; }
.vital-card__status i { width: 5px; height: 5px; border-radius: 50%; background: currentColor; }
.is-green { color: var(--c-green-ink); }
.is-amber { color: var(--c-amber-ink); }
.health-alert { display: flex; align-items: center; gap: 10px; padding: 12px; border: 1px solid color-mix(in srgb, $amber 26%, $border); border-radius: 10px; background: color-mix(in srgb, $amber 9%, $panel); }
.health-alert__icon { display: grid; place-items: center; width: 32px; height: 32px; flex-shrink: 0; border-radius: 9px; color: var(--c-amber-ink); background: color-mix(in srgb, $amber 16%, transparent); }
.health-alert__copy { flex: 1; min-width: 0; }
.health-alert__copy strong, .health-alert__copy small { display: block; }
.health-alert__copy strong { color: $text-1; font-size: 11px; }
.health-alert__copy small { margin-top: 4px; color: $text-3; font-size: 10px; }
.health-alert button, .text-button, .panel-link { padding: 0; border: 0; color: $primary; background: transparent; cursor: pointer; font: inherit; font-size: 10px; font-weight: 600; white-space: nowrap; }
.followup-timeline { display: grid; gap: 0; margin-top: 13px; padding: 12px 14px; border-radius: 9px; background: $panel-sub; }
.followup-step { position: relative; display: flex; align-items: center; gap: 10px; min-height: 45px; }
.followup-step:not(:last-child)::after { content: ''; position: absolute; left: 9px; top: 27px; bottom: -15px; width: 1px; background: $border; }
.followup-step__dot { z-index: 1; display: grid; place-items: center; width: 20px; height: 20px; flex-shrink: 0; border-radius: 50%; color: $text-3; background: $border; }
.followup-step.is-done .followup-step__dot { color: #fff; background: $teal; }
.followup-step.is-current .followup-step__dot { color: var(--c-amber-ink); background: color-mix(in srgb, $amber 20%, transparent); }
.followup-step strong, .followup-step small { display: block; }
.followup-step strong { color: $text-1; font-size: 10px; }
.followup-step small { margin-top: 3px; color: $text-3; font-size: 9px; }
.order-code { color: $text-3; font-family: 'DIN Alternate', 'Bahnschrift', Arial, sans-serif; font-size: 10px; }
.service-summary { display: flex; align-items: center; justify-content: space-between; gap: 15px; padding: 18px 0 12px; }
.service-summary__label, .service-summary strong, .service-summary small { display: block; }
.service-summary__label { color: $text-3; font-size: 10px; }
.service-summary strong { margin: 5px 0; color: $text-1; font-size: 15px; }
.service-summary small { color: $text-3; font-size: 10px; }
.service-summary__badge { padding: 6px 9px; border-radius: 99px; color: $primary; background: $primary-soft; font-size: 10px; }
.service-summary__badge.is-done { color: var(--c-green-ink); background: color-mix(in srgb, $green 12%, transparent); }
.service-steps { display: grid; grid-template-columns: repeat(4, 1fr); gap: 8px; padding: 9px 0 15px; }
.service-step { position: relative; display: grid; grid-template-columns: 22px 1fr; gap: 7px; }
.service-step:not(:last-child)::after { content: ''; position: absolute; left: 22px; right: -8px; top: 10px; height: 1px; background: $border; }
.service-step__dot { z-index: 1; display: grid; place-items: center; width: 20px; height: 20px; border-radius: 50%; color: $text-3; background: $border-soft; font-family: 'DIN Alternate', 'Bahnschrift', Arial, sans-serif; font-size: 9px; }
.service-step.is-done .service-step__dot { color: #fff; background: $teal; }
.service-step.is-current .service-step__dot { color: #fff; background: $primary; box-shadow: 0 0 0 4px color-mix(in srgb, $primary 14%, transparent); }
.service-step strong, .service-step small { position: relative; z-index: 1; display: block; }
.service-step strong { margin-top: 3px; color: $text-1; font-size: 10px; }
.service-step small { margin-top: 4px; color: $text-3; font-size: 9px; }
.service-panel__actions { display: flex; align-items: center; gap: 18px; padding-top: 10px; border-top: 1px solid $border-soft; }
.service-panel__feedback { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-top: 13px; padding-top: 12px; border-top: 1px dashed $border-soft; color: $text-3; font-size: 10px; }
.service-panel__feedback > div { display: flex; align-items: center; gap: 14px; flex-shrink: 0; }
.notice-count { display: grid; place-items: center; width: 22px; height: 22px; border-radius: 50%; color: #fff; background: $red; font-family: 'DIN Alternate', 'Bahnschrift', Arial, sans-serif; font-size: 11px; }
.notice-list { display: grid; gap: 2px; padding: 8px 0; }
.notice-row { display: grid; grid-template-columns: 30px minmax(0, 1fr) auto; align-items: center; gap: 8px; padding: 11px 0; border: 0; border-bottom: 1px solid $border-soft; color: inherit; background: transparent; cursor: pointer; text-align: left; }
.notice-row:last-child { border-bottom: 0; }
.notice-row__icon { display: grid; place-items: center; width: 28px; height: 28px; border-radius: 8px; }
.notice-row__icon--teal { color: $teal; background: color-mix(in srgb, $teal 13%, transparent); }
.notice-row__icon--amber { color: var(--c-amber-ink); background: color-mix(in srgb, $amber 15%, transparent); }
.notice-row strong, .notice-row small, .notice-row em { display: block; }
.notice-row strong { color: $text-1; font-size: 10px; }
.notice-row small { margin-top: 4px; color: $text-3; font-size: 9px; }
.notice-row em { color: $text-3; font-size: 9px; font-style: normal; white-space: nowrap; }
.panel-link { width: 100%; padding-top: 10px; border-top: 1px solid $border-soft; text-align: left; }
.next-panel .family-panel__head > .icon { color: $teal; }
.next-date { display: flex; align-items: center; gap: 8px; margin: 20px 0 8px; }
.next-date strong { color: $teal; font-family: 'DIN Alternate', 'Bahnschrift', Arial, sans-serif; font-size: 40px; line-height: .9; }
.next-date span { color: $text-2; font-size: 10px; line-height: 1.35; }
.next-date small { color: $text-3; }
.next-copy strong, .next-copy small { display: block; }
.next-copy strong { color: $text-1; font-size: 13px; }
.next-copy small { margin-top: 5px; color: $text-3; font-size: 10px; }
.next-action { display: inline-flex; align-items: center; gap: 6px; margin-top: 18px; padding: 0; border: 0; color: $teal; background: transparent; cursor: pointer; font: inherit; font-size: 10px; font-weight: 600; }
.profile-line { display: flex; align-items: center; gap: 10px; padding: 14px 0; }
.profile-avatar { display: grid; place-items: center; width: 34px; height: 34px; border-radius: 50%; color: #fff; background: $teal; font-size: 13px; font-weight: 700; }
.profile-line strong, .profile-line small { display: block; }
.profile-line strong { color: $text-1; font-size: 12px; }
.profile-line small { margin-top: 4px; color: $text-3; font-size: 10px; }
.profile-actions { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 7px; }
.profile-actions button { min-height: 36px; padding: 7px 8px; border: 1px solid $border; border-radius: 8px; color: $text-2; background: $panel-sub; cursor: pointer; font: inherit; font-size: 10px; text-align: left; }
.profile-actions button:hover { border-color: color-mix(in srgb, $primary 35%, $border); color: $primary; }
.portal-strip { margin-top: 16px; padding: 22px 0 0; }
.portal-strip__head { display: flex; align-items: flex-end; justify-content: space-between; gap: 15px; margin-bottom: 14px; }
.portal-strip__head h2 { margin: 7px 0 0; color: $text-1; font-size: 18px; }
.portal-strip__head p { margin: 7px 0 0; color: $text-3; font-size: 11px; line-height: 1.6; }
.portal-strip__head a { color: $primary; font-size: 11px; font-weight: 600; }
.portal-cards { display: grid; grid-template-columns: repeat(3, 1fr); gap: 12px; }
.portal-card { display: flex; align-items: center; gap: 11px; padding: 15px; border: 1px solid $border; border-radius: 11px; background: $panel; box-shadow: $shadow-sm; }
.portal-card:hover { border-color: color-mix(in srgb, $primary 35%, $border); box-shadow: $shadow-md; }
.portal-card__icon { display: grid; place-items: center; width: 34px; height: 34px; border-radius: 10px; }
.portal-card__icon--teal { color: $teal; background: color-mix(in srgb, $teal 13%, transparent); }
.portal-card__icon--amber { color: var(--c-amber-ink); background: color-mix(in srgb, $amber 15%, transparent); }
.portal-card__icon--blue { color: $primary; background: $primary-soft; }
.portal-card strong, .portal-card small { display: block; }
.portal-card strong { color: $text-1; font-size: 12px; }
.portal-card small { margin-top: 4px; color: $text-3; font-size: 9px; }
.portal-card > span:nth-child(2) { flex: 1; }
.portal-card__arrow { color: $text-3; font-size: 14px; }
.portal-secondary { display: flex; align-items: center; gap: 16px; margin-top: 12px; color: $text-3; font-size: 10px; }
.portal-secondary a { color: $text-2; }
.portal-secondary a:hover { color: $primary; }
.service-modal { position: fixed; inset: 0; z-index: 100; display: grid; place-items: center; padding: 20px; background: color-mix(in srgb, $text-1 52%, transparent); }
.service-modal__card { position: relative; width: min(100%, 470px); padding: 28px; border: 1px solid $border; border-radius: 16px; background: $panel; box-shadow: $shadow-xl; }
.service-modal__close { position: absolute; top: 13px; right: 15px; width: 32px; height: 32px; border: 0; border-radius: 8px; color: $text-2; background: transparent; cursor: pointer; font-size: 24px; }
.service-modal__card h2 { margin: 11px 0 9px; color: $text-1; font-size: 22px; }
.service-modal__card > p { margin: 0 0 22px; color: $text-2; font-size: 12px; line-height: 1.7; }
.service-modal__card label { display: block; margin-top: 14px; color: $text-2; font-size: 11px; font-weight: 600; }
.service-modal__card select, .service-modal__card textarea { width: 100%; margin-top: 7px; padding: 10px 11px; border: 1px solid $border; border-radius: 8px; color: $text-1; background: $panel-sub; font: inherit; font-size: 12px; }
.service-modal__card textarea { resize: vertical; line-height: 1.6; }
.service-modal__actions { display: flex; justify-content: flex-end; gap: 9px; margin-top: 22px; }
.family-toast { position: fixed; right: 28px; bottom: 28px; z-index: 120; padding: 12px 16px; border: 1px solid color-mix(in srgb, $teal 20%, $border); border-radius: 10px; color: $text-1; background: $panel; box-shadow: $shadow-lg; font-size: 12px; }
@media (max-width: 980px) {
  .family-header { padding: 0 20px; }
  .family-nav { gap: 14px; max-width: 52vw; }
  .family-main { width: min(100% - 36px, 760px); }
  .family-welcome, .family-content { grid-template-columns: 1fr; }
  .family-content__aside { grid-template-columns: repeat(2, 1fr); }
}
@media (max-width: 680px) {
  .family-header { flex-wrap: wrap; gap: 10px; padding: 14px 18px; }
  .family-nav { order: 3; width: 100%; max-width: none; justify-content: flex-start; }
  .family-nav a { padding: 8px 0 7px; }
  .family-header__right { margin-left: auto; }
  .family-main { width: min(100% - 28px, 560px); padding-top: 18px; }
  .family-welcome { gap: 24px; padding: 34px 0 28px; }
  .welcome-copy h1 { font-size: 39px; }
  .welcome-actions, .service-panel__actions, .service-panel__feedback { flex-wrap: wrap; }
  .service-panel__feedback > div { width: 100%; flex-wrap: wrap; }
  .family-kpis, .health-grid, .portal-cards, .family-content__aside { grid-template-columns: repeat(2, 1fr); }
  .family-kpi { padding: 12px; }
  .family-kpi__body strong { font-size: 16px; }
  .health-alert { align-items: flex-start; flex-wrap: wrap; }
  .health-alert button { margin-left: 42px; }
  .service-steps { grid-template-columns: repeat(2, 1fr); gap: 16px 8px; }
  .service-step:nth-child(2)::after { display: none; }
  .portal-cards { grid-template-columns: 1fr; }
  .family-toast { right: 14px; bottom: 14px; left: 14px; }
}
@media (prefers-reduced-motion: reduce) {
  .family-button { transition: none; }
  .family-button:hover { transform: none; }
}
</style>
