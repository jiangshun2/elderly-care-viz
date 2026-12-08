<template>
  <section class="board">
    <header class="board__head">
      <div>
        <p class="board__kicker">健康随访</p>
        <h2>异常与随访任务</h2>
        <DataFreshness :scope="care.filters.community" :range="care.filters.range" :updated-at="care.updatedAt" @refresh="reload" />
      </div>
      <label class="board__filter">风险
        <select v-model="level">
          <option value="">全部</option>
          <option>高风险</option>
          <option>关注</option>
          <option>普通</option>
        </select>
      </label>
    </header>

    <p v-if="loading" class="board__state">正在加载随访任务…</p>
    <p v-else-if="error" class="board__state" role="alert">{{ error }} <button type="button" @click="reload">重试</button></p>
    <p v-else-if="!rows.length" class="board__state">这个筛选下没有随访任务。可以改风险等级，或等新的异常进入。</p>

    <div v-else class="board__table" role="table">
      <div class="board__row board__row--head" role="row">
        <span>任务</span><span>老人</span><span>指标</span><span>状态</span><span>截止</span><span>操作</span>
      </div>
      <div v-for="item in rows" :key="item.id" class="board__row" role="row">
        <span><b>{{ item.id }}</b></span>
        <span>{{ care.elderName(item.elderId) }}</span>
        <span>{{ item.metric }} {{ item.value }}<small>规则 {{ item.ruleVersion }}</small></span>
        <StatusTag :label="item.status" />
        <span>{{ item.due }}</span>
        <button type="button" @click="open(item)">{{ role === 'staff' ? '处理' : '查看' }}</button>
      </div>
    </div>

    <div v-if="current" class="drawer" role="dialog" aria-modal="true" aria-labelledby="followup-title">
      <div class="drawer__card">
        <button class="drawer__close" type="button" aria-label="关闭随访详情" @click="current = null">×</button>
        <p class="board__kicker">{{ current.id }}</p>
        <h3 id="followup-title">{{ care.elderName(current.elderId) }} · {{ current.metric }}</h3>
        <p class="drawer__meta">{{ current.value }} · 规则版本 {{ current.ruleVersion }} · 负责人 {{ current.owner }}</p>
        <StatusTag :label="current.status" />
        <p class="drawer__field">住址：{{ care.fieldText(current.elderId, 'address', role) }}</p>
        <p class="drawer__field">电话：{{ care.fieldText(current.elderId, 'phone', role) }}</p>
        <p class="drawer__field">原始体征：{{ care.fieldText(current.elderId, 'raw', role) }}</p>
        <StatusTimeline :items="current.timeline" />

        <form v-if="role === 'staff' && !closed" class="form" @submit.prevent="submit">
          <p class="form__error" v-if="formError" role="alert">{{ formError }}</p>
          <label>联系方式
            <select v-model="form.channel"><option>电话</option><option>上门</option><option>社区现场</option></select>
          </label>
          <label>联系结果
            <select v-model="form.result"><option>已联系</option><option>未接通</option><option>拒绝处理</option><option>需要家属协助</option></select>
          </label>
          <label>当前情况
            <select v-model="form.situation"><option>症状平稳</option><option>仍感不适</option><option>需要家属在场</option></select>
          </label>
          <label>是否安排复测
            <select v-model="form.retest"><option value="否">否</option><option value="是">是</option></select>
          </label>
          <label v-if="form.retest === '是'">复测时间
            <input v-model="form.retestAt" type="datetime-local" />
          </label>
          <label>是否转介
            <select v-model="form.refer"><option value="否">否</option><option value="是">是</option></select>
          </label>
          <label>处理备注
            <textarea v-model="form.note" rows="3" placeholder="记录联系情况和给老人的说明"></textarea>
          </label>
          <button class="board__primary" type="submit" :disabled="busy">{{ busy ? '提交中…' : '提交随访记录' }}</button>
        </form>
        <p v-else-if="role === 'community'" class="drawer__note">社区端监督超时和趋势，具体联系记录由随访人员填写，避免覆盖原始记录。</p>
      </div>
    </div>
  </section>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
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
const level = ref('')
const loading = ref(true)
const error = ref('')
const current = ref(null)
const busy = ref(false)
const formError = ref('')
const form = reactive({ channel: '电话', result: '已联系', situation: '症状平稳', retest: '否', retestAt: '', refer: '否', note: '' })

