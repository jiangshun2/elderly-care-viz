<template>
  <ol class="progress" aria-label="服务进度">
    <li v-for="(step, index) in steps" :key="step" :class="{ 'is-done': index < current, 'is-current': index === current }">
      <i>{{ index < current ? '✓' : index + 1 }}</i>
      <span>{{ step }}</span>
    </li>
  </ol>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  status: { type: String, default: '' }
})

const steps = ['提交需求', '社区评估', '派单接单', '服务中', '确认评价']

const current = computed(() => {
  const map = {
    待评估: 1,
    已驳回: 1,
    待派单: 2,
    待接单: 2,
    已接单: 2,
    服务中: 3,
    未完成: 3,
    待确认: 4,
    待评价: 4,
    投诉处理中: 4,
    已完成: 5
  }
  return map[props.status] ?? 0
})
</script>

<style lang="scss" scoped>
.progress { display: grid; grid-template-columns: repeat(5, minmax(0, 1fr)); gap: 6px; margin: 12px 0; padding: 0; list-style: none; }
.progress li { text-align: center; }
.progress i { display: grid; place-items: center; width: 28px; height: 28px; margin: 0 auto 6px; border-radius: 50%; color: $text-3; background: $border-soft; font-style: normal; font-size: 12px; }
.progress span { color: $text-3; font-size: 12px; }
.progress .is-done i, .progress .is-current i { color: $panel; background: $teal; }
.progress .is-current i { background: $primary; }
.progress .is-done span, .progress .is-current span { color: $text-1; }
@media (max-width: 720px) {
  .progress { grid-template-columns: 1fr; }
  .progress li { display: flex; align-items: center; gap: 8px; text-align: left; }
  .progress i { margin: 0; }
}
</style>
