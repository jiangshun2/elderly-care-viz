<template>
  <button
    type="button"
    class="theme-toggle"
    :class="{ 'is-dragging': dragging }"
    :style="positionStyle"
    :aria-label="label"
    :title="label"
    :aria-pressed="isDark"
    @pointerdown="onPointerDown"
    @pointermove="onPointerMove"
    @pointerup="onPointerUp"
    @pointercancel="onPointerUp"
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
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useTheme } from '@/composables/useTheme'
import { toggleThemeWithReveal } from '@/utils/themeTransition'

const { isDark } = useTheme()
const label = computed(() => (isDark.value ? '切换到白天模式' : '切换到黑夜模式'))
const position = ref({ x: null, y: null })
const dragging = ref(false)
const dragMoved = ref(false)
const dragStart = ref({ x: 0, y: 0, left: 0, top: 0 })

const positionStyle = computed(() => {
  if (position.value.x === null || position.value.y === null) return {}
  return { left: `${position.value.x}px`, top: `${position.value.y}px`, right: 'auto', bottom: 'auto' }
})

function clampPosition(left, top) {
  const size = window.innerWidth <= 600 ? 38 : 42
  return {
    x: Math.min(Math.max(8, left), Math.max(8, window.innerWidth - size - 8)),
    y: Math.min(Math.max(8, top), Math.max(8, window.innerHeight - size - 8))
  }
}

function onPointerDown(event) {
  if (event.pointerType === 'mouse' && event.button !== 0) return
  const rect = event.currentTarget.getBoundingClientRect()
  if (position.value.x === null) position.value = { x: rect.left, y: rect.top }
  dragStart.value = { x: event.clientX, y: event.clientY, left: rect.left, top: rect.top }
  dragging.value = true
  dragMoved.value = false
  event.currentTarget.setPointerCapture?.(event.pointerId)
}

function onPointerMove(event) {
  if (!dragging.value) return
  const dx = event.clientX - dragStart.value.x
  const dy = event.clientY - dragStart.value.y
  if (Math.abs(dx) > 4 || Math.abs(dy) > 4) dragMoved.value = true
  position.value = clampPosition(dragStart.value.left + dx, dragStart.value.top + dy)
}

function onPointerUp(event) {
  if (!dragging.value) return
  dragging.value = false
  event.currentTarget.releasePointerCapture?.(event.pointerId)
  if (dragMoved.value) localStorage.setItem('THEME_TOGGLE_POSITION', JSON.stringify(position.value))
}

function restorePosition() {
  try {
    const saved = JSON.parse(localStorage.getItem('THEME_TOGGLE_POSITION') || 'null')
    if (saved && Number.isFinite(saved.x) && Number.isFinite(saved.y)) position.value = clampPosition(saved.x, saved.y)
  } catch { /* ignore invalid local preference */ }
}

function onClick(event) {
  if (dragMoved.value) {
    dragMoved.value = false
    event.preventDefault()
    return
  }
  toggleThemeWithReveal(event)
}

onMounted(() => {
  restorePosition()
  window.addEventListener('resize', restorePosition)
})

onBeforeUnmount(() => window.removeEventListener('resize', restorePosition))
</script>

<style lang="scss" scoped>
.theme-toggle {
  position: fixed;
  right: 20px;
  bottom: 78px;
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
  cursor: grab;
  touch-action: none;
  user-select: none;
  transition: color .18s ease, background .18s ease, border-color .18s ease, transform .18s ease;

  &:hover {
    color: $primary;
    border-color: rgba(58, 111, 240, .45);
    transform: translateY(-1px);
  }

  &:active {
    transform: translateY(0);
  }

  &.is-dragging {
    cursor: grabbing;
    transform: scale(1.04);
  }
}

@media (max-width: 600px) {
  .theme-toggle {
    right: 14px;
    bottom: 68px;
    width: 38px;
    height: 38px;
  }
}
</style>
