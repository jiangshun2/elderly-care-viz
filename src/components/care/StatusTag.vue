<template>
  <!-- 颜色只作辅助，文字和图标同时出现，避免只靠红绿区分状态。 -->
  <span class="status-tag" :class="`status-tag--${tone}`">
    <AppIcon :name="icon" :size="12" />
    <span>{{ label }}</span>
  </span>
</template>

<script setup>
import { computed } from 'vue'
import AppIcon from '@/components/AppIcon.vue'
import { statusTone } from '@/stores/careLoop'

const props = defineProps({
  label: { type: String, required: true }
})

const tone = computed(() => statusTone(props.label))
const icon = computed(() => {
  if (tone.value === 'ok') return 'check'
  if (tone.value === 'danger') return 'alert'
  if (tone.value === 'warn') return 'alert'
  if (tone.value === 'progress') return 'clock'
  if (tone.value === 'pending') return 'bell'
  return 'file'
})
</script>

<style lang="scss" scoped>
.status-tag {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  width: fit-content;
  padding: 3px 8px;
  border-radius: 4px;
  font-size: 12px;
  line-height: 1.4;
  white-space: nowrap;
}
.status-tag--ok { color: var(--c-green-ink); background: color-mix(in srgb, $green 12%, transparent); }
.status-tag--progress { color: var(--c-primary-dark, $primary); background: $primary-soft; }
.status-tag--pending { color: var(--c-amber-ink); background: color-mix(in srgb, $amber 16%, transparent); }
.status-tag--warn { color: var(--c-amber-ink); background: color-mix(in srgb, $amber 16%, transparent); }
.status-tag--danger { color: var(--c-red-ink); background: color-mix(in srgb, $red 12%, transparent); }
.status-tag--closed { color: $text-3; background: color-mix(in srgb, $text-3 14%, transparent); }
</style>
