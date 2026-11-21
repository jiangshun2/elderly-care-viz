<template>
  <div v-if="showError ? (state?.loading || state?.error || state?.lastSuccess) : state?.lastSuccess" class="panel-load-status">
    <span v-if="showError && state?.loading" class="panel-load-status__loading" role="status">正在更新此面板…</span>
    <template v-else-if="showError && state?.error">
      <span class="panel-load-status__error" role="alert">
        {{ state.error }}<template v-if="state.lastSuccess">（上次成功：{{ state.lastSuccess }}）</template>
      </span>
      <button type="button" @click="$emit('retry')">重试</button>
    </template>
    <span v-else class="panel-load-status__success">最近成功：{{ state.lastSuccess }}</span>
  </div>
</template>

<script setup>
defineProps({ state: { type: Object, default: null }, showError: { type: Boolean, default: true } })
defineEmits(['retry'])
</script>

<style lang="scss" scoped>
.panel-load-status {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  margin: 0 0 8px;
  font-size: 12px;
  color: $text-3;
}

.panel-load-status__loading { color: $text-3; }
.panel-load-status__error { color: $red; }
.panel-load-status__success { color: $text-3; }

button {
  flex: none;
  border: 0;
  border-radius: 5px;
  padding: 5px 10px;
  background: $primary;
  color: #fff;
  cursor: pointer;
}

button:focus-visible { outline: 2px solid $primary; outline-offset: 2px; }
</style>
