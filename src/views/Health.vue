<template>
  <div class="page">
    <div class="page-actions">
      <ExportButton type="health" fields="核心指标/异常率趋势/慢病构成/年龄段画像/社区对比/异常明细" />
      <ImportButton :types="['health-vitals', 'health-chronic']" @imported="loadData" />
    </div>
    <PanelLoadStatus :state="panels.summary" @retry="loadPanel('summary')" />
    <!-- ===== 指标卡 ===== -->
    <section class="grid-12">
      <div class="col-3" v-for="k in cards" :key="k.label">
        <StatCard :label="k.label" :value="k.value" :unit="k.unit" :icon="k.icon" :tone="k.tone" :tip-text="k.tip">
          <template #foot>
            <span :style="{ color: k.footColor }">{{ k.foot }}</span>
          </template>
        </StatCard>
      </div>
    </section>

    <!-- ===== 趋势 + 慢病构成 ===== -->
    <section class="grid-12">
      <div class="col-8">
        <PanelBox title="六大健康指标异常率趋势" :sub="`近 ${store.days} 天`">
          <template #extra>
            <el-radio-group v-model="trendMode" size="small">
              <el-radio-button label="rate">异常率</el-radio-button>
              <el-radio-button label="count">异常人数</el-radio-button>
            </el-radio-group>
          </template>
          <PanelLoadStatus :state="panels.trend" :show-error="false" />
          <ChartBox :option="trendOption" height="310px" :loading="panels.trend?.loading" :error="panels.trend?.error" @retry="loadPanel('trend')" />
        </PanelBox>
      </div>
      <div class="col-4">
        <PanelBox title="慢病患病构成" :sub="`合并两种及以上慢病 ${chronic.multiChronic || 0} 人`">
          <PanelLoadStatus :state="panels.chronic" :show-error="false" />
          <ChartBox :option="chronicOption" height="310px" :loading="panels.chronic?.loading" :error="panels.chronic?.error" @retry="loadPanel('chronic')" />
        </PanelBox>
      </div>
    </section>

    <!-- ===== 年龄画像 / 雷达 / 社区排行 ===== -->
    <section class="grid-12">
      <div class="col-4">
        <PanelBox title="各年龄段健康画像" sub="人数与异常率">
          <PanelLoadStatus :state="panels.age" :show-error="false" />
          <ChartBox :option="ageOption" height="300px" :loading="panels.age?.loading" :error="panels.age?.error" @retry="loadPanel('age')" />
        </PanelBox>
      </div>
      <div class="col-4">
        <PanelBox title="年龄段健康维度雷达" sub="归一化对比">
          <PanelLoadStatus :state="panels.age" :show-error="false" />
          <ChartBox :option="radarOption" height="300px" :loading="panels.age?.loading" :error="panels.age?.error" @retry="loadPanel('age')" />
        </PanelBox>
      </div>
      <div class="col-4">
        <PanelBox title="各社区指标异常率排行" sub="按风险高低排序">
          <PanelLoadStatus :state="panels.compare" :show-error="false" />
          <ChartBox :option="communityOption" height="300px" :loading="panels.compare?.loading" :error="panels.compare?.error" @retry="loadPanel('compare')" />
        </PanelBox>
      </div>
    </section>

    <!-- ===== 社区对比散点 + 明细 ===== -->
    <section class="grid-12">
      <div class="col-5">
        <PanelBox title="社区健康负担 vs 干预覆盖" sub="气泡大小=高危人数">
          <PanelLoadStatus :state="panels.compare" :show-error="false" />
          <ChartBox :option="scatterOption" height="320px" :loading="panels.compare?.loading" :error="panels.compare?.error" @retry="loadPanel('compare')" />
        </PanelBox>
      </div>
      <div class="col-7">
        <PanelBox title="异常指标明细" sub="实时监测告警" flush>
          <PanelLoadStatus :state="panels.abnormal" @retry="loadPanel('abnormal')" />
          <template #extra>
            <el-input
              v-model="keyword"
              size="small"
              placeholder="搜索姓名 / 社区"
              clearable
              style="width: 190px"
            />
          </template>
          <el-table :data="filteredAbnormal" size="small" height="330" class="abnormal-table">
            <el-table-column prop="name" label="姓名" width="92" />
            <el-table-column prop="age" label="年龄" width="62" />
            <el-table-column prop="community" label="社区" width="96" />
            <el-table-column prop="indicator" label="异常指标" width="104" />
            <el-table-column prop="value" label="测量值" width="84" />
            <el-table-column label="程度" width="76">
              <template #default="{ row }">
                <span class="level" :style="{ background: row.levelColor + '1a', color: row.levelColor }">
                  {{ row.level }}
                </span>
              </template>
            </el-table-column>
            <el-table-column prop="device" label="采集设备" width="106" />
            <el-table-column prop="time" label="触发时间" min-width="132" />
            <el-table-column prop="followupStatus" label="随访状态" width="118" />
            <el-table-column label="操作" width="140" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="openFollowup(row)">处理</el-button>
                <el-button link @click="showFollowupHistory(row)">记录</el-button>
              </template>
            </el-table-column>
                      <template #empty>
              <EmptyArt :webp="healthCareWebp" :png="healthCarePng" description="当前范围内暂无异常指标记录" />
            </template>
