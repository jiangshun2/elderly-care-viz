<template>
  <section class="board">
    <header>
      <p class="board__kicker">家属绑定</p>
      <h2>{{ role === 'family' ? '我的老人与授权' : '绑定审核' }}</h2>
      <DataFreshness scope="授权关系" range="实时" :updated-at="care.updatedAt" @refresh="reload" />
    </header>
    <p v-if="loading" class="board__state">正在加载绑定记录…</p>

    <form v-if="role === 'family'" class="form" @submit.prevent="submit">
      <p>用老人编号申请绑定。通过后才能看到对应的健康摘要，住址和电话默认不开放。</p>
      <label>老人编号
        <input v-model="elderCode" placeholder="例如 E1002" />
      </label>
      <label>关系
        <select v-model="relation"><option>女儿</option><option>儿子</option><option>配偶</option><option>邻居</option></select>
      </label>
      <fieldset>
        <legend>希望开通的授权</legend>
        <label><input v-model="scopes" type="checkbox" value="健康摘要" /> 健康摘要</label>
        <label><input v-model="scopes" type="checkbox" value="告警通知" /> 告警通知</label>
        <label><input v-model="scopes" type="checkbox" value="服务协同" /> 服务协同</label>
      </fieldset>
      <p v-if="message" role="status">{{ message }}</p>
      <button class="board__primary" type="submit" :disabled="busy">{{ busy ? '提交中…' : '提交绑定申请' }}</button>
    </form>

    <article v-for="item in rows" :key="item.id" class="binding">
      <div>
        <b>{{ care.elderName(item.elderId) }} · {{ item.relation }}</b>
        <small>{{ item.familyName }} · 申请于 {{ item.appliedAt }}</small>
        <small>授权：{{ item.scopes.join('、') || '无' }} · 有效期 {{ item.expires || '审核后确定' }}</small>
        <small v-if="item.reviewer">审核人 {{ item.reviewer }} · {{ item.reviewedAt }}</small>
        <small v-if="item.revokeReason">原因：{{ item.revokeReason }}</small>
      </div>
      <StatusTag :label="item.status" />
      <div v-if="role === 'community' && item.status === '待审核'" class="binding__actions">
        <button type="button" @click="review(item, true)">通过</button>
        <button type="button" @click="openReject(item)">驳回</button>
      </div>
      <div v-else-if="role === 'community' && item.status === '已生效'" class="binding__actions">
        <button type="button" @click="openRevoke(item)">撤销授权</button>
      </div>
    </article>
    <p v-if="!loading && !rows.length" class="board__state">没有绑定记录。</p>

    <ConfirmAction :open="!!pending" :title="pendingMode === 'revoke' ? '撤销授权' : '驳回绑定'" message="处理后子女端会立即失去对应入口。" :busy="busy" @cancel="pending = null" @confirm="confirmPending">
      <label>原因<textarea v-model="reason" rows="3"></textarea></label>
    </ConfirmAction>
  </section>
</template>

<script setup>
import { computed, ref } from 'vue'
import ConfirmAction from '@/components/care/ConfirmAction.vue'
import DataFreshness from '@/components/care/DataFreshness.vue'
import StatusTag from '@/components/care/StatusTag.vue'
import { useCareLoopStore } from '@/stores/careLoop'

const props = defineProps({
  role: { type: String, default: 'community' }
})
const care = useCareLoopStore()
const loading = ref(true)
const busy = ref(false)
const elderCode = ref('')
const relation = ref('女儿')
const scopes = ref(['健康摘要', '告警通知', '服务协同'])
const message = ref('')
const pending = ref(null)
const pendingMode = ref('reject')
const reason = ref('')
const rows = computed(() => props.role === 'family'
  ? care.bindings.filter((item) => item.familyName === care.FAMILY_NAME)
  : care.bindings)

function reload() {
  loading.value = true
  window.setTimeout(() => { loading.value = false }, 200)
}
async function submit() {
  busy.value = true
  const result = await care.requestBinding({ elderCode: elderCode.value.trim(), relation: relation.value, scopes: scopes.value })
  busy.value = false
  message.value = result?.message || '提交失败'
  if (result?.ok) elderCode.value = ''
}
async function review(item, pass) {
  const result = await care.reviewBinding(item.id, { pass, reason: '', expires: '2027-12-31' })
  message.value = result?.message || '审核失败'
}
function openReject(item) {
  pending.value = item
  pendingMode.value = 'reject'
  reason.value = ''
}
function openRevoke(item) {
  pending.value = item
  pendingMode.value = 'revoke'
  reason.value = ''
}
async function confirmPending() {
  if (!pending.value) return
  busy.value = true
  const result = pendingMode.value === 'revoke'
    ? await care.revokeBinding(pending.value.id, reason.value)
    : await care.reviewBinding(pending.value.id, { pass: false, reason: reason.value })
  busy.value = false
  message.value = result?.message || '处理失败'
  if (result?.ok) pending.value = null
}
reload()
</script>

<style lang="scss" scoped>
.board { padding: 18px; border: 1px solid $border; border-radius: 12px; background: $panel; }
.board__kicker { margin: 0; color: $primary; font-size: 12px; font-weight: 700; }
.form, .binding { display: grid; gap: 8px; margin-top: 12px; }
.binding { grid-template-columns: minmax(0, 1fr) auto; align-items: center; padding-top: 12px; border-top: 1px solid $border-soft; }
.binding small { display: block; color: $text-3; font-size: 12px; }
.binding__actions { grid-column: 1 / -1; display: flex; gap: 8px; }
.form label, fieldset { display: grid; gap: 4px; color: $text-2; font-size: 14px; }
.form input, .form select, textarea { min-height: 40px; padding: 8px; border: 1px solid $border; border-radius: 8px; color: $text-1; background: $panel; font: inherit; }
.board__primary, .binding__actions button { min-height: 40px; padding: 0 12px; border: 1px solid $border; border-radius: 8px; background: $panel-sub; cursor: pointer; font: inherit; }
.board__primary { border-color: $primary; color: $panel; background: $primary; }
.board__state { color: $text-2; }
button:focus-visible, input:focus-visible, select:focus-visible, textarea:focus-visible { outline: 3px solid $amber; outline-offset: 2px; }
</style>
