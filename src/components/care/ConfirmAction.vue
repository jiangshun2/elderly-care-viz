<template>
  <div v-if="open" class="confirm-mask" role="dialog" aria-modal="true" :aria-labelledby="titleId">
    <div class="confirm-card">
      <h3 :id="titleId">{{ title }}</h3>
      <p>{{ message }}</p>
      <slot />
      <div class="confirm-actions">
        <button type="button" class="confirm-btn" @click="$emit('cancel')">{{ cancelText }}</button>
        <button type="button" class="confirm-btn confirm-btn--primary" :disabled="busy" @click="$emit('confirm')">
          {{ busy ? '提交中…' : confirmText }}
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
defineProps({
  open: { type: Boolean, default: false },
  title: { type: String, default: '请确认' },
  message: { type: String, default: '' },
  confirmText: { type: String, default: '确认' },
  cancelText: { type: String, default: '取消' },
  busy: { type: Boolean, default: false },
  titleId: { type: String, default: 'confirm-action-title' }
})
defineEmits(['confirm', 'cancel'])
</script>

<style lang="scss" scoped>
.confirm-mask { position: fixed; inset: 0; z-index: 80; display: grid; place-items: center; padding: 16px; background: color-mix(in srgb, $text-1 46%, transparent); }
.confirm-card { width: min(100%, 440px); padding: 22px; border-radius: 12px; background: $panel; box-shadow: $shadow-xl; }
.confirm-card h3 { margin: 0 0 8px; font-size: 18px; }
.confirm-card p { margin: 0 0 12px; color: $text-2; font-size: 14px; line-height: 1.6; }
.confirm-actions { display: flex; justify-content: flex-end; gap: 8px; margin-top: 16px; }
.confirm-btn { min-height: 40px; padding: 0 14px; border: 1px solid $border; border-radius: 8px; color: $text-2; background: $panel; cursor: pointer; font: inherit; }
.confirm-btn--primary { border-color: $primary; color: $panel; background: $primary; }
.confirm-btn:disabled { cursor: wait; opacity: .65; }
.confirm-btn:focus-visible { outline: 3px solid $amber; outline-offset: 2px; }
</style>
