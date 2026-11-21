<template>
  <figure class="chart" :style="{ height: height }" :aria-busy="loading">
    <figcaption class="sr-only">{{ label }}。{{ summary }}</figcaption>
    <div ref="el" class="chart__canvas" aria-hidden="true"></div>
    <div v-if="loading" class="chart__mask" role="status" aria-label="图表加载中">
      <span class="chart__spinner"></span>
    </div>
    <div v-else-if="error && !hasData" class="chart__empty" role="alert"><span>{{ error }}</span><button type="button" @click="emit('retry')">重试</button></div>
    <div v-else-if="error" class="chart__stale" role="alert">
      <span>更新失败，展示上次结果</span>
      <button type="button" @click="emit('retry')">重试</button>
    </div>
    <div v-else-if="empty" class="chart__empty">
      <svg aria-hidden="true" viewBox="0 0 48 48" width="42" height="42" fill="none" stroke="#c6cfdd" stroke-width="2">
        <rect x="7" y="12" width="34" height="26" rx="3" />
        <path d="M14 30l7-8 6 5 4-4 5 7" stroke-linecap="round" stroke-linejoin="round" />
      </svg>
      <span>暂无数据</span>
    </div>
  </figure>
</template>

<script setup>
import { computed, inject, ref } from 'vue'
import { useChart } from '@/utils/useChart'

const props = defineProps({
  option: { type: Object, default: null },
  label: { type: String, default: '数据图表' },
  height: { type: String, default: '280px' },
  loading: { type: Boolean, default: false },
  empty: { type: Boolean, default: false },
  error: { type: String, default: '' }
})
const emit = defineEmits(['retry'])
const panelTitle = inject('panelTitle', ref(''))

const el = ref(null)
useChart(el, () => props.option)
const label = computed(() => props.label === '数据图表' ? panelTitle.value || props.label : props.label)
// 有历史数据时刷新失败不清空图表，只叠加提示，避免整块面板变白
const hasData = computed(() => (props.option?.series || []).some((s) => (s.data || []).length > 0))
const summary = computed(() => {
  const series = props.option?.series || []
  return series.map((item) => {
    if (item.type === 'heatmap') {
      const x = props.option?.xAxis?.data || []
      const y = props.option?.yAxis?.data || []
      const points = (item.data || []).slice(0, 20).map((point) => {
        const [xIndex, yIndex, value] = Array.isArray(point) ? point : (point.value || [])
        return `${y[yIndex] ?? `第${Number(yIndex) + 1}天`} ${x[xIndex] ?? `第${Number(xIndex) + 1}时段`}：${value ?? '无数据'}`
      }).join('；')
      return `时段服务量：${points}`
    }
    const points = (item.data || []).slice(0, 20).map((point, index) => {
      const value = typeof point === 'object' ? point.value : point
      const name = typeof point === 'object'
        ? (point.name ?? props.option?.yAxis?.data?.[index] ?? props.option?.xAxis?.data?.[index] ?? index + 1)
        : (props.option?.xAxis?.data?.[index] ?? props.option?.yAxis?.data?.[index] ?? index + 1)
      return `${name}：${Array.isArray(value) ? value.join('，') : value}`
    }).join('；')
    return `${item.name || item.type}：${points}`
  }).filter(Boolean).join('。') || props.option?.title?.text || '暂无可读数据'
})
</script>

<style lang="scss" scoped>
.chart {
  position: relative;
  width: 100%;
}
.sr-only { position: absolute; width: 1px; height: 1px; padding: 0; margin: -1px; overflow: hidden; clip: rect(0, 0, 0, 0); white-space: nowrap; border: 0; }

.chart__canvas {
  width: 100%;
  height: 100%;
}

.chart__mask {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255, 255, 255, .55);
}

.chart__spinner {
  width: 26px;
  height: 26px;
  border-radius: 50%;
  border: 2.5px solid $border;
  border-top-color: $primary;
  @media (prefers-reduced-motion: no-preference) { animation: chart-spin .8s linear infinite; }
}

@keyframes chart-spin {
  to { transform: rotate(360deg); }
}

.chart__empty {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  font-size: 12px;
  color: $text-3;
}

.chart__stale {
  position: absolute;
  right: 6px;
  bottom: 6px;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 4px 8px;
  border: 1px solid rgba(229, 84, 75, .35);
  border-radius: 6px;
  background: rgba(255, 255, 255, .94);
  font-size: 12px;
  color: $red;
}

.chart__stale button {
  border: 0;
  border-radius: 4px;
  padding: 2px 8px;
  background: $primary;
  color: #fff;
  cursor: pointer;
}

.chart__stale button:focus-visible { outline: 2px solid $primary; outline-offset: 2px; }
</style>