</el-table>
        </PanelBox>
      </div>
    </section>
    <el-dialog v-model="followupDialog" title="健康异常随访" width="520px">
      <div v-if="activeAbnormal" class="followup-context">{{ activeAbnormal.name }} · {{ activeAbnormal.indicator }} {{ activeAbnormal.value }} · 当前状态：{{ activeAbnormal.followupStatus }}</div>
      <el-form label-width="100px">
        <el-form-item label="处理动作"><el-select v-model="followupForm.action" placeholder="选择当前可执行动作" style="width:100%"><el-option v-for="item in availableActions" :key="item.value" :label="item.label" :value="item.value" /></el-select></el-form-item>
        <el-form-item v-if="followupForm.action === 'CONTACT'" label="联系对象"><el-select v-model="followupForm.contactTarget" style="width:100%"><el-option v-for="item in ['本人','家属','监护人','其他']" :key="item" :label="item" :value="item" /></el-select></el-form-item>
        <el-form-item v-if="followupForm.action === 'REFER'" label="转介去向"><el-input v-model="followupForm.referralTo" placeholder="如社区卫生服务中心" /></el-form-item>
        <el-form-item v-if="followupForm.action === 'OBSERVE'" label="下次随访"><el-date-picker v-model="followupForm.nextFollowupDate" type="date" value-format="YYYY-MM-DD" :disabled-date="(d) => d < new Date(new Date().setHours(0,0,0,0))" style="width:100%" /></el-form-item>
        <el-form-item label="处理说明"><el-input v-model="followupForm.note" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="记录核实结果、联系情况或后续安排（4–500字）" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="followupDialog = false">取消</el-button><el-button type="primary" :disabled="!followupForm.action" @click="submitFollowup">提交</el-button></template>
    </el-dialog>
    <el-drawer v-model="historyVisible" title="随访处理记录" size="460px"><el-empty v-if="!followupHistory.length" description="暂无操作记录"/><el-timeline v-else><el-timeline-item v-for="(item,index) in followupHistory" :key="index" :timestamp="item.time"><strong>{{ item.fromStatus }} → {{ item.toStatus }}</strong><p>{{ item.note }}</p><small>{{ item.actor }}<span v-if="item.contactTarget"> · 联系{{ item.contactTarget }}</span><span v-if="item.referralTo"> · 转介至{{ item.referralTo }}</span><span v-if="item.nextFollowupDate"> · 下次随访 {{ item.nextFollowupDate }}</span></small></el-timeline-item></el-timeline></el-drawer>
  </div>
</template>

<script setup>
import EmptyArt from '@/components/EmptyArt.vue'
import ExportButton from '@/components/ExportButton.vue'
import ImportButton from '@/components/ImportButton.vue'
import healthCareWebp from '@/assets/illustrations/health-care.webp'
import healthCarePng from '@/assets/illustrations/health-care.png'
import { ref, computed, onMounted, watch } from 'vue'
import { ElMessage } from 'element-plus'
import StatCard from '@/components/StatCard.vue'
import PanelBox from '@/components/PanelBox.vue'
import ChartBox from '@/components/ChartBox.vue'
import PanelLoadStatus from '@/components/PanelLoadStatus.vue'
import { usePanelLoads } from '@/composables/usePanelLoads'
import {
  getHealthSummary,
  getIndicatorTrend,
  getAgeProfile,
  getChronicDisease,
  getCommunityCompare,
  getAbnormalList, applyAbnormalFollowup, getAbnormalFollowupHistory
} from '@/api/modules/health'
import { useAppStore } from '@/stores/app'
import { grad, hexToRgba, grid, tip, donutBase, centerTitle } from '@/utils/chartOptions'

