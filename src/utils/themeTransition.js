import { setTheme, theme } from '@/composables/useTheme'

/**
 * 主题切换的整屏圆形扩散过渡
 *
 * 方案：把当前页面「复制」成一份真实 DOM 克隆层（主题变量改为目标主题），
 * 覆盖在原页面上方，再用 clip-path: circle() 从点击点向外裁切。
 * - 上层是完整的新主题 DOM，不是截图、也不是缩放/位移，扫过时图形不变形；
 * - 下层原页面保持不动，过渡结束后克隆层被移除，不会常驻双层。
 */
const DURATION = 560
const EASING = 'cubic-bezier(.4, 0, .2, 1)'
const FALLBACK_DELAY = DURATION + 180

let running = false

function prefersReducedMotion() {
  return typeof window.matchMedia === 'function'
    && window.matchMedia('(prefers-reduced-motion: reduce)').matches
}

function supportsClipPath() {
  return typeof CSS !== 'undefined'
    && typeof CSS.supports === 'function'
    && CSS.supports('clip-path', 'circle(1px at 1px 1px)')
}

/** 点击点；键盘触发时 clientX/Y 为 0，退回到按钮中心 */
function resolveOrigin(event) {
  if (event && typeof event.clientX === 'number' && (event.clientX || event.clientY)) {
    return { x: event.clientX, y: event.clientY }
  }
  const el = event && event.currentTarget
  if (el && typeof el.getBoundingClientRect === 'function') {
    const rect = el.getBoundingClientRect()
    return { x: rect.left + rect.width / 2, y: rect.top + rect.height / 2 }
  }
  return { x: window.innerWidth / 2, y: window.innerHeight / 2 }
}

/** 圆的最大半径 = 点击点到视口最远角落的距离（按当前视口实时计算） */
function radiusAt(x, y) {
  const w = window.innerWidth
  const h = window.innerHeight
  const dx = Math.max(x, w - x)
  const dy = Math.max(y, h - y)
  return Math.ceil(Math.hypot(dx, dy)) + 2
}

/** 复制滚动位置、表单值与画布位图，避免过渡期间内容跳动或图表空白 */
function syncNode(source, target) {
  if (source.nodeType === 1 && target.nodeType === 1) {
    const tag = source.tagName
    if (tag === 'INPUT' || tag === 'TEXTAREA') {
      try {
        target.value = source.value
        target.checked = source.checked
      } catch {
        /* 忽略只读控件 */
      }
    }
    if (source.scrollTop || source.scrollLeft) {
      target.scrollTop = source.scrollTop
      target.scrollLeft = source.scrollLeft
    }
  }
  const a = source.childNodes
  const b = target.childNodes
  const count = Math.min(a.length, b.length)
  for (let i = 0; i < count; i += 1) syncNode(a[i], b[i])
}

function copyCanvases(source, target) {
  const from = source.querySelectorAll('canvas')
  const to = target.querySelectorAll('canvas')
  const count = Math.min(from.length, to.length)
  for (let i = 0; i < count; i += 1) {
    try {
      to[i].width = from[i].width
      to[i].height = from[i].height
      to[i].getContext('2d').drawImage(from[i], 0, 0)
    } catch {
      /* 单个画布复制失败不影响整体过渡 */
    }
  }
}

function createRevealLayer(nextTheme) {
  const app = document.getElementById('app')
  if (!app) return null

  const layer = document.createElement('div')
  layer.className = 'theme-reveal'
  layer.dataset.theme = nextTheme
  layer.setAttribute('aria-hidden', 'true')

  const clone = app.cloneNode(true)
  // 克隆层只是视觉副本：禁止聚焦，屏幕阅读器也跳过
  if ('inert' in clone) clone.inert = true
  layer.appendChild(clone)
  return { layer, clone }
}

/**
 * 切换主题并播放圆形扩散过渡
 * @param {MouseEvent} [event] 触发切换的点击事件，用于取扩散圆心
 */
export function toggleThemeWithReveal(event) {
  if (running) return
  const next = theme.value === 'dark' ? 'light' : 'dark'
  const { x, y } = resolveOrigin(event)

  if (prefersReducedMotion() || !supportsClipPath()) {
    setTheme(next)
    return
  }

  const built = createRevealLayer(next)
  if (!built) {
    setTheme(next)
    return
  }

  const { layer, clone } = built
  running = true
  layer.style.clipPath = `circle(0px at ${x}px ${y}px)`
  document.body.appendChild(layer)

  // 必须等克隆层进入文档后，滚动位置与画布拷贝才会生效
  syncNode(document.getElementById('app'), clone)
  copyCanvases(document.getElementById('app'), clone)

  let finished = false
  let fallbackTimer = 0

  function onResize() {
    // 过渡中改变窗口尺寸：按新视口重算半径，仍能完整覆盖
    layer.style.clipPath = `circle(${radiusAt(x, y)}px at ${x}px ${y}px)`
  }

  function finish() {
    if (finished) return
    finished = true
    window.removeEventListener('resize', onResize)
    clearTimeout(fallbackTimer)
    // 先切真实页面，再等一帧让它以新主题完成绘制，最后移除克隆层
    setTheme(next)
    requestAnimationFrame(() => {
      layer.remove()
      running = false
    })
  }

  layer.addEventListener('transitionend', (e) => {
    if (e.propertyName === 'clip-path') finish()
  })
  window.addEventListener('resize', onResize)
  fallbackTimer = setTimeout(finish, FALLBACK_DELAY)

  // 两帧后再开始动画，确保浏览器先以半径 0 完成一次布局
  requestAnimationFrame(() => {
    requestAnimationFrame(() => {
      if (finished) return
      layer.style.transition = `clip-path ${DURATION}ms ${EASING}`
      layer.style.clipPath = `circle(${radiusAt(x, y)}px at ${x}px ${y}px)`
    })
  })
}
