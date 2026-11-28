<template>
  <div class="page">
    <!-- ===== 指标卡 ===== -->
    <PanelLoadStatus :state="panels.overview" @retry="loadPanel('overview')" />
    <section class="grid-12">
      <div class="col-3" v-for="k in cards" :key="k.label">
        <StatCard :label="k.label" :value="k.value" :unit="k.unit" :icon="k.icon" :tone="k.tone" :tip-text="k.tip">
          <template #foot>
            <span :style="{ color: k.footColor }">{{ k.foot }}</span>
          </template>
        </StatCard>
      </div>
    </section>

    <!-- ===== 响应趋势 + 类型分布 ===== -->
    <section class="grid-12">
      <div class="col-8">
        <PanelBox title="事件响应时长与发生量趋势" :sub="`近 ${store.days} 天`">
          <PanelLoadStatus :state="panels.trend" :show-error="false" />
          <template #extra>
            <div class="legend-inline">
              <span><i style="background:#3a6ff0"></i>响应时长(分)</span>
              <span><i style="background:#12b0a4"></i>处置时长(分)</span>
              <span><i style="background:#f2a63b"></i>事件数</span>
            </div>
          </template>
          <ChartBox :option="trendOption" height="300px" :loading="panels.trend?.loading" :error="panels.trend?.error" @retry="loadPanel('trend')" />
        </PanelBox>
      </div>
      <div class="col-4">
        <PanelBox title="紧急事件类型分布" sub="近 6 个月累计">
          <PanelLoadStatus :state="panels.types" :show-error="false" />
          <ChartBox :option="typeOption" height="300px" :loading="panels.types?.loading" :error="panels.types?.error" @retry="loadPanel('types')" />
        </PanelBox>
      </div>
    </section>

    <!-- ===== 时段 / 漏斗 / 月度堆叠 ===== -->
    <section class="grid-12">
      <div class="col-4">
        <PanelBox title="事件高发时段" sub="24 小时分布">
          <PanelLoadStatus :state="panels.hours" :show-error="false" />
          <ChartBox :option="hourOption" height="300px" :loading="panels.hours?.loading" :error="panels.hours?.error" @retry="loadPanel('hours')" />
        </PanelBox>
      </div>
      <div class="col-4">
        <PanelBox title="应急处置流程转化" sub="各环节完成量">
          <PanelLoadStatus :state="panels.funnel" :show-error="false" />
          <ChartBox :option="funnelOption" height="300px" :loading="panels.funnel?.loading" :error="panels.funnel?.error" @retry="loadPanel('funnel')" />
        </PanelBox>
      </div>
      <div class="col-4">
        <PanelBox title="月度事件类型堆叠" sub="近 6 个月">
          <PanelLoadStatus :state="panels.types" :show-error="false" />
          <ChartBox :option="stackOption" height="300px" :loading="panels.types?.loading" :error="panels.types?.error" @retry="loadPanel('types')" />
        </PanelBox>
      </div>
    </section>

    <!-- ===== 实时事件 ===== -->
    <section class="grid-12">
      <div class="col-12">
        <div v-if="overview.pending === 0" class="event-calm">
          <ArtImage :webp="communitySafeWebp" :png="communitySafePng" alt="" :width="420" :height="398" :size="96" />
          <div>
            <strong>当前没有待处置的紧急事件</strong>
            <span>所有告警都已受理并完成处置，可继续查看历史台账与月度分布。</span>
          </div>
        </div>
        <PanelBox title="紧急事件实时处置台账" :sub="`累计 ${eventList.total || 0} 件${eventList.overdueCount ? `，超时 ${eventList.overdueCount} 件` : ''}`" flush>
          <PanelLoadStatus :state="panels.events" @retry="loadPanel('events')" />
          <template #extra>
            <ExportButton type="events" fields="编号/类型/级别/状态/社区/老人/人员/上报时间/响应(分)/处置结果" />
            <el-button v-if="canAck && pendingAcks.length" size="small" type="danger" plain @click="openAcks">
              待确认升级 {{ pendingAcks.length }}
            </el-button>
            <el-radio-group v-model="levelFilter" size="small">
              <el-radio-button label="">全部</el-radio-button>
              <el-radio-button label="紧急">紧急</el-radio-button>
              <el-radio-button label="重要">重要</el-radio-button>
              <el-radio-button label="一般">一般</el-radio-button>
            </el-radio-group>
          </template>
          <el-table :data="filteredEvents" size="small" height="340" class="event-table">
            <el-table-column prop="id" label="事件编号" width="118" />
            <el-table-column prop="type" label="事件类型" width="132" />
            <el-table-column label="级别" width="80">
              <template #default="{ row }">
                <span class="level" :style="{ background: row.levelColor + '1a', color: row.levelColor }">{{ row.level }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="community" label="社区" width="98" />
            <el-table-column prop="elder" label="老人" width="86" />
            <el-table-column prop="age" label="年龄" width="60" />
            <el-table-column prop="device" label="触发设备" width="108" />
            <el-table-column prop="trigger" label="触发方式" width="104" />
            <el-table-column prop="staff" label="处置人员" width="104" />
            <el-table-column prop="responseTime" label="响应(分)" width="94" />
            <el-table-column label="状态" width="128">
              <template #default="{ row }">
                <span class="level" :style="{ background: row.statusColor + '1a', color: row.statusColor }">{{ row.status }}</span>
                <span v-if="row.overdue" class="overdue-tag" :title="`已超出响应时限 ${row.overdueMinutes} 分钟`">{{ overdueLabel(row.overdueMinutes) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="time" label="发生时间" width="132" />
            <el-table-column prop="result" label="处置结果" min-width="230" />
            <el-table-column v-if="canManageEvents" label="操作" width="192" fixed="right">
              <template #default="{ row }">
                <el-button v-if="eventActions(row.status).length" link type="primary" @click="openEventWorkflow(row)">办理</el-button>
                <el-button v-if="row.overdue && canEscalate" link type="danger" @click="openEscalate(row)">升级</el-button>
                <el-button link @click="openEventHistory(row)">记录</el-button>
              </template>
            </el-table-column>
                      <template #empty>
              <EmptyArt :webp="emergencyResponseWebp" :png="emergencyResponsePng" description="当前范围内暂无紧急事件" />
            </template>
</el-table>
        </PanelBox>
      </div>
    </section>

    <el-dialog v-model="workflowVisible" title="紧急事件处置" width="min(560px, 94vw)" destroy-on-close>
      <template v-if="selectedEvent">
        <div class="workflow-context">
          <strong>{{ selectedEvent.type }} · {{ selectedEvent.level }}</strong>
          <span>{{ selectedEvent.elder }} · {{ selectedEvent.community }} · {{ selectedEvent.time }}</span>
          <span>当前状态：{{ selectedEvent.status }}</span>
        </div>
        <el-alert v-if="isMock" title="演示模式下的处置记录只保存在当前页面内存中。" type="warning" :closable="false" show-icon />
        <el-form label-position="top" class="workflow-form">
          <el-form-item label="处置动作">
            <el-select v-model="workflow.action" style="width:100%" @change="onWorkflowActionChange">
              <el-option v-for="item in eventActions(selectedEvent.status)" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item v-if="workflow.action === 'DISPATCH'" label="派遣本社区在岗人员" required>
            <el-select v-model="workflow.staffId" placeholder="请选择处置人员" style="width:100%">
              <el-option v-for="person in responders" :key="person.id" :label="person.name" :value="person.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="处理说明" required>
            <el-input v-model="workflow.note" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="填写核实情况、现场处置或结案结果（至少 4 个字）" />
          </el-form-item>
        </el-form>
      </template>
      <template #footer>
        <el-button @click="workflowVisible = false">取消</el-button>
        <el-button type="primary" :loading="workflowSubmitting" :disabled="!canSubmitWorkflow" @click="submitWorkflow">确认处置</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="escalateVisible" title="升级给机构负责人" width="min(520px, 94vw)" destroy-on-close>
      <template v-if="escalateTarget">
        <div class="workflow-context">
          <strong>{{ escalateTarget.type }} · {{ escalateTarget.level }}</strong>
          <span>{{ escalateTarget.elder }} · {{ escalateTarget.community }} · {{ escalateTarget.time }}</span>
          <span>已超时 {{ escalateTarget.overdueMinutes }} 分钟，当前状态：{{ escalateTarget.status }}</span>
        </div>
        <el-alert title="升级不会改变事件状态，只记录一次通知与责任转移；负责人确认送达前，这条升级会一直挂在待办里。" type="warning" :closable="false" show-icon />
        <el-form label-position="top" class="workflow-form">
          <el-form-item label="通知渠道" required>
            <el-radio-group v-model="escalateForm.channel">
              <el-radio-button label="站内" />
              <el-radio-button label="电话" />
              <el-radio-button label="短信" />
            </el-radio-group>
          </el-form-item>
          <el-form-item label="升级原因" required>
            <el-input v-model="escalateForm.note" type="textarea" :rows="3" maxlength="200" show-word-limit placeholder="说明超时情况与需要的支持（至少 4 个字）" />
          </el-form-item>
        </el-form>
      </template>
      <template #footer>
        <el-button @click="escalateVisible = false">取消</el-button>
        <el-button type="danger" :loading="escalateSubmitting" @click="submitEscalate">确认升级</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="ackVisible" title="待确认的升级通知" size="min(520px, 94vw)">
      <p class="ack-hint">以下升级由值班或社工发起，确认送达后才会从待办中移除。</p>
      <div v-for="item in pendingAcks" :key="item.id" class="ack-item">
        <div class="ack-item__head">
          <strong>{{ item.type }} · {{ item.community }} · {{ item.elder }}</strong>
          <span class="ack-item__time">{{ item.sentAt }}</span>
        </div>
        <p class="ack-item__note">{{ item.sentByName }} 通过{{ item.channel }}升级：{{ item.note }}</p>
        <el-button size="small" type="primary" :loading="ackSubmitting" @click="confirmAck(item)">确认送达</el-button>
      </div>
      <el-empty v-if="!pendingAcks.length" description="暂无待确认的升级" />
    </el-drawer>

    <el-drawer v-model="historyVisible" title="事件处置记录" size="min(480px, 94vw)">
      <div v-if="selectedEvent" class="workflow-context">
        <strong>{{ selectedEvent.type }} · {{ selectedEvent.id }}</strong>
        <span>{{ selectedEvent.community }} · {{ selectedEvent.time }}</span>
      </div>
      <el-empty v-if="!historyLoading && !history.length" description="暂无处置记录" />
      <el-timeline v-else-if="history.length" class="event-history">
        <el-timeline-item v-for="(item, index) in history" :key="`${item.time}-${index}`" :timestamp="item.time" placement="top">
          <strong>{{ historyActionName(item.action) }} · {{ item.toStatus }}</strong>
          <p>{{ item.actor }}：{{ item.note }}</p>
        </el-timeline-item>
      </el-timeline>
      <el-skeleton v-if="historyLoading" :rows="4" animated />
    </el-drawer>
  </div>
</template>

<script setup>
import EmptyArt from '@/components/EmptyArt.vue'
import ArtImage from '@/components/ArtImage.vue'
import emergencyResponseWebp from '@/assets/illustrations/emergency-response.webp'
import communitySafeWebp from '@/assets/illustrations/community-safe.webp'
import communitySafePng from '@/assets/illustrations/community-safe.png'
import emergencyResponsePng from '@/assets/illustrations/emergency-response.png'
import { ref, computed, onMounted, watch } from 'vue'
import StatCard from '@/components/StatCard.vue'
import PanelBox from '@/components/PanelBox.vue'
import ExportButton from '@/components/ExportButton.vue'
import ChartBox from '@/components/ChartBox.vue'
import PanelLoadStatus from '@/components/PanelLoadStatus.vue'
import { usePanelLoads } from '@/composables/usePanelLoads'
import {
  getEmergencyOverview,
  getTypeDist,
  getHourDist,
  getHandleFunnel,
  getResponseTrend,
  getEventList,
  getEventResponders,
  getEventHistory,
  applyEventAction,
  escalateEvent,
  getPendingEscalations,
  ackEscalation
} from '@/api/modules/emergency'
import { useAppStore } from '@/stores/app'
import { grad, hexToRgba, grid, tip, donutBase, centerTitle } from '@/utils/chartOptions'
import { ElMessage } from 'element-plus'

const store = useAppStore()
const { panels, run: runPanel } = usePanelLoads()

const overview = ref({})
const typeDist = ref({})
const hourDist = ref({})
const funnel = ref({})
const respTrend = ref({})
const eventList = ref({ total: 0, list: [] })
const levelFilter = ref('')

/** 超时展示：分钟级以内的直接给分钟，超过小时/天换单位，避免出现「1919′」这种难读数字 */
function overdueLabel(minutes) {
  if (minutes >= 1440) return `超时 ${Math.floor(minutes / 1440)} 天`
  if (minutes >= 60) return `超时 ${Math.floor(minutes / 60)} 小时`
  return `超时 ${minutes} 分钟`
}
const isMock = String(import.meta.env.VITE_USE_MOCK ?? 'true') === 'true'
// 事件办理：社区管理员直接可办；个人账号需被授予「紧急事件监测」模块
const hasEmergencyModule = computed(() => store.authorization?.role === 'community_admin' || (store.authorization?.modules || []).includes('emergency'))
const canManageEvents = computed(() => isMock || hasEmergencyModule.value)
const workflowVisible = ref(false)
const workflowSubmitting = ref(false)
const selectedEvent = ref(null)
const responders = ref([])
const workflow = ref({ action: '', staffId: '', note: '' })
const historyVisible = ref(false)

/* ---------- 超时升级 ---------- */
const canEscalate = computed(() => !isMock && hasEmergencyModule.value)
const canAck = computed(() => !isMock && store.authorization?.role === 'community_admin')
const pendingAcks = ref([])
const escalateVisible = ref(false)
const escalateSubmitting = ref(false)
const escalateTarget = ref(null)
const escalateForm = ref({ channel: '站内', note: '' })
const ackVisible = ref(false)
const ackSubmitting = ref(false)

function openEscalate(row) {
  escalateTarget.value = row
  escalateForm.value = { channel: '站内', note: '' }
  escalateVisible.value = true
}

async function submitEscalate() {
  const note = escalateForm.value.note.trim()
  if (note.length < 4) return ElMessage.warning('请填写升级原因（至少 4 个字）')
  escalateSubmitting.value = true
  try {
    const res = await escalateEvent({ eventId: escalateTarget.value.id, channel: escalateForm.value.channel, note })
    ElMessage.success(`已升级给机构负责人，事件超时 ${res.overdueMinutes} 分钟`)
    escalateVisible.value = false
    await loadPendingAcks()
    loadPanel('events')
  } catch (error) {
    if (!error?.response) ElMessage.error('升级失败，请重试')
  } finally {
    escalateSubmitting.value = false
  }
}

async function loadPendingAcks() {
  if (!canAck.value) return
  try {
    const data = await getPendingEscalations()
    pendingAcks.value = data.list || []
  } catch {
    pendingAcks.value = []
  }
}

function openAcks() {
  ackVisible.value = true
}

async function confirmAck(item) {
  ackSubmitting.value = true
  try {
    await ackEscalation(item.id)
    ElMessage.success('已确认送达')
    await loadPendingAcks()
  } catch {
    /* 拦截器已提示 */
  } finally {
    ackSubmitting.value = false
  }
}
const historyLoading = ref(false)
const history = ref([])

const ACTIONS_BY_STATUS = {
  '待响应': [{ value: 'ACCEPT', label: '接警受理' }, { value: 'FALSE_ALARM', label: '标记误报' }, { value: 'DUPLICATE', label: '标记重复事件' }],
  '已受理': [{ value: 'DISPATCH', label: '派遣处置人员' }, { value: 'FALSE_ALARM', label: '标记误报' }, { value: 'DUPLICATE', label: '标记重复事件' }],
  '已派单': [{ value: 'ARRIVE', label: '登记到达现场' }],
  '处置中': [{ value: 'CLOSE', label: '复核并结案' }]
}
const ACTION_NAMES = { ACCEPT: '接警受理', DISPATCH: '派遣人员', ARRIVE: '登记到达', CLOSE: '复核结案', FALSE_ALARM: '标记误报', DUPLICATE: '标记重复' }
const eventActions = (status) => ACTIONS_BY_STATUS[status] || []
const canSubmitWorkflow = computed(() => workflow.value.note.trim().length >= 4 && workflow.value.note.trim().length <= 500 && (workflow.value.action !== 'DISPATCH' || Boolean(workflow.value.staffId)))

const panelLoaders = {
  overview: () => [getEmergencyOverview(), (value) => { overview.value = value }],
  types: () => [getTypeDist({ months: 6 }), (value) => { typeDist.value = value }],
  hours: () => [getHourDist(), (value) => { hourDist.value = value }],
  funnel: () => [getHandleFunnel(), (value) => { funnel.value = value }],
  trend: () => [getResponseTrend({ days: store.days }), (value) => { respTrend.value = value }],
  events: () => [getEventList({ size: 60 }), (value) => { eventList.value = value }]
}

function loadPanel(key) {
  const [request, apply] = panelLoaders[key]()
  return runPanel(key, () => request, apply)
}

function loadData() {
  return Promise.all(Object.keys(panelLoaders).map(loadPanel))
}

onMounted(() => {
  loadData()
  loadPendingAcks()
  // 进入页面即刷新红点，避免沿用上次的待办数
  store.loadTodo()
})
watch(() => store.refreshKey, () => {
  loadData()
  loadPendingAcks()
})
// 切换社区后台账与红点一起刷新，保证两处数字同源
watch(() => store.community, () => {
  loadData()
  loadPendingAcks()
  store.loadTodo()
})
watch(() => store.days, () => loadPanel('trend'))

async function openEventWorkflow(row) {
  selectedEvent.value = row
  workflow.value = { action: eventActions(row.status)[0]?.value || '', staffId: '', note: '' }
  responders.value = []
  workflowVisible.value = true
  if (workflow.value.action === 'DISPATCH') await loadResponders()
}

async function onWorkflowActionChange(action) {
  workflow.value.staffId = ''
  responders.value = []
  if (action === 'DISPATCH') await loadResponders()
}

async function loadResponders() {
  try { responders.value = await getEventResponders(selectedEvent.value.id) || [] }
  catch { responders.value = [] }
}

async function submitWorkflow() {
  if (!selectedEvent.value || !canSubmitWorkflow.value || workflowSubmitting.value) return
  workflowSubmitting.value = true
  try {
    await applyEventAction(selectedEvent.value.id, { ...workflow.value, note: workflow.value.note.trim() })
    ElMessage.success('处置记录已保存')
    workflowVisible.value = false
    // 台账与红点立即同步，不依赖 SSE 推送到达
    await Promise.all([loadData(), store.loadTodo()])
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error?.message || '处置失败，请刷新后重试')
  } finally {
    workflowSubmitting.value = false
  }
}

async function openEventHistory(row) {
  selectedEvent.value = row
  history.value = []
  historyVisible.value = true
  historyLoading.value = true
  try { history.value = await getEventHistory(row.id) || [] }
  catch (error) { ElMessage.error(error?.response?.data?.message || error?.message || '无法加载处置记录') }
  finally { historyLoading.value = false }
}

const historyActionName = (action) => ACTION_NAMES[action] || action

/* ---------- 指标卡 ---------- */
const cards = computed(() => {
  const o = overview.value
  if (!o.month) return []
  return [
    { label: '今日紧急事件', value: o.today, unit: '件', icon: 'alert', tone: 'red', tip: '含跌倒、急救、设备告警', foot: `本月累计 ${o.month} 件`, footColor: '#e5544b' },
    { label: '待响应事件', value: o.pending, unit: '件', icon: 'clock', tone: 'amber', tip: '待响应、已受理、已派单与处置中的合计', foot: '按分级时限督办', footColor: '#f2a63b' },
    { label: '平均响应时长', value: o.avgResponse, unit: '分钟', icon: 'chart', tone: 'primary', tip: '告警到救援人员到达', foot: `已处置 ${o.handled} 件`, footColor: '#28a86b' },
    { label: '处置成功率', value: o.successRate, unit: '%', icon: 'heart', tone: 'green', tip: '处置完成且老人转危为安', foot: `平均处置 ${o.avgHandle} 分钟`, footColor: '#28a86b' }
  ]
})

/* ---------- 响应趋势 ---------- */
const trendOption = computed(() => {
  const t = respTrend.value
  if (!t.dates) return null
  return {
    tooltip: tip({
      formatter: (p) => {
        const i = p[0].dataIndex
        return `${t.dates[i]}<br/>响应时长 <b>${t.responseTime[i]}</b> 分钟<br/>处置时长 <b>${t.handleTime[i]}</b> 分钟<br/>事件数 <b>${t.count[i]}</b> 件<br/>5 分钟达标率 <b>${t.meetRate[i]}%</b>`
      }
    }),
    legend: { show: false },
    grid: grid({ top: 26, right: 14, bottom: 2, left: 4 }),
    xAxis: {
      type: 'category',
      data: t.dates,
      axisLabel: { color: '#96a2b6', fontSize: 11, interval: Math.ceil(t.dates.length / 12) },
      axisLine: { lineStyle: { color: '#e4e9f2' } }
    },
    yAxis: [
      { type: 'value', name: '分钟', nameTextStyle: { color: '#96a2b6', fontSize: 11 } },
      { type: 'value', name: '件', nameTextStyle: { color: '#96a2b6', fontSize: 11 }, splitLine: { show: false } }
    ],
    series: [
      {
        name: '事件数',
        type: 'bar',
        yAxisIndex: 1,
        data: t.count,
        barWidth: '42%',
        itemStyle: { color: hexToRgba('#f2a63b', .42), borderRadius: [3, 3, 0, 0] }
      },
      {
        name: '响应时长',
        type: 'line',
        smooth: true,
        symbol: 'none',
        data: t.responseTime,
        lineStyle: { width: 2.4, color: '#3a6ff0' },
        areaStyle: { color: grad('#3a6ff0', .24, .01) },
        markLine: {
          silent: true,
          symbol: 'none',
          lineStyle: { color: '#28a86b', type: 'dashed', width: 1.2 },
          label: { formatter: '目标 10 分钟', color: '#28a86b', fontSize: 10, position: 'insideEndTop' },
          data: [{ yAxis: 10 }]
        }
      },
      {
        name: '处置时长',
        type: 'line',
        smooth: true,
        symbol: 'none',
        data: t.handleTime,
        lineStyle: { width: 2.2, color: '#12b0a4', type: 'dashed' }
      }
    ]
  }
})

/* ---------- 类型分布 ---------- */
const typeOption = computed(() => {
  const list = typeDist.value.list || []
  if (!list.length) return null
  const total = list.reduce((s, i) => s + i.data.reduce((a, b) => a + b, 0), 0)
  return {
    ...donutBase(['50%', '45%']),
    ...centerTitle(total, '事件总数', { top: '34%', size: 22 }),
    series: [
      {
        ...donutBase()['series'][0],
        center: ['50%', '45%'],
        radius: ['48%', '70%'],
        data: list.map((i) => ({ name: i.name, value: i.data.reduce((a, b) => a + b, 0), itemStyle: { color: i.color } }))
      }
    ],
    legend: {
      bottom: 0,
      left: 'center',
      itemGap: 8,
      textStyle: { fontSize: 10.5 },
      icon: 'roundRect',
      itemWidth: 9,
      itemHeight: 9,
      formatter: (name) => {
        const d = list.find((i) => i.name === name)
        return `${name} ${d.current}`
      }
    }
  }
})

/* ---------- 高发时段 ---------- */
const hourOption = computed(() => {
  const h = hourDist.value
  if (!h.hours) return null
  return {
    tooltip: tip({ formatter: (p) => `${p[0].name}<br/>事件数 <b>${p[0].value}</b> 件` }),
    grid: grid({ top: 20, right: 8, bottom: 2, left: 2 }),
    xAxis: {
      type: 'category',
      data: h.hours.map((x) => x.slice(0, 2)),
      axisLabel: { color: '#96a2b6', fontSize: 10, interval: 2 },
      axisLine: { lineStyle: { color: '#e4e9f2' } }
    },
    yAxis: { type: 'value', axisLabel: { color: '#96a2b6', fontSize: 10 } },
    series: [
      {
        type: 'bar',
        data: h.data,
        barWidth: '56%',
        itemStyle: {
          borderRadius: [4, 4, 0, 0],
          color: (p) => {
            const hh = p.dataIndex
            if (hh >= 18 && hh <= 22) return grad('#e5544b', .95, .5)
            if (hh >= 6 && hh <= 9) return grad('#f2a63b', .95, .5)
            return grad('#3a6ff0', .9, .45)
          }
        }
      }
    ]
  }
})

/* ---------- 漏斗 ---------- */
const funnelOption = computed(() => {
  const stages = funnel.value.stages || []
  if (!stages.length) return null
  const colors = ['#3a6ff0', '#2f7fe8', '#12b0a4', '#f2a63b', '#28a86b']
  return {
    tooltip: {
      trigger: 'item',
      formatter: (p) => {
        const prev = stages[p.dataIndex - 1]
        const rate = prev ? ((p.value / prev.value) * 100).toFixed(1) : '100'
        return `${p.name}<br/>完成 <b>${p.value}</b> 件${prev ? `<br/>环节转化 <b>${rate}%</b>` : ''}`
      }
    },
    series: [
      {
        type: 'funnel',
        left: '6%',
        right: '6%',
        top: 14,
        bottom: 10,
        minSize: '32%',
        maxSize: '100%',
        sort: 'descending',
        gap: 3,
        label: {
          show: true,
          position: 'inside',
          color: '#fff',
          fontSize: 11.5,
          formatter: (p) => `${p.name}  ${p.value}`
        },
        itemStyle: { borderColor: '#fff', borderWidth: 2 },
        data: stages.map((s, i) => ({
          name: s.name,
          value: s.value,
          itemStyle: { color: grad(colors[i] || '#3a6ff0', .95, .6) }
        }))
      }
    ]
  }
})

/* ===== 月度堆叠 ===== */
const stackOption = computed(() => {
  const t = typeDist.value
  if (!t.months) return null
  return {
    tooltip: tip({
      axisPointer: { type: 'shadow' },
      formatter: (p) => {
        let s = `${p[0].name}<br/>`
        p.forEach((i) => (s += `${i.marker}${i.seriesName} <b>${i.value}</b> 件<br/>`))
        return s
      }
    }),
    legend: { show: false },
    grid: grid({ top: 14, right: 8, bottom: 2, left: 2 }),
    xAxis: {
      type: 'category',
      data: t.months.map((m) => m.slice(5) + '月'),
      axisLabel: { color: '#96a2b6', fontSize: 10.5 },
      axisLine: { lineStyle: { color: '#e4e9f2' } }
    },
    yAxis: { type: 'value', axisLabel: { color: '#96a2b6', fontSize: 10 } },
    series: t.list.map((i) => ({
      name: i.name,
      type: 'bar',
      stack: 'e',
      barWidth: '46%',
      data: i.data,
      itemStyle: { color: i.color },
      emphasis: { focus: 'series' }
    }))
  }
})

/* ---------- 事件过滤 ---------- */
const filteredEvents = computed(() => {
  const list = eventList.value.list || []
  if (!levelFilter.value) return list
  return list.filter((i) => i.level === levelFilter.value)
})
</script>

<style lang="scss" scoped>
.legend-inline {
  display: flex;
  gap: 14px;
  font-size: 12px;
  color: $text-2;

  span { display: inline-flex; align-items: center; gap: 5px; }
  i { width: 9px; height: 9px; border-radius: 2px; display: inline-block; }
}

.level {
  display: inline-block;
  padding: 1px 8px;
  border-radius: 4px;
  font-size: 11px;
  font-weight: 600;
}

.overdue-tag {
  display: inline-block;
  margin-left: 6px;
  padding: 1px 6px;
  border-radius: 4px;
  background: rgba(229, 84, 75, .12);
  color: $red;
  font-size: 11px;
  line-height: 16px;
  white-space: nowrap;
}

.workflow-context { display: grid; gap: 6px; margin-bottom: 18px; color: $text-2; font-size: 13px; }
.workflow-context strong { color: $text-1; font-size: 15px; }
.workflow-form { margin-top: 16px; }
.event-history p { margin: 6px 0 0; color: $text-2; font-size: 13px; line-height: 1.6; }
.ack-hint { margin: 0 0 12px; font-size: 12.5px; color: $text-3; }

.ack-item {
  padding: 12px 14px;
  margin-bottom: 10px;
  border: 1px solid $border;
  border-radius: 8px;
  background: $panel-sub;
}

.ack-item__head {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  font-size: 13px;
  color: $text-1;
}

.ack-item__time { flex: none; font-size: 12px; color: $text-3; }

.ack-item__note {
  margin: 6px 0 10px;
  font-size: 12.5px;
  line-height: 1.6;
  color: $text-2;
}
</style>

<style lang="scss">
.event-table {
  :deep(th.el-table__cell) {
    background: $panel-sub;
    color: $text-2;
    font-weight: 600;
  }
  :deep(.el-table__row td) { border-bottom-color: $border-soft; }
  :deep(.el-table__inner-wrapper::before) { background-color: $border-soft; }
}
.ack-hint { margin: 0 0 12px; font-size: 12.5px; color: $text-3; }

.ack-item {
  padding: 12px 14px;
  margin-bottom: 10px;
  border: 1px solid $border;
  border-radius: 8px;
  background: $panel-sub;
}

.ack-item__head {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  font-size: 13px;
  color: $text-1;
}

.ack-item__time { flex: none; font-size: 12px; color: $text-3; }

.ack-item__note {
  margin: 6px 0 10px;
  font-size: 12.5px;
  line-height: 1.6;
  color: $text-2;
}
</style>
