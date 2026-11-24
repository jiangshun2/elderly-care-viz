import { computed, ref } from 'vue'

/**
 * 全局配色主题（light / dark）
 *
 * 首屏主题由 index.html 的内联脚本提前写入 <html data-theme>，
 * 这里只负责读取当前值、切换并持久化，避免首屏先浅后深的闪烁。
 */
const STORAGE_KEY = 'care-color-theme'
const VALID = ['light', 'dark']

function readInitialTheme() {
  if (typeof document === 'undefined') return 'light'
  const attr = document.documentElement.getAttribute('data-theme')
  return attr === 'dark' ? 'dark' : 'light'
}

export const theme = ref(readInitialTheme())

function applyToDocument(next) {
  const root = document.documentElement
  root.setAttribute('data-theme', next)
  root.style.colorScheme = next
}

/** 启动时对齐一次（内联脚本被禁用时也能兜底） */
export function initTheme() {
  applyToDocument(theme.value)
}

export function setTheme(next) {
  if (!VALID.includes(next)) return
  theme.value = next
  applyToDocument(next)
  try {
    localStorage.setItem(STORAGE_KEY, next)
  } catch {
    /* 隐私模式或存储被禁用时忽略 */
  }
}

export function useTheme() {
  return {
    theme: computed(() => theme.value),
    isDark: computed(() => theme.value === 'dark'),
    setTheme
  }
}