const store = useAppStore()
const { panels, run: runPanel } = usePanelLoads()

const summary = ref({})
const trend = ref({})
const age = ref({})
const chronic = ref({})
const compare = ref({})
const abnormal = ref({ total: 0, list: [] })

const trendMode = ref('rate')
const keyword = ref('')
const followupDialog = ref(false)
const historyVisible = ref(false)
const activeAbnormal = ref(null)
const followupHistory = ref([])
const followupForm = ref({ action: '', note: '', contactTarget: '', referralTo: '', nextFollowupDate: '' })
const actionLabels = { VERIFY: '完成核实', CONTACT: '记录联系', START: '开始随访', REFER: '转介处理', OBSERVE: '持续观察', RESOLVE: '标记已处理', FALSE_ALERT: '标记误报', DUPLICATE: '标记重复' }
const availableActions = computed(() => {
  const s = activeAbnormal.value?.followupStatus
  const states = { '待核实':['VERIFY','FALSE_ALERT','DUPLICATE'], '待联系':['CONTACT','FALSE_ALERT','DUPLICATE'], '已联系待随访':['START'], '随访中':['REFER','OBSERVE','RESOLVE'], '已转介':['RESOLVE'], '持续观察':['RESOLVE'] }
  return (states[s] || []).map((value) => ({ value, label: actionLabels[value] }))
})

function openFollowup(row) {
  activeAbnormal.value = row
  followupForm.value = { action: '', note: '', contactTarget: '', referralTo: '', nextFollowupDate: '' }
  followupDialog.value = true
}
async function submitFollowup() {
  try {
    await applyAbnormalFollowup(activeAbnormal.value.abnormalId, followupForm.value)
    ElMessage.success('随访记录已保存')
    followupDialog.value = false
    await loadPanel('abnormal')
  } catch (error) { ElMessage.error(error?.response?.data?.message || error?.message || '保存失败，请重试') }
}
async function showFollowupHistory(row) {
  activeAbnormal.value = row
  historyVisible.value = true
  try { followupHistory.value = await getAbnormalFollowupHistory(row.abnormalId) }
  catch (error) { followupHistory.value = []; ElMessage.error(error?.response?.data?.message || '读取随访记录失败，请重试') }
}

const panelLoaders = {
  summary: () => [getHealthSummary(), (value) => { summary.value = value }],
  trend: () => [getIndicatorTrend({ days: store.days }), (value) => { trend.value = value }],
  age: () => [getAgeProfile(), (value) => { age.value = value }],
  chronic: () => [getChronicDisease(), (value) => { chronic.value = value }],
  compare: () => [getCommunityCompare(), (value) => { compare.value = value }],
  abnormal: () => [getAbnormalList({ size: 60 }), (value) => { abnormal.value = value }]
}

function loadPanel(key) {
  const [request, apply] = panelLoaders[key]()
  return runPanel(key, () => request, apply)
}

function loadData() {
  return Promise.all(Object.keys(panelLoaders).map(loadPanel))
}

onMounted(loadData)
watch(() => store.refreshKey, loadData)
watch(() => store.days, () => loadPanel('trend'))

/* ---------- 指标卡 ---------- */
/** 占比计算，统一保留一位小数，避免脚注写死数字 */
const rate = (part, total) => (total ? Math.round((part / total) * 1000) / 10 : 0)

