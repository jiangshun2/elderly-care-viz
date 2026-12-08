<template>
  <section class="board" :class="{ 'is-elder': role === 'elder' }">
    <header class="board__head">
      <div>
        <p class="board__kicker">紧急事件</p>
        <h2>{{ role === 'elder' ? '紧急求助' : '事件处置' }}</h2>
        <DataFreshness :scope="care.filters.community" range="实时" :updated-at="care.updatedAt" @refresh="reload" />
      </div>
      <span v-if="openCount" class="board__alert">{{ openCount }} 项未结案</span>
    </header>

    <div v-if="role === 'elder'" class="sos">
      <p>如果出现身体不适或危险，请使用下面的按钮。这和普通服务申请不是同一件事。</p>
      <p>社区电话：0571-88001234</p>
      <p>当前地址：{{ care.fieldText(elderId || care.SELF_ELDER_ID, 'address', 'elder') }}</p>
      <button class="sos__btn" type="button" @click="step = 1">发起紧急求助</button>
      <div v-if="step === 1" class="sos__box">
        <p>确认要向社区发起紧急求助吗？若情况危急，请同时拨打 120。</p>
        <button type="button" @click="step = 0">先不求助</button>
        <button type="button" @click="step = 2">继续选择情况</button>
      </div>
      <div v-else-if="step === 2" class="sos__box">
        <label>当前情况
          <select v-model="situation"><option>身体不适</option><option>摔倒</option><option>无法联系到家人</option></select>
        </label>
        <button type="button" :disabled="busy" @click="submitSos">{{ busy ? '提交中…' : '提交事件' }}</button>
      </div>
      <p v-if="formError" class="form__error" role="alert">{{ formError }}</p>
    </div>

    <p v-if="loading" class="board__state">正在加载事件…</p>
    <p v-else-if="!rows.length" class="board__state">当前没有紧急事件。</p>
    <button v-for="item in rows" :key="item.id" type="button" class="event-line" @click="open(item)">
      <span><b>{{ care.elderName(item.elderId) }} · {{ item.situation }}</b><small>{{ item.id }} · {{ item.level }}</small></span>
      <StatusTag :label="item.status" />
    </button>

    <div v-if="current" class="drawer" role="dialog" aria-modal="true" aria-labelledby="event-title">
      <div class="drawer__card">
        <button class="drawer__close" type="button" aria-label="关闭事件详情" @click="current = null">×</button>
        <p class="board__kicker">{{ current.id }}</p>
        <h3 id="event-title">{{ care.elderName(current.elderId) }} · {{ current.level }}</h3>
        <StatusTag :label="current.status" />
        <p>最近更新 {{ current.timeline.at(-1)?.at || care.updatedAt }}</p>
        <StatusTimeline :items="current.timeline" />
        <div class="actions">
          <template v-if="role === 'staff' || role === 'community'">
            <button v-if="current.status === '待受理' || current.status === '待响应'" type="button" @click="run('accept')">受理</button>
            <label v-if="current.status === '已受理'">处置人员
              <select v-model="assignee"><option>王老师</option><option>李师傅</option><option>陈老师</option></select>
            </label>
            <button v-if="current.status === '已受理'" type="button" @click="run('dispatch', { assignee })">派遣</button>
            <button v-if="current.status === '已派遣' || current.status === '已派单'" type="button" @click="run('arrive')">记录到场</button>
            <label v-if="current.status === '已到场' || current.status === '处置中'">处置结果
              <textarea v-model="note" rows="3"></textarea>
            </label>
            <button v-if="current.status === '已到场'" type="button" @click="run('handle', { note })">提交处置</button>
            <button v-if="current.status === '待结案' || current.status === '处置中'" type="button" @click="closeOpen = true">结案</button>
            <button v-if="role === 'community'" type="button" @click="run('notify')">通知家属</button>
            <label v-if="role === 'community'">调整等级
              <select v-model="level"><option>一般</option><option>关注</option><option>紧急</option></select>
            </label>
            <button v-if="role === 'community'" type="button" @click="run('level', { level })">保存等级</button>
            <button v-if="current.status === '已结案' || current.status === '误报'" type="button" @click="reviewOpen = true">填写复盘</button>
          </template>
          <template v-else-if="role === 'elder'">
            <label>我已安全的说明
              <textarea v-model="note" rows="3" placeholder="例如虚惊一场，已经坐下休息"></textarea>
            </label>
            <button type="button" @click="run('safe', { reason: note })">我已安全</button>
          </template>
          <p v-else>家属可以查看处置进度。联系方式和处置细节按授权范围显示。</p>
        </div>
        <p v-if="formError" class="form__error" role="alert">{{ formError }}</p>
      </div>
    </div>

    <ConfirmAction :open="closeOpen" title="确认结案" message="结案前应已联系老人、通知家属并填写处置结果。" :busy="busy" @cancel="closeOpen = false" @confirm="doClose">
      <label class="reason-label">结案原因<textarea v-model="note" rows="3"></textarea></label>
    </ConfirmAction>
    <ConfirmAction :open="reviewOpen" title="事件复盘" message="复盘会追加到时间线，不覆盖处置记录。" :busy="busy" @cancel="reviewOpen = false" @confirm="doReview">
      <label class="reason-label">复盘说明<textarea v-model="note" rows="3"></textarea></label>
    </ConfirmAction>
  </section>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import ConfirmAction from '@/components/care/ConfirmAction.vue'
