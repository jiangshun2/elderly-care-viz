<template>
  <section class="board" :class="{ 'is-elder': large }">
    <header class="board__head">
      <div>
        <p class="board__kicker">服务工单</p>
        <h2>{{ title }}</h2>
        <DataFreshness :scope="care.filters.community" :range="care.filters.range" :updated-at="care.updatedAt" @refresh="reload" />
      </div>
      <button v-if="canCreate" class="board__primary" type="button" @click="wizard = 1">申请服务</button>
    </header>

    <div v-if="canCreate && highlighted" class="board__current">
      <div>
        <b>{{ highlighted.type }}</b>
        <small>{{ highlighted.id }} · {{ highlighted.expectAt }}</small>
      </div>
      <StatusTag :label="highlighted.status" />
    </div>
    <ServiceProgress v-if="highlighted" :status="highlighted.status" />

    <p v-if="loading" class="board__state">正在加载工单…</p>
    <p v-else-if="!rows.length" class="board__state">当前范围内没有工单。可以提交新的服务需求。</p>

    <div v-else class="board__table">
      <button v-for="item in rows" :key="item.id" type="button" class="order-line" @click="open(item)">
        <span><b>{{ item.type }}</b><small>{{ item.id }} · {{ care.elderName(item.elderId) }} · {{ item.expectAt }}</small></span>
        <StatusTag :label="item.status" />
      </button>
    </div>

    <form v-if="wizard" class="wizard" @submit.prevent="nextWizard">
      <h3>申请服务 · 第 {{ wizard }} 步</h3>
      <label v-if="wizard === 1">服务类型
        <select v-model="draft.type"><option>上门护理</option><option>助餐助浴</option><option>健康体检</option></select>
      </label>
      <label v-else-if="wizard === 2">期望时间
        <input v-model="draft.expectAt" type="datetime-local" />
      </label>
      <label v-else>需求说明
        <textarea v-model="draft.note" rows="3" placeholder="例如需要协助测量血压"></textarea>
      </label>
      <p v-if="wizard === 3" class="wizard__summary">将提交：{{ draft.type }}，{{ draft.expectAt || '未选时间' }}。{{ draft.note || '无补充说明' }}</p>
      <p v-if="formError" class="form__error" role="alert">{{ formError }}</p>
      <div class="wizard__actions">
        <button type="button" @click="wizard = wizard === 1 ? 0 : wizard - 1">{{ wizard === 1 ? '取消' : '上一步' }}</button>
        <button class="board__primary" type="submit" :disabled="busy">{{ wizard === 3 ? (busy ? '提交中…' : '确认提交') : '下一步' }}</button>
      </div>
    </form>

    <div v-if="current" class="drawer" role="dialog" aria-modal="true" aria-labelledby="order-title">
      <div class="drawer__card">
        <button class="drawer__close" type="button" aria-label="关闭工单详情" @click="current = null">×</button>
        <p class="board__kicker">{{ current.id }}</p>
        <h3 id="order-title">{{ current.type }} · {{ care.elderName(current.elderId) }}</h3>
        <StatusTag :label="current.status" />
        <p>{{ current.note }}</p>
        <p>责任人：{{ current.assignee || '尚未指派' }} · 优先级 {{ current.priority }}</p>
        <ServiceProgress :status="current.status" />
        <StatusTimeline :items="current.timeline" />

        <div v-if="role === 'staff'" class="actions">
          <button v-if="current.status === '待接单'" type="button" @click="runStaff('accept')">接单</button>
          <button v-if="current.status === '待接单'" type="button" @click="askReason('reject')">拒单</button>
          <button v-if="current.status === '已接单'" type="button" @click="runStaff('start')">开始服务</button>
          <label v-if="current.status === '服务中'">服务结果
            <textarea v-model="resultNote" rows="3"></textarea>
          </label>
          <button v-if="current.status === '服务中'" type="button" @click="runStaff('complete', { note: resultNote })">提交完成</button>
          <button v-if="current.status === '服务中' || current.status === '已接单'" type="button" @click="askReason('fail')">无法完成</button>
        </div>

        <div v-else-if="role === 'community'" class="actions">
          <label v-if="current.status === '待评估' || current.status === '待审核'">指派
            <select v-model="assignee"><option value="">稍后派单</option><option>王老师</option><option>李师傅</option><option>陈老师</option></select>
          </label>
          <button v-if="current.status === '待评估' || current.status === '待审核'" type="button" @click="runReview('approve')">审核通过</button>
          <button v-if="current.status === '待评估' || current.status === '待审核'" type="button" @click="askReason('reject')">驳回</button>
          <label v-if="current.status === '待派单' || current.status === '待接单'">改派给
            <select v-model="assignee"><option>王老师</option><option>李师傅</option><option>陈老师</option></select>
          </label>
          <button v-if="current.status === '待派单' || current.status === '待接单'" type="button" @click="askReason('assign')">改派</button>
        </div>

        <div v-else class="actions">
          <button v-if="current.status === '待确认'" type="button" @click="confirm(true)">确认服务完成</button>
          <button v-if="current.status === '待确认'" type="button" @click="askReason('unfinished')">还未完成</button>
          <label v-if="current.status === '待评价'">评分
            <select v-model="score"><option :value="5">5 分</option><option :value="4">4 分</option><option :value="3">3 分</option></select>
          </label>
          <label v-if="current.status === '待评价' || current.status === '已完成'">评价或投诉
            <textarea v-model="feedback" rows="3"></textarea>
          </label>
          <button v-if="current.status === '待评价'" type="button" @click="sendFeedback('评价')">提交评价</button>
          <button v-if="current.status === '待评价' || current.status === '已完成'" type="button" @click="sendFeedback('投诉')">提交投诉</button>
          <p v-if="current.status !== '待确认' && current.status !== '待评价' && current.status !== '已完成'" class="hint">下一步由{{ nextHint }}处理。确认按钮会在服务结果提交后出现。</p>
        </div>
        <p v-if="formError" class="form__error" role="alert">{{ formError }}</p>
      </div>
    </div>

    <ConfirmAction :open="reasonOpen" :title="reasonTitle" message="这个操作会写入时间线，不能直接改掉历史记录。" :busy="busy" @cancel="reasonOpen = false" @confirm="submitReason">
      <label class="reason-label">原因
        <textarea v-model="reason" rows="3"></textarea>
      </label>
    </ConfirmAction>
  </section>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import ConfirmAction from '@/components/care/ConfirmAction.vue'
