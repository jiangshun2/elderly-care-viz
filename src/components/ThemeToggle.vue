<template>
  <button
    type="button"
    class="theme-toggle"
    :aria-label="label"
    :title="label"
    :aria-pressed="isDark"
    @click="onClick"
  >
    <svg v-if="isDark" viewBox="0 0 24 24" width="20" height="20" fill="none"
      stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
      <circle cx="12" cy="12" r="4.2" />
      <path d="M12 2.6v2.2M12 19.2v2.2M2.6 12h2.2M19.2 12h2.2M5.4 5.4l1.6 1.6M17 17l1.6 1.6M18.6 5.4L17 7M7 17l-1.6 1.6" />
    </svg>
    <svg v-else viewBox="0 0 24 24" width="20" height="20" fill="none"
      stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
      <path d="M20.5 14.2A8.6 8.6 0 019.8 3.5 8.6 8.6 0 1020.5 14.2z" />
    </svg>
  </button>
</template>

<script setup>
import { computed } from 'vue'
import { useTheme } from '@/composables/useTheme'
import { toggleThemeWithReveal } from '@/utils/themeTransition'

const { isDark } = useTheme()
const label = computed(() => (isDark.value ? '切换到白天模式' : '切换到黑夜模式'))

function onClick(event) {
  toggleThemeWithReveal(event)
}
</script>

<style lang="scss" scoped>
.theme-toggle {
  position: fixed;
  right: 20px;
  bottom: 20px;
  z-index: 3000;
  width: 42px;
  height: 42px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 0;
  border: 1px solid $border;
  border-radius: 50%;
  background: $panel;
  color: $text-2;
  box-shadow: $shadow-md;
  cursor: pointer;
  transition: color .18s ease, background .18s ease, border-color .18s ease, transform .18s ease;

  &:hover {
    color: $primary;
    border-color: rgba(58, 111, 240, .45);
    transform: translateY(-1px);
  }

  &:active {
    transform: translateY(0);
  }
}

@media (max-width: 600px) {
  .theme-toggle {
    right: 14px;
    bottom: 14px;
    width: 38px;
    height: 38px;
  }
}
</style>