import DataFreshness from '@/components/care/DataFreshness.vue'
import StatusTag from '@/components/care/StatusTag.vue'
import StatusTimeline from '@/components/care/StatusTimeline.vue'
import { useCareLoopStore } from '@/stores/careLoop'

const props = defineProps({
  role: { type: String, default: 'staff' },
  elderId: { type: String, default: '' }
})
const care = useCareLoopStore()
const route = useRoute()
const loading = ref(true)
const step = ref(0)
const situation = ref('身体不适')
const current = ref(null)
const busy = ref(false)
const formError = ref('')
const assignee = ref('王老师')
const note = ref('')
const level = ref('紧急')
const closeOpen = ref(false)
const reviewOpen = ref(false)
const rows = computed(() => care.events.filter((item) => !props.elderId || item.elderId === props.elderId))
const openCount = computed(() => rows.value.filter((item) => !['已结案', '误报'].includes(item.status)).length)

function reload() {
  loading.value = true
  window.setTimeout(() => { loading.value = false }, 220)
}
function open(item) {
  current.value = item
  formError.value = ''
  level.value = item.level
}
function refresh() {
  if (!current.value) return
  current.value = care.events.find((item) => item.id === current.value.id) || null
}
async function run(action, payload = {}) {
  if (!current.value || busy.value) return
  busy.value = true
  const actor = props.role === 'elder' ? '张阿姨' : props.role === 'community' ? '陈晓梅' : '王老师'
  const result = await care.actEvent(current.value.id, action, payload, actor)
  busy.value = false
  if (!result?.ok) {
    formError.value = result?.message || '操作失败'
    return
  }
  formError.value = ''
  note.value = ''
  refresh()
}
async function submitSos() {
  busy.value = true
  const result = await care.createEmergency({ elderId: props.elderId || care.selfElderId || care.SELF_ELDER_ID, situation: situation.value, actor: '张阿姨' })
  busy.value = false
  if (!result?.ok) {
    formError.value = result.message
    return
  }
  step.value = 0
  const created = care.events.find((item) => item.id === result.id)
  if (created) current.value = created
}
function doClose() {
  run('close', { reason: note.value })
  if (!formError.value) closeOpen.value = false
}
function doReview() {
  run('review', { note: note.value })
  if (!formError.value) reviewOpen.value = false
}
watch(() => route.query.id, (id) => {
  if (!id) return
  const hit = care.events.find((item) => item.id === id)
  if (hit) current.value = hit
}, { immediate: true })
reload()
</script>

<style lang="scss" scoped>
.board { padding: 18px; border: 1px solid $border; border-radius: 12px; background: $panel; }
.board.is-elder { font-size: 18px; }
.board__head { display: flex; justify-content: space-between; gap: 12px; }
.board__kicker { margin: 0; color: $primary; font-size: 12px; font-weight: 700; }
.board__alert { padding: 4px 8px; border-radius: 4px; color: var(--c-red-ink); background: color-mix(in srgb, $red 12%, transparent); font-size: 12px; }
.sos__btn, .actions button, .sos__box button { min-height: 48px; padding: 0 14px; border: 0; border-radius: 8px; color: $panel; background: $red; cursor: pointer; font: inherit; font-size: 18px; }
.actions button, .sos__box button { min-height: 40px; font-size: 14px; color: $text-1; background: $panel-sub; border: 1px solid $border; }
.board.is-elder .actions button { min-height: 48px; font-size: 18px; }
.sos__box, .actions { display: grid; gap: 8px; margin-top: 12px; }
.event-line { display: flex; justify-content: space-between; gap: 8px; width: 100%; padding: 12px 0; border: 0; border-bottom: 1px solid $border-soft; color: inherit; background: transparent; cursor: pointer; text-align: left; }
.event-line small, .board__state { display: block; color: $text-3; }
.form__error { color: var(--c-red-ink); }
.drawer { position: fixed; inset: 0; z-index: 60; display: grid; justify-content: end; background: color-mix(in srgb, $text-1 36%, transparent); }
.drawer__card { width: min(460px, 94vw); height: 100%; overflow: auto; padding: 22px 20px 40px; background: $panel; }
.drawer__close { float: right; border: 0; background: transparent; color: $text-2; font-size: 24px; cursor: pointer; }
label { display: grid; gap: 4px; color: $text-2; font-size: 14px; }
select, textarea { min-height: 40px; padding: 8px; border: 1px solid $border; border-radius: 8px; color: $text-1; background: $panel; font: inherit; }
.reason-label { display: grid; gap: 4px; }
button:focus-visible, select:focus-visible, textarea:focus-visible { outline: 3px solid $amber; outline-offset: 2px; }
</style>
