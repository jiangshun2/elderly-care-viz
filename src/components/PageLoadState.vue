<template>
  <div v-if="loading" class="load-state" role="status" aria-live="polite">正在更新数据…</div>
  <div v-else-if="error" class="load-state load-state--error" role="alert">
    <span>{{ error }}</span>
    <button type="button" @click="$emit('retry')">重试</button>
  </div>
</template>

<script setup>
defineProps({ loading: Boolean, error: { type: String, default: '' } })
defineEmits(['retry'])
</script>

<style lang="scss" scoped>
.load-state { display: flex; align-items: center; justify-content: center; gap: 12px; margin: 0 0 12px; padding: 10px 14px; border: 1px solid $border; border-radius: $radius; background: $panel; color: $text-2; }
.load-state--error { justify-content: space-between; border-color: rgba(229,84,75,.35); color: $red; }
button { border: 0; border-radius: 6px; padding: 6px 12px; background: $primary; color: #fff; cursor: pointer; }
</style>
