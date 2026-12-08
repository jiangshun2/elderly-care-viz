<template>
  <span class="scope-badge"><AppIcon name="shield" :size="13" />{{ text }}</span>
</template>

<script setup>
import AppIcon from '@/components/AppIcon.vue'

defineProps({
  text: { type: String, required: true }
})
</script>

<style lang="scss" scoped>
.scope-badge {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 8px;
  border-radius: 8px;
  color: $teal;
  background: color-mix(in srgb, $teal 10%, transparent);
  font-size: 12px;
}
</style>
