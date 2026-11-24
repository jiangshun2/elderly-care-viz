/**
 * ============================================================
 *  ECharts 按需引入 + 统一主题（浅色 care / 深色 care-dark）
 * ============================================================
 */
import * as echarts from 'echarts/core'
import {
  BarChart,
  LineChart,
  PieChart,
  ScatterChart,
  RadarChart,
  HeatmapChart,
  GaugeChart,
  BoxplotChart,
  FunnelChart,
  EffectScatterChart
} from 'echarts/charts'
import {
  GridComponent,
  TooltipComponent,
  LegendComponent,
  TitleComponent,
  GraphicComponent,
  VisualMapComponent,
  MarkLineComponent
} from 'echarts/components'
import { LabelLayout, UniversalTransition } from 'echarts/features'
import { CanvasRenderer } from 'echarts/renderers'

echarts.use([
  BarChart, LineChart, PieChart, ScatterChart, RadarChart, HeatmapChart, GaugeChart, BoxplotChart, FunnelChart, EffectScatterChart,
  GridComponent, TooltipComponent, LegendComponent, TitleComponent, GraphicComponent,
  VisualMapComponent, MarkLineComponent,
  LabelLayout, UniversalTransition,
  CanvasRenderer
])

/** 主题色板 —— 全站统一，浅色与深色保持一致，保证图例色点与曲线颜色对应 */
export const PALETTE = [
  '#3a6ff0', '#12b0a4', '#f2a63b', '#e5544b',
  '#7a5bf0', '#2fb6e0', '#e86fa8', '#28a86b',
  '#e07b3c', '#8b96ab'
]

export const CHART_FONT = "'PingFang SC','Microsoft YaHei',Helvetica,Arial,sans-serif"

echarts.registerTheme('care', {
  color: PALETTE,
  backgroundColor: 'transparent',
  textStyle: {
    fontFamily: CHART_FONT,
    color: '#5b6880'
  },
  title: {
    textStyle: { color: '#17223a', fontSize: 14, fontWeight: 600 },
    subtextStyle: { color: '#96a2b6', fontSize: 12 }
  },
  legend: {
    textStyle: { color: '#5b6880', fontSize: 12 },
    itemWidth: 10,
    itemHeight: 10,
    icon: 'roundRect'
  },
  tooltip: {
    backgroundColor: 'rgba(255,255,255,.97)',
    borderColor: '#e4e9f2',
    borderWidth: 1,
    padding: [9, 13],
    textStyle: { color: '#17223a', fontSize: 12, fontFamily: CHART_FONT },
    extraCssText: 'box-shadow:0 6px 20px rgba(23,34,58,.12);border-radius:8px;'
  },
  categoryAxis: {
    axisLine: { lineStyle: { color: '#e4e9f2' } },
    axisTick: { show: false },
    axisLabel: { color: '#5b6880', fontSize: 11 },
    splitLine: { show: false }
  },
  valueAxis: {
    axisLine: { show: false },
    axisTick: { show: false },
    axisLabel: { color: '#96a2b6', fontSize: 11 },
    splitLine: { lineStyle: { color: '#eef1f7', type: 'dashed' } }
  }
})

echarts.registerTheme('care-dark', {
  color: PALETTE,
  backgroundColor: 'transparent',
  textStyle: {
    fontFamily: CHART_FONT,
    color: '#b9c4d6'
  },
  title: {
    textStyle: { color: '#e9eefb', fontSize: 14, fontWeight: 600 },
    subtextStyle: { color: '#8e9ab0', fontSize: 12 }
  },
  legend: {
    textStyle: { color: '#b9c4d6', fontSize: 12 },
    itemWidth: 10,
    itemHeight: 10,
    icon: 'roundRect'
  },
  tooltip: {
    backgroundColor: 'rgba(24,32,47,.97)',
    borderColor: '#2c3648',
    borderWidth: 1,
    padding: [9, 13],
    textStyle: { color: '#e9eefb', fontSize: 12, fontFamily: CHART_FONT },
    extraCssText: 'box-shadow:0 6px 20px rgba(0,0,0,.5);border-radius:8px;'
  },
  categoryAxis: {
    axisLine: { lineStyle: { color: '#2c3648' } },
    axisTick: { show: false },
    axisLabel: { color: '#b9c4d6', fontSize: 11 },
    splitLine: { show: false }
  },
  valueAxis: {
    axisLine: { show: false },
    axisTick: { show: false },
    axisLabel: { color: '#8e9ab0', fontSize: 11 },
    splitLine: { lineStyle: { color: '#222b3b', type: 'dashed' } }
  }
})

/** 各页面 option 中直接写的浅色文字/网格色 → 深色对应值 */
const DARK_COLOR_MAP = {
  '#17223a': '#e9eefb',
  '#5b6880': '#b9c4d6',
  '#6d7a8f': '#909db4',
  '#96a2b6': '#8e9ab0',
  '#e4e9f2': '#2c3648',
  '#eef1f7': '#222b3b',
  '#c6cfdd': '#3f4a5f'
}
const WHITE = new Set(['#fff', '#ffffff'])

function mapThemeColor(value, key) {
  const lower = value.toLowerCase()
  // 白底上的扇形/热力图描边，在深色下改用面板底色，避免亮边
  if (key === 'borderColor' && WHITE.has(lower)) return '#161d2b'
  return DARK_COLOR_MAP[lower] || value
}

/**
 * 把 option 里硬编码的浅色文字与网格色替换为当前主题的颜色。
 * 传入的 option 必须是普通对象（useChart 已做纯化拷贝），会原地修改。
 */
export function adaptChartOption(option, dark) {
  if (!dark || !option || typeof option !== 'object') return option
  const walk = (value, key) => {
    if (typeof value === 'string') return mapThemeColor(value, key)
    if (Array.isArray(value)) return value.map((item) => walk(item, key))
    if (value && typeof value === 'object') {
      for (const k in value) value[k] = walk(value[k], k)
    }
    return value
  }
  return walk(option, '')
}

export { echarts }
export default echarts