const cards = computed(() => {
  const s = summary.value
  if (!s.totalElders) return []
  return [
    { label: '健康档案建档', value: s.monitored, unit: '人', icon: 'user', tone: 'primary', tip: '建档并纳入持续监测的人数', foot: `监测覆盖率 ${rate(s.monitored, s.totalElders)}%`, footColor: '#28a86b' },
    { label: '指标异常人群', value: s.abnormalPeople, unit: '人', icon: 'heart', tone: 'amber', tip: '任一指标超出正常区间', foot: `占在册老人 ${rate(s.abnormalPeople, s.totalElders)}%`, footColor: '#f2a63b' },
    { label: '控制不佳人群', value: s.uncontrolled, unit: '人', icon: 'alert', tone: 'red', tip: '收缩压 ≥ 160 或血糖 ≥ 9.0', foot: '建议优先随访', footColor: '#e5544b' },
    { label: '慢病规范管理', value: chronic.value.managed || 0, unit: '人', icon: 'service', tone: 'teal', tip: '近 90 天有监测记录的慢病老人', foot: `占慢病标签 ${rate(chronic.value.managed, chronic.value.total)}%`, footColor: '#12b0a4' }
  ]
})

/* ---------- 异常率趋势 ---------- */
const trendOption = computed(() => {
  const t = trend.value
  if (!t.dates) return null
  const isRate = trendMode.value === 'rate'
  return {
    tooltip: tip({ trigger: 'axis', axisPointer: { type: 'line' } }),
    legend: {
      top: 0,
      right: 0,
      itemGap: 14,
      textStyle: { fontSize: 11.5 },
      icon: 'roundRect',
      itemWidth: 12,
      itemHeight: 6
    },
    grid: grid({ top: 40, right: 12, bottom: 2, left: 4 }),
    xAxis: {
      type: 'category',
      data: t.dates,
      boundaryGap: false,
      axisLabel: { color: '#96a2b6', fontSize: 11, interval: Math.ceil(t.dates.length / 12) },
      axisLine: { lineStyle: { color: '#e4e9f2' } }
    },
    yAxis: {
      type: 'value',
      name: isRate ? '异常率 %' : '人数',
      nameTextStyle: { color: '#96a2b6', fontSize: 11 },
      axisLabel: { color: '#96a2b6', fontSize: 10.5 }
    },
    series: t.series.map((s, i) => ({
      name: s.name,
      type: 'line',
      smooth: true,
      symbol: 'none',
      data: isRate ? s.data : s.data.map((v) => Math.round((v / 100) * (summary.value.totalElders || 3800))),
      lineStyle: { width: 2.2, color: s.color },
      itemStyle: { color: s.color },
      areaStyle: i === 0 ? { color: grad(s.color, .18, .01) } : undefined
    }))
  }
})

/* ---------- 慢病构成 ---------- */
const chronicOption = computed(() => {
  const list = chronic.value.list || []
  if (!list.length) return null
  return {
    ...donutBase(['50%', '47%']),
    ...centerTitle(chronic.value.total, '慢病患病人次', { top: '36%', size: 22 }),
    series: [
      {
        ...donutBase()['series'][0],
        center: ['50%', '47%'],
        radius: ['48%', '70%'],
        data: list.map((i) => ({ name: i.name, value: i.value, itemStyle: { color: i.color } }))
      }
    ],
    legend: {
      bottom: 0,
      left: 'center',
      itemGap: 9,
      textStyle: { fontSize: 10.5 },
      icon: 'roundRect',
      itemWidth: 9,
      itemHeight: 9,
      formatter: (name) => {
        const d = list.find((i) => i.name === name)
        return `${name} ${d.percent}%`
      }
    }
  }
})