const rows = computed(() => care.followups.filter((item) => {
  if (props.elderId && item.elderId !== props.elderId) return false
  if (level.value && item.level !== level.value) return false
  return true
}))
const closed = computed(() => current.value && ['已完成', '已关闭'].includes(current.value.status))

function reload() {
  loading.value = true
  error.value = ''
  window.setTimeout(() => {
    loading.value = false
  }, 280)
}

function open(item) {
  current.value = item
  formError.value = ''
}

async function submit() {
  if (busy.value || !current.value) return
  busy.value = true
  formError.value = ''
  const result = await care.submitFollowup(current.value.id, { ...form })
  busy.value = false
  if (!result?.ok) {
    formError.value = result.message
    return
  }
  form.note = ''
  current.value = care.followups.find((item) => item.id === current.value.id) || null
}

watch(() => route.query.id, (id) => {
  if (!id) return
  const hit = care.followups.find((item) => item.id === id)
  if (hit) current.value = hit
}, { immediate: true })

reload()
</script>

<style lang="scss" scoped>
.board { padding: 18px; border: 1px solid $border; border-radius: 12px; background: $panel; }
.board__head { display: flex; justify-content: space-between; gap: 12px; align-items: flex-start; }
.board__kicker { margin: 0; color: $primary; font-size: 12px; font-weight: 700; letter-spacing: .08em; }
.board h2, .drawer h3 { margin: 4px 0; }
.board__filter { display: grid; gap: 4px; color: $text-2; font-size: 12px; }
.board__filter select, .form select, .form input, .form textarea { min-height: 36px; padding: 6px 8px; border: 1px solid $border; border-radius: 8px; color: $text-1; background: $panel-sub; font: inherit; }
.board__state { color: $text-2; font-size: 14px; }
.board__state button, .board__row button { border: 0; color: $primary; background: transparent; cursor: pointer; font: inherit; }
.board__table { margin-top: 8px; overflow-x: auto; }
.board__row { display: grid; grid-template-columns: 1.2fr .7fr 1.3fr .8fr .8fr auto; gap: 8px; align-items: center; min-width: 720px; padding: 10px 4px; border-bottom: 1px solid $border-soft; font-size: 13px; }
.board__row--head { color: $text-3; font-size: 12px; }
.board__row small { display: block; color: $text-3; font-size: 12px; }
.drawer { position: fixed; inset: 0; z-index: 60; display: grid; justify-content: end; background: color-mix(in srgb, $text-1 36%, transparent); }
.drawer__card { width: min(440px, 94vw); height: 100%; overflow: auto; padding: 22px 20px 32px; background: $panel; box-shadow: $shadow-xl; }
.drawer__close { float: right; width: 36px; height: 36px; border: 0; color: $text-2; background: transparent; cursor: pointer; font-size: 24px; }
.drawer__meta, .drawer__field, .drawer__note { color: $text-2; font-size: 13px; line-height: 1.6; }
.form { display: grid; gap: 10px; margin-top: 12px; }
.form label { display: grid; gap: 4px; color: $text-2; font-size: 13px; }
.form__error { margin: 0; color: var(--c-red-ink); }
.board__primary { min-height: 40px; border: 0; border-radius: 8px; color: $panel; background: $primary; cursor: pointer; font: inherit; }
.board__primary:disabled { cursor: wait; opacity: .7; }
.board__primary:focus-visible, .board__row button:focus-visible { outline: 3px solid $amber; outline-offset: 2px; }
</style>