import DataFreshness from '@/components/care/DataFreshness.vue'
import ServiceProgress from '@/components/care/ServiceProgress.vue'
import StatusTag from '@/components/care/StatusTag.vue'
import StatusTimeline from '@/components/care/StatusTimeline.vue'
import { useCareLoopStore } from '@/stores/careLoop'

const props = defineProps({
  role: { type: String, default: 'staff' },
  elderId: { type: String, default: '' },
  large: { type: Boolean, default: false },
  actor: { type: String, default: '' }
})

const care = useCareLoopStore()
const route = useRoute()
const loading = ref(true)
const wizard = ref(0)
const current = ref(null)
const busy = ref(false)
const formError = ref('')
const resultNote = ref('')
const feedback = ref('')
const score = ref(5)
const assignee = ref('王老师')
const reasonOpen = ref(false)
const reason = ref('')
const reasonAction = ref('')
const draft = reactive({ type: '上门护理', expectAt: '', note: '' })

const actorName = computed(() => props.actor || (props.role === 'elder' ? '张阿姨' : props.role === 'family' ? care.FAMILY_NAME : props.role === 'community' ? '陈晓梅' : '王老师'))
const canCreate = computed(() => props.role === 'elder' || props.role === 'family')
const title = computed(() => (canCreate.value ? '我的服务' : props.role === 'community' ? '工单管理' : '服务工单'))
const rows = computed(() => care.orders.filter((item) => !props.elderId || item.elderId === props.elderId))
const highlighted = computed(() => (props.elderId ? care.primaryOrder(props.elderId) : null))
const reasonTitle = computed(() => ({ reject: '确认拒单或驳回', fail: '标记无法完成', assign: '确认改派', unfinished: '确认服务未完成' }[reasonAction.value] || '请确认'))
const nextHint = computed(() => {
  const status = current.value?.status
  if (status === '待评估' || status === '待派单') return '社区'
  if (status === '待接单' || status === '已接单' || status === '服务中') return '工作人员'
  return '社区或工作人员'
})