/* ---------- 年龄段画像 ---------- */
const ageOption = computed(() => {
  const list = age.value.data || []
  if (!list.length) return null
  return {
    tooltip: tip({
      formatter: (p) => {
        const d = list[p[0].dataIndex]
        return `${d.name}<br/>在册 <b>${d.count}</b> 人<br/>健康评分 <b>${d.score}</b><br/>异常率 <b>${d.abnormalRate}%</b>`
      }
    }),
    legend: { top: 0, right: 0, textStyle: { fontSize: 11.5 }, icon: 'roundRect', itemWidth: 12, itemHeight: 6 },
    grid: grid({ top: 36, right: 8, bottom: 2, left: 2 }),
    xAxis: {
      type: 'category',
      data: list.map((i) => i.name.replace('岁', '')),
      axisLabel: { color: '#96a2b6', fontSize: 10.5 },
      axisLine: { lineStyle: { color: '#e4e9f2' } }
    },
    yAxis: [
      { type: 'value', name: '人数', nameTextStyle: { color: '#96a2b6', fontSize: 10.5 }, axisLabel: { color: '#96a2b6', fontSize: 10.5 } },
      { type: 'value', name: '异常率%', nameTextStyle: { color: '#96a2b6', fontSize: 10.5 }, axisLabel: { color: '#96a2b6', fontSize: 10.5 }, splitLine: { show: false } }
    ],
    series: [
      {
        name: '在册人数',
        type: 'bar',
        barWidth: 16,
        data: list.map((i) => i.count),
        itemStyle: { color: grad('#3a6ff0', .95, .45), borderRadius: [5, 5, 0, 0] }
      },
      {
        name: '异常率',
        type: 'line',
        yAxisIndex: 1,
        smooth: true,
        symbol: 'circle',
        symbolSize: 7,
        data: list.map((i) => i.abnormalRate),
        lineStyle: { width: 2.4, color: '#e5544b' },
        itemStyle: { color: '#fff', borderColor: '#e5544b', borderWidth: 2.2 }
      }
    ]
  }
})

/* ---------- 雷达 ---------- */
const radarOption = computed(() => {
  const list = age.value.data || []
  if (!list.length) return null
  const groups = [
    { name: '60-69岁', idx: [0, 1] },
    { name: '70-79岁', idx: [2, 3] },
    { name: '80岁以上', idx: [4, 5] }
  ]
  const indicators = ['血压控制', '血糖控制', '心率稳定', '指标正常率', '健康评分']
  const normalize = (arr) => arr.map((v, i) => {
    const max = Math.max(...arr) || 1
    const min = Math.min(...arr)
    const norm = ((v - min) / (max - min || 1)) * 100
    return Math.round(i === 3 ? norm : norm)
  })
  const maxSbp = Math.max(...list.map((i) => i.avgSbp))
  const maxGlu = Math.max(...list.map((i) => i.avgGlu))
  const maxHr = Math.max(...list.map((i) => i.avgHr))
  const minSbp = Math.min(...list.map((i) => i.avgSbp))
  const minGlu = Math.min(...list.map((i) => i.avgGlu))
  const minHr = Math.min(...list.map((i) => i.avgHr))

  const colors = ['#3a6ff0', '#f2a63b', '#e5544b']
  return {
    tooltip: { trigger: 'item' },
    legend: { bottom: 0, itemGap: 16, textStyle: { fontSize: 11.5 }, icon: 'roundRect', itemWidth: 12, itemHeight: 6 },
    radar: {
      center: ['50%', '47%'],
      radius: '62%',
      indicator: indicators.map((i) => ({ name: i, max: 100 })),
      shape: 'polygon',
      splitNumber: 4,
      axisName: { color: '#5b6880', fontSize: 11 },
      axisLine: { lineStyle: { color: '#e4e9f2' } },
      splitLine: { lineStyle: { color: '#eef1f7' } },
      splitArea: { areaStyle: { color: ['#fbfcfe', '#f7f9fd'] } }
    },
    series: [
      {
        type: 'radar',
        symbolSize: 4,
        data: groups.map((g, gi) => {
          const rows = g.idx.map((i) => list[i])
          const avg = (k) => (rows[0][k] + rows[1][k]) / 2
          const bp = Math.round(((maxSbp - avg('avgSbp')) / (maxSbp - minSbp || 1)) * 100)
          const gl = Math.round(((maxGlu - avg('avgGlu')) / (maxGlu - minGlu || 1)) * 100)
          const hr = Math.round(((maxHr - avg('avgHr')) / (maxHr - minHr || 1)) * 100)
          const nor = Math.round(100 - avg('abnormalRate'))
          const sc = Math.round(avg('score'))
          return {
            name: g.name,
            value: [bp, gl, hr, nor, sc],
            itemStyle: { color: colors[gi] },
            areaStyle: { color: hexToRgba(colors[gi], .18) },
            lineStyle: { width: 2 }
          }
        })
      }
    ]
  }
})

