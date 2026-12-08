<template>
  <p class="freshness">
    <i aria-hidden="true"></i>
    <span>模拟数据 · {{ scope }} · {{ range }}</span>
    <span>更新于 {{ updatedAt || '刚刚' }}</span>
    <button type="button" @click="$emit('refresh')">刷新</button>
  </p>
</template>

<script setup>
defineProps({
  scope: { type: String, default: '西湖社区' },
  range: { type: String, default: '近 30 天' },
  updatedAt: { type: String, default: '' }
})
defineEmits(['refresh'])
</script>

<style lang="scss" scoped>
.freshness { display: flex; flex-wrap: wrap; align-items: center; gap: 8px; margin: 0 0 12px; color: $text-3; font-size: 12px; }
.freshness i { width: 7px; height: 7px; border-radius: 50%; background: $amber; }
.freshness button { border: 0; color: $primary; background: transparent; cursor: pointer; font: inherit; font-size: 12px; }
</style>