function reload() {
  loading.value = true
  window.setTimeout(() => { loading.value = false }, 240)
}
function open(item) {
  current.value = item
  formError.value = ''
}
function refreshCurrent() {
  if (!current.value) return
  current.value = care.orders.find((item) => item.id === current.value.id) || null
}
async function apply(result) {
  const resolved = await result
  busy.value = false
  if (!resolved?.ok) {
    formError.value = resolved?.message || '操作失败'
    return false
  }
  formError.value = ''
  refreshCurrent()
  return true
}
async function runStaff(action, payload) {
  if (busy.value || !current.value) return
  busy.value = true
  await apply(care.staffOrder(current.value.id, action, payload, actorName.value))
}
async function runReview(decision) {
  if (busy.value || !current.value) return
  busy.value = true
  await apply(care.reviewOrder(current.value.id, { decision, assignee: assignee.value, actor: actorName.value }))
}
function askReason(action) {
  reasonAction.value = action
  reason.value = ''
  formError.value = ''
  reasonOpen.value = true
}
async function submitReason() {
  if (!current.value) return
  busy.value = true
  let result
  if (reasonAction.value === 'reject' && props.role === 'staff') result = care.staffOrder(current.value.id, 'reject', { reason: reason.value }, actorName.value)
  else if (reasonAction.value === 'fail') result = care.staffOrder(current.value.id, 'fail', { reason: reason.value }, actorName.value)
  else if (reasonAction.value === 'reject') result = care.reviewOrder(current.value.id, { decision: 'reject', reason: reason.value, actor: actorName.value })
  else if (reasonAction.value === 'assign') result = care.reviewOrder(current.value.id, { decision: 'assign', assignee: assignee.value, reason: reason.value, actor: actorName.value })
  else result = care.confirmOrder(current.value.id, { by: actorName.value, ok: false, reason: reason.value })
  if (await apply(result)) reasonOpen.value = false
}
async function confirm(passed) {
  if (!current.value) return
  busy.value = true
  await apply(care.confirmOrder(current.value.id, { by: actorName.value, ok: passed, reason: '' }))
}
async function sendFeedback(kind) {
  if (!current.value) return
  busy.value = true
  await apply(care.feedbackOrder(current.value.id, { by: actorName.value, kind, note: feedback.value, score: score.value }))
}
async function nextWizard() {
  formError.value = ''
  if (wizard.value === 1) {
    wizard.value = 2
    return
  }
  if (wizard.value === 2) {
    if (!draft.expectAt) {
      formError.value = '请选择期望时间'
      return
    }
    wizard.value = 3
    return
  }
  const elderId = props.elderId || care.selectedElderId || care.SELF_ELDER_ID
  busy.value = true
  const result = await care.createOrder({ elderId, type: draft.type, expectAt: draft.expectAt, note: draft.note, creator: actorName.value })
  busy.value = false
  if (!result.ok) {
    formError.value = result.message
    return
  }
  wizard.value = 0
  draft.note = ''
  const created = care.orders.find((item) => item.id === result.id)
  if (created) current.value = created
}
watch(() => route.query.id, (id) => {
  if (!id) return
  const hit = care.orders.find((item) => item.id === id)
  if (hit) current.value = hit
}, { immediate: true })
reload()
</script>

<style lang="scss" scoped>
.board { padding: 18px; border: 1px solid $border; border-radius: 12px; background: $panel; }
.board.is-elder { font-size: 18px; }
.board.is-elder .board__kicker, .board.is-elder small, .board.is-elder .hint { font-size: 16px; }
.board__head { display: flex; justify-content: space-between; gap: 12px; align-items: flex-start; }
.board__kicker { margin: 0; color: $primary; font-size: 12px; font-weight: 700; }
.board h2, .drawer h3, .wizard h3 { margin: 4px 0 8px; }
.board__current, .order-line { display: flex; justify-content: space-between; gap: 8px; align-items: center; width: 100%; padding: 12px; border: 0; border-bottom: 1px solid $border-soft; color: inherit; background: transparent; text-align: left; }
.order-line { cursor: pointer; }
.order-line b, .order-line small, .board__current small { display: block; }
.order-line small, .board__current small { color: $text-3; }
.board__state, .hint, .wizard__summary { color: $text-2; font-size: 14px; line-height: 1.6; }
.board__primary, .actions button, .wizard__actions button { min-height: 40px; padding: 0 12px; border: 1px solid $border; border-radius: 8px; color: $text-1; background: $panel-sub; cursor: pointer; font: inherit; }
.board__primary { border-color: $primary; color: $panel; background: $primary; }
.board.is-elder .board__primary, .board.is-elder .actions button { min-height: 48px; }
.wizard, .actions { display: grid; gap: 10px; margin-top: 12px; }
.wizard label, .actions label, .reason-label { display: grid; gap: 4px; color: $text-2; font-size: 14px; }
.wizard select, .wizard input, .wizard textarea, .actions select, .actions textarea, .reason-label textarea { min-height: 40px; padding: 8px; border: 1px solid $border; border-radius: 8px; color: $text-1; background: $panel; font: inherit; }
.wizard__actions { display: flex; justify-content: flex-end; gap: 8px; }
.form__error { color: var(--c-red-ink); }
.drawer { position: fixed; inset: 0; z-index: 60; display: grid; justify-content: end; background: color-mix(in srgb, $text-1 36%, transparent); }
.drawer__card { width: min(460px, 94vw); height: 100%; overflow: auto; padding: 22px 20px 40px; background: $panel; }
.drawer__close { float: right; width: 36px; height: 36px; border: 0; background: transparent; color: $text-2; cursor: pointer; font-size: 24px; }
.actions { grid-template-columns: 1fr; }
button:focus-visible, select:focus-visible, textarea:focus-visible, input:focus-visible { outline: 3px solid $amber; outline-offset: 2px; }
</style>