/* ---------- 社区异常率排行 ---------- */
const communityOption = computed(() => {
  const list = (compare.value.communities || []).slice().sort((a, b) => a.abnormalRate - b.abnormalRate)
  if (!list.length) return null
  return {
    grid: grid({ left: 8, right: 46, top: 6, bottom: 2 }),
    tooltip: tip({
      formatter: (p) => {
        const d = list[p[0].dataIndex]
        return `${d.name}<br/>异常率 <b>${d.abnormalRate}%</b><br/>平均收缩压 <b>${d.avgSbp}</b><br/>高危 <b>${d.highRisk}</b> 人`
      }
    }),
    xAxis: { type: 'value', show: false, max: Math.max(...list.map((i) => i.abnormalRate)) * 1.3 },
    yAxis: {
      type: 'category',
      data: list.map((i) => i.name),
      axisLabel: { color: '#5b6880', fontSize: 11 },
      axisLine: { show: false },
      axisTick: { show: false }
    },
    series: [
      {
        type: 'bar',
        barWidth: 11,
        data: list.map((i) => ({
          value: i.abnormalRate,
          itemStyle: {
            borderRadius: [0, 6, 6, 0],
            color: grad(i.abnormalRate > 32 ? '#e5544b' : i.abnormalRate > 24 ? '#f2a63b' : '#3a6ff0', .95, .4)
          }
        })),
        label: { show: true, position: 'right', color: '#5b6880', fontSize: 10.5, formatter: '{c}%' }
      }
    ]
  }
})

/* ---------- 社区散点 ---------- */
const scatterOption = computed(() => {
  const list = compare.value.communities || []
  if (!list.length) return null
  return {
    tooltip: {
      trigger: 'item',
      formatter: (p) => {
        const d = list[p.dataIndex]
        return `${d.name}<br/>在册 <b>${d.elders}</b> 人<br/>异常率 <b>${d.abnormalRate}%</b><br/>高危 <b>${d.highRisk}</b> 人<br/>干预覆盖 <b>${d.coverage}%</b>`
      }
    },
    grid: grid({ top: 22, right: 24, bottom: 4, left: 6 }),
    xAxis: { type: 'value', name: '异常率 %', nameTextStyle: { color: '#96a2b6', fontSize: 10.5 }, axisLabel: { color: '#96a2b6', fontSize: 10.5 } },
    yAxis: { type: 'value', name: '干预覆盖率 %', nameTextStyle: { color: '#96a2b6', fontSize: 10.5 }, axisLabel: { color: '#96a2b6', fontSize: 10.5 } },
    series: [
      {
        type: 'scatter',
        symbolSize: (d) => Math.max(12, d[2] / 3.4),
        data: list.map((d) => [d.abnormalRate, d.coverage, d.highRisk]),
        itemStyle: {
          color: (p) => (p.data[0] > 32 ? hexToRgba('#e5544b', .8) : p.data[0] > 24 ? hexToRgba('#f2a63b', .82) : hexToRgba('#3a6ff0', .8)),
          borderColor: '#fff',
          borderWidth: 1.6
        },
        label: { show: true, position: 'top', formatter: (p) => list[p.dataIndex].name, color: '#5b6880', fontSize: 10 },
        markLine: {
          silent: true,
          symbol: 'none',
          lineStyle: { color: '#c6cfdd', type: 'dashed' },
          data: [{ xAxis: 28 }, { yAxis: 90 }]
        }
      }
    ]
  }
})

/* ---------- 异常明细过滤 ---------- */
const filteredAbnormal = computed(() => {
  const list = abnormal.value.list || []
  const k = keyword.value.trim()
  if (!k) return list
  return list.filter((i) => String(i.name || '').includes(k) || String(i.community || '').includes(k))
})
</script>

<style lang="scss" scoped>
.page-actions {
  display: flex;
  justify-content: flex-end;
  margin-bottom: calc(4px - #{$gutter});
}
.level {
  display: inline-block;
  padding: 1px 7px;
  border-radius: 4px;
  font-size: 11px;
  font-weight: 600;
}
.followup-context { margin: 0 0 18px 100px; color: #68758a; font-size: 13px; }
</style>

<style lang="scss">
.abnormal-table {
  :deep(th.el-table__cell) {
    background: $panel-sub;
    color: $text-2;
    font-weight: 600;
  }
  :deep(.el-table__row td) {
    border-bottom-color: $border-soft;
  }
  :deep(.el-table__inner-wrapper::before) {
    background-color: $border-soft;
  }
}
</style>
