import { defineStore } from 'pinia'
import { computed, ref, watch } from 'vue'
import { USE_MOCK } from '@/api/request'
import * as careApi from '@/api/modules/care'

/**
 * 五端共用的演示业务闭环。
 *
 * 各端原来各自持有一份写死的列表，工作人员的处理和家属看到的进度对不上。
 * 这里把老人、随访、工单、紧急事件、绑定和审计放在同一份会话状态里，
 * 这样场景一到场景三可以在不同入口之间接上。刷新页面后仍保留刚才的操作。
 * 全部是模拟样本，汇总指标（如在册 3860）不从这里反推。
 */
const STORAGE_KEY = 'care-loop-v1'
const SELF_ELDER_ID = 'E1001'
const FAMILY_NAME = '林女士'

const STATUS_TONE = {
  ok: ['正常', '已完成', '已通过', '已确认', '已生效', '已接单', '在岗', '已发布', '运营中', '合作中'],
  progress: ['随访中', '联系中', '服务中', '处置中', '已受理', '已派遣', '已到场', '审核中', '转介中', '待评价', '处理中'],
  pending: ['待核实', '待评估', '待派单', '待接单', '待确认', '待审核', '待受理', '待复测', '待发布', '待激活', '已排期'],
  warn: ['需要关注', '即将超时', '关注', '中风险', '资料不全'],
  danger: ['紧急', '高风险', '已超时', '异常', '未完成', '极高风险'],
  closed: ['已结案', '已取消', '已驳回', '已停用', '误报', '已关闭']
}

/** 状态必须同时有文字和颜色语义，组件只消费这个分类，不自己猜颜色。 */
export function statusTone(text) {
  const label = String(text || '')
  for (const [tone, list] of Object.entries(STATUS_TONE)) {
    if (list.includes(label)) return tone
  }
  return 'closed'
}

function formatNow() {
  const date = new Date()
  const pad = (value) => String(value).padStart(2, '0')
  return `${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`
}

function seed() {
  return {
    version: 1,
    updatedAt: formatNow(),
    selectedElderId: SELF_ELDER_ID,
    selfElderId: SELF_ELDER_ID,
    filters: { community: '西湖社区', range: '近 30 天', cohort: '已建档老人' },
    elders: [
      { id: 'E1001', name: '张阿姨', gender: '女', age: 78, community: '西湖社区', address: '西湖社区 3 栋 201', phone: '13800001001', risk: '高风险', relation: '女儿', measure: '血压 156/92 · 今天 09:10', task: '异常复核' },
      { id: 'E1002', name: '王叔叔', gender: '男', age: 81, community: '西湖社区', address: '西湖社区 8 栋 102', phone: '13800001002', risk: '需要关注', relation: '', measure: '血糖 7.2 · 今天 09:00', task: '复测记录' },
      { id: 'E1003', name: '李奶奶', gender: '女', age: 76, community: '西湖社区', address: '西湖社区 1 栋 305', phone: '13800001003', risk: '正常', relation: '邻居', measure: '血压 128/76 · 昨日', task: '计划随访' },
      { id: 'E1004', name: '李叔叔', gender: '男', age: 80, community: '西湖社区', address: '西湖社区 5 栋 110', phone: '13800001004', risk: '正常', relation: '', measure: '血压 132/78 · 昨日', task: '上门护理' },
      { id: 'E1005', name: '陈奶奶', gender: '女', age: 83, community: '西湖社区', address: '西湖社区 2 栋 408', phone: '13800001005', risk: '需要关注', relation: '', measure: '心率 88 · 昨天', task: '健康体检' }
    ],
    vitals: {
      E1001: [
        { label: '血压', value: '156 / 92', unit: 'mmHg', status: '异常', time: '今天 09:10', note: '收缩压高于日常水平，需要工作人员电话核实，不能代替就医。', tone: 'red', icon: 'health' },
        { label: '血糖', value: '6.3', unit: 'mmol/L', status: '正常', time: '昨天 07:40', note: '空腹血糖在日常范围内。', tone: 'teal', icon: 'chart' },
        { label: '心率', value: '73', unit: 'bpm', status: '正常', time: '今天 09:10', note: '心率平稳。', tone: 'blue', icon: 'heart' },
        { label: '血氧', value: '96', unit: '%', status: '需要关注', time: '今天 09:10', note: '略低于理想值，建议复测。', tone: 'amber', icon: 'alert' }
      ],
      E1002: [
        { label: '血压', value: '134 / 80', unit: 'mmHg', status: '正常', time: '今天 08:40', note: '血压平稳。', tone: 'teal', icon: 'health' },
        { label: '血糖', value: '7.2', unit: 'mmol/L', status: '需要关注', time: '今天 09:00', note: '空腹血糖偏高，等待复测记录。', tone: 'amber', icon: 'chart' },
        { label: '心率', value: '76', unit: 'bpm', status: '正常', time: '今天 08:40', note: '心率平稳。', tone: 'blue', icon: 'heart' },
        { label: '血氧', value: '97', unit: '%', status: '正常', time: '今天 08:40', note: '血氧正常。', tone: 'teal', icon: 'alert' }
      ],
      E1003: [
        { label: '血压', value: '128 / 76', unit: 'mmHg', status: '正常', time: '昨天 10:00', note: '血压正常。', tone: 'teal', icon: 'health' },
        { label: '血糖', value: '5.8', unit: 'mmol/L', status: '正常', time: '昨天 07:30', note: '血糖正常。', tone: 'teal', icon: 'chart' },
        { label: '心率', value: '70', unit: 'bpm', status: '正常', time: '昨天 10:00', note: '心率平稳。', tone: 'blue', icon: 'heart' },
        { label: '血氧', value: '98', unit: '%', status: '正常', time: '昨天 10:00', note: '血氧正常。', tone: 'teal', icon: 'alert' }
      ]
    },
    bindings: [
      { id: 'B001', elderId: 'E1001', familyName: FAMILY_NAME, relation: '女儿', scopes: ['健康摘要', '告警通知', '服务协同'], status: '待审核', reviewer: '', reviewedAt: '', expires: '', revokedAt: '', revokeReason: '', appliedAt: '12-02 10:18' },
      { id: 'B002', elderId: 'E1003', familyName: FAMILY_NAME, relation: '邻居', scopes: ['健康摘要'], status: '待审核', reviewer: '', reviewedAt: '', expires: '', revokedAt: '', revokeReason: '', appliedAt: '12-08 08:40' }
    ],
    // 张阿姨的绑定在种子里先放成已生效，否则子女端打开时没有可切换老人。
    // 上面第一条会被下面的修正覆盖：见 normalizeSeed。
    followups: [
      {
        id: 'FU20261208-03', elderId: 'E1001', metric: '收缩压', value: '156 mmHg', ruleVersion: 'v2.1',
        level: '高风险', status: '待核实', owner: '王老师', due: '今天 18:00',
        timeline: [
          { at: '今天 09:10', title: '系统识别异常', detail: '规则 v2.1：收缩压 ≥ 140 mmHg', actor: '系统' },
          { at: '今天 09:11', title: '已通知授权家属', detail: '林女士 · 仅健康摘要', actor: '系统' }
        ],
        records: []
      },
      {
        id: 'FU20261208-02', elderId: 'E1002', metric: '空腹血糖', value: '7.2 mmol/L', ruleVersion: 'v1.4',
        level: '关注', status: '待复测', owner: '王老师', due: '今天 12:00',
        timeline: [
          { at: '今天 09:00', title: '复测已完成', detail: '等待工作人员提交记录', actor: '王老师' }
        ],
        records: []
      },
      {
        id: 'FU20261207-11', elderId: 'E1003', metric: '计划随访', value: '常规', ruleVersion: 'v1.2',
        level: '普通', status: '已排期', owner: '王老师', due: '12-10 09:30',
        timeline: [
          { at: '12-07 15:00', title: '已安排随访', detail: '12 月 10 日上午', actor: '社区' }
        ],
        records: []
      }
    ],
    orders: [
      {
        id: 'SO20261208-11', elderId: 'E1001', type: '上门护理', priority: '普通', status: '服务中',
        assignee: '王老师', expectAt: '今天 14:00', creator: '林女士',
        note: '协助测量血压并提醒服药', resultNote: '', failReason: '',
        rating: 0, ratingNote: '', complaint: '',
        timeline: [
          { at: '12-07 17:20', title: '提交需求', detail: '子女林女士提交上门护理', actor: '林女士' },
          { at: '12-07 18:05', title: '社区评估', detail: '评估通过，优先级普通', actor: '陈晓梅' },
          { at: '12-07 18:20', title: '派单', detail: '指派王老师', actor: '陈晓梅' },
          { at: '12-08 08:30', title: '工作人员接单', detail: '王老师已接单', actor: '王老师' },
          { at: '12-08 13:50', title: '开始服务', detail: '按预约时间上门', actor: '王老师' }
        ]
      },
      {
        id: 'SO20261208-18', elderId: 'E1004', type: '上门护理', priority: '普通', status: '待接单',
        assignee: '王老师', expectAt: '今天 16:30', creator: '社区代登记',
        note: '协助测量血压', resultNote: '', failReason: '', rating: 0, ratingNote: '', complaint: '',
        timeline: [
          { at: '今天 08:10', title: '社区评估', detail: '评估通过', actor: '陈晓梅' },
          { at: '今天 08:16', title: '派单', detail: '指派王老师', actor: '陈晓梅' }
        ]
      },
      {
        id: 'SO20261208-16', elderId: 'E1005', type: '健康体检', priority: '普通', status: '待接单',
        assignee: '李师傅', expectAt: '明天 09:30', creator: '社区代登记',
        note: '年度体检协助', resultNote: '', failReason: '', rating: 0, ratingNote: '', complaint: '',
        timeline: [
          { at: '昨天 16:00', title: '派单', detail: '指派李师傅', actor: '陈晓梅' }
        ]
      },
      {
        id: 'SO20261208-20', elderId: 'E1001', type: '助餐助浴', priority: '普通', status: '待评估',
        assignee: '', expectAt: '12-12 上午', creator: '林女士',
        note: '希望本周安排一次助浴', resultNote: '', failReason: '', rating: 0, ratingNote: '', complaint: '',
        timeline: [
          { at: '今天 09:40', title: '提交需求', detail: '子女提交助餐助浴', actor: '林女士' }
        ]
      }
    ],
    events: [
      {
        id: 'EV20261208-02', elderId: 'E1001', level: '紧急', status: '待受理', situation: '身体不适',
        assignee: '', resultNote: '', closeReason: '', safeReason: '', familyNotified: true,
        contactedElder: false, retrospective: '',
        timeline: [
          { at: '今天 09:12', title: '老人求助', detail: '身体不适 · 模拟上报', actor: '张阿姨' },
          { at: '今天 09:12', title: '通知授权家属', detail: '林女士收到摘要通知', actor: '系统' }
        ]
      }
    ],
    notices: [
      { id: 'N1', audience: 'family', elderId: 'E1001', title: '健康异常已跟进', detail: '收缩压 156 mmHg，王老师将电话核实', time: '今天 09:11', read: false, tone: 'teal', icon: 'heart', relatedId: 'FU20261208-03' },
      { id: 'N2', audience: 'family', elderId: 'E1001', title: '上门护理进行中', detail: '今天 14:00 · 王老师', time: '今天 08:30', read: false, tone: 'amber', icon: 'clock', relatedId: 'SO20261208-11' },
      { id: 'N3', audience: 'elder', elderId: 'E1001', title: '健康复测提醒', detail: '王老师将在今天联系您核实血压', time: '今天 09:11', read: false, tone: 'teal', icon: 'heart', relatedId: 'FU20261208-03' },
      { id: 'N4', audience: 'elder', elderId: 'E1001', title: '社区服务提醒', detail: '上门护理将在今天 14:00 开始', time: '今天 08:00', read: false, tone: 'amber', icon: 'calendar', relatedId: 'SO20261208-11' },
      { id: 'N5', audience: 'staff', elderId: 'E1001', title: '紧急事件待受理', detail: '张阿姨 · 身体不适', time: '今天 09:12', read: false, tone: 'red', icon: 'alert', relatedId: 'EV20261208-02' }
    ],
    users: [
      { id: 'U1', name: '王老师', account: 'wang.ying', role: '工作人员', org: '西湖社区', lastLogin: '今天 10:18', status: '正常' },
      { id: 'U2', name: '李师傅', account: 'li.gang', role: '工作人员', org: '西湖社区', lastLogin: '今天 09:42', status: '正常' },
      { id: 'U3', name: '陈晓梅', account: 'chen.xiaomei', role: '社区管理员', org: '西湖社区', lastLogin: '今天 08:56', status: '正常' },
      { id: 'U4', name: '张阿姨', account: 'zhang.ayi', role: '老人账号', org: '西湖社区', lastLogin: '今天 09:20', status: '正常' },
      { id: 'U5', name: '林女士', account: 'lin.xiaomei', role: '子女账号', org: '个人账号', lastLogin: '今天 09:05', status: '正常' },
      { id: 'U6', name: '赵建国', account: 'zhao.jianguo', role: '老人账号', org: '湖滨街道', lastLogin: '昨天 20:04', status: '待激活' }
    ],
    roles: [
      { name: '老人账号', description: '查看本人健康、服务和求助', users: '486', permissions: '12', icon: 'heart' },
      { name: '子女账号', description: '只看已绑定且已授权的老人', users: '742', permissions: '18', icon: 'user' },
      { name: '工作人员', description: '处理随访、工单和紧急事件', users: '86', permissions: '34', icon: 'staff' },
      { name: '社区管理员', description: '所属社区的运营与监督', users: '28', permissions: '46', icon: 'building' },
      { name: '系统管理员', description: '平台配置、权限与审计', users: '6', permissions: '58', icon: 'shield' }
    ],
    orgs: [
      { id: 'C01', name: '西湖社区', type: '社区', area: '杭州市 · 西湖区', status: '运营中', people: 18, elder: '3,860' },
      { id: 'C02', name: '湖滨街道社区', type: '社区', area: '杭州市 · 上城区', status: '运营中', people: 12, elder: '2,148' },
      { id: 'I01', name: '乐龄照护中心', type: '养老机构', area: '杭州市 · 拱墅区', status: '合作中', people: 31, elder: '426' },
      { id: 'I02', name: '暖阳护理机构', type: '养老机构', area: '杭州市 · 西湖区', status: '合作中', people: 24, elder: '286' }
    ],
    dictionaries: [
      { id: 'D1', name: '服务类型', code: 'service_type', count: 12, status: '已启用' },
      { id: 'D2', name: '工单状态', code: 'order_status', count: 8, status: '已启用' },
      { id: 'D3', name: '事件等级', code: 'event_level', count: 3, status: '已启用' },
      { id: 'D4', name: '事件状态', code: 'event_status', count: 8, status: '已启用' },
      { id: 'D5', name: '健康风险等级', code: 'risk_level', count: 4, status: '已启用' },
      { id: 'D6', name: '关系类型', code: 'relation_type', count: 6, status: '已启用' },
      { id: 'D7', name: '通知渠道', code: 'notify_channel', count: 3, status: '已启用' }
    ],
    rules: [
      { id: 'R1', name: '血压异常预警', description: '收缩压 ≥ 140 或舒张压 ≥ 90 mmHg', version: 'v2.1', status: '已发布', history: [{ version: 'v2.0', status: '已停用', at: '11-02 09:00' }] },
      { id: 'R2', name: '血糖异常预警', description: '空腹血糖 ≥ 7.0 mmol/L', version: 'v1.4', status: '已发布', history: [] },
      { id: 'R3', name: '连续未随访提醒', description: '超过计划日期 7 天未完成随访', version: 'v1.2', status: '待发布', history: [{ version: 'v1.1', status: '已发布', at: '10-18 11:00' }] },
      { id: 'R4', name: '紧急求助升级', description: '事件 5 分钟未受理自动升级社区', version: 'v2.0', status: '已发布', history: [] }
    ],
    audits: [
      { id: 1, time: '12-08 10:26', action: '修改血压异常预警规则', operator: '系统管理员', target: '健康规则 / v2.1', result: '成功', tone: 'green' },
      { id: 2, time: '12-08 09:52', action: '查看家属绑定申请', operator: '陈晓梅', target: '西湖社区 / 2 条待审核', result: '成功', tone: 'green' },
      { id: 3, time: '12-08 08:41', action: '尝试查看未授权原始体征', operator: '系统管理员', target: '老人档案 / 张阿姨', result: '已拦截', tone: 'danger' }
    ],
    exports: []
  }
}

function normalizeSeed(data) {
  // 子女端需要至少一位已授权老人，待审核申请另留一条，方便社区端演示审核。
  const active = data.bindings?.find((item) => item.id === 'B001')
  if (active && active.status === '待审核' && !active.reviewer) {
    active.status = '已生效'
    active.reviewer = '陈晓梅'
    active.reviewedAt = '12-02 11:06'
    active.expires = '2027-06-30'
  }
  return data
}

function loadState() {
  try {
    const raw = sessionStorage.getItem(STORAGE_KEY)
    if (!raw) return normalizeSeed(seed())
    const parsed = JSON.parse(raw)
    if (parsed?.version !== 1 || !Array.isArray(parsed.orders) || !Array.isArray(parsed.elders)) return normalizeSeed(seed())
    return parsed
  } catch {
    return normalizeSeed(seed())
  }
}

/** 真实后端模式下不要先铺一份假数据，否则会把库里的记录盖住。 */
function emptyState() {
  const data = seed()
  data.elders = []
  data.vitals = {}
  data.bindings = []
  data.followups = []
  data.orders = []
  data.events = []
  data.notices = []
  data.selectedElderId = ''
  data.selfElderId = ''
  return data
}

function sqlTime(value) {
  const text = String(value || '').trim()
  if (!text) return ''
  const normalized = text.replace('T', ' ')
  return normalized.length === 16 ? `${normalized}:00` : normalized
}

const ORDER_RANK = ['待确认', '服务中', '已接单', '待接单', '待派单', '待评估', '待评价', '未完成', '投诉处理中']

export const useCareLoopStore = defineStore('careLoop', () => {
  const state = ref(USE_MOCK ? loadState() : emptyState())

  watch(state, (value) => {
    if (!USE_MOCK) return
    try {
      sessionStorage.setItem(STORAGE_KEY, JSON.stringify(value))
    } catch {
      /* 会话存储不可用时只保留内存态，避免演示中断 */
    }
  }, { deep: true })

  function applyRemote(data) {
    const vitals = {}
    state.value.elders = (data.elders || []).map((item) => {
      vitals[item.id] = item.vitals || []
      return {
        id: item.id, name: item.name, gender: item.gender, age: item.age, community: item.community,
        address: item.address || '无查看权限', phone: '无查看权限', risk: item.risk, relation: '',
        measure: item.lastCheck || '', task: ''
      }
    })
    state.value.vitals = vitals
    state.value.bindings = data.bindings || []
    state.value.followups = (data.followups || []).map((item) => ({
      id: String(item.id), elderId: item.elderId, metric: item.metric, value: String(item.value),
      ruleVersion: item.ruleVersion || '', level: item.level, status: item.status, owner: item.owner || '',
      due: item.due || '', timeline: item.timeline || [], records: []
    }))
    state.value.orders = (data.orders || []).map((item) => ({
      id: item.id, elderId: item.elderId, type: item.type, priority: item.priority || '常规', status: item.status,
      assignee: item.assignee || '', expectAt: item.expectAt || '', creator: item.creator || '',
      note: item.note || '', resultNote: '', failReason: '', rating: 0, ratingNote: '', complaint: '',
      timeline: item.timeline || []
    }))
    state.value.events = (data.events || []).map((item) => ({
      id: item.id, elderId: item.elderId, level: item.level, status: item.status, situation: item.situation || item.typeName,
      assignee: '', resultNote: '', closeReason: '', safeReason: '', familyNotified: true, contactedElder: false,
      retrospective: '', timeline: item.timeline || []
    }))
    state.value.selectedElderId = data.selectedElderId || ''
    state.value.selfElderId = data.selfElderId || ''
    state.value.staffOptions = data.staff || []
    state.value.updatedAt = data.updatedAt || formatNow()
    state.value.notices = state.value.followups.slice(0, 4).map((item) => ({
      id: `F${item.id}`, audience: 'family', elderId: item.elderId, title: `${item.metric}随访`,
      detail: item.timeline.at(-1)?.detail || item.status, time: item.timeline.at(-1)?.at || item.due,
      read: false, tone: 'teal', icon: 'heart', relatedId: item.id
    }))
  }

  async function hydrate() {
    if (USE_MOCK) return
    applyRemote(await careApi.workspace())
  }

  function remoteError(error) {
    return { ok: false, message: error?.message || '请求失败' }
  }

  const elders = computed(() => state.value.elders)
  const bindings = computed(() => state.value.bindings)
  const followups = computed(() => state.value.followups)
  const orders = computed(() => state.value.orders)
  const events = computed(() => state.value.events)
  const notices = computed(() => state.value.notices)
  const users = computed(() => state.value.users)
  const rules = computed(() => state.value.rules)
  const dictionaries = computed(() => state.value.dictionaries)
  const audits = computed(() => state.value.audits)
  const orgs = computed(() => state.value.orgs)
  const roles = computed(() => state.value.roles)
  const updatedAt = computed(() => state.value.updatedAt)
  const filters = computed(() => state.value.filters)
  const selectedElderId = computed(() => state.value.selectedElderId)

  function touch() {
    state.value.updatedAt = formatNow()
  }

  function elderById(id) {
    return state.value.elders.find((item) => item.id === id) || null
  }

  function elderName(id) {
    return elderById(id)?.name || '老人'
  }

  function pushNotice(payload) {
    state.value.notices.unshift({
      id: `N${Date.now()}`,
      read: false,
      tone: 'teal',
      icon: 'bell',
      time: formatNow(),
      elderId: '',
      relatedId: '',
      ...payload
    })
  }

  function pushAudit(payload) {
    state.value.audits.unshift({
      id: Date.now(),
      time: formatNow(),
      result: '成功',
      tone: 'green',
      ...payload
    })
  }

  function timeline(target, title, detail, actor) {
    target.timeline.push({ at: formatNow(), title, detail, actor })
  }

  const activeBindings = computed(() => state.value.bindings.filter((item) => item.status === '已生效' && item.familyName === FAMILY_NAME))
  const selectedElder = computed(() => elderById(state.value.selectedElderId) || elderById(SELF_ELDER_ID))

  function setSelectedElder(id) {
    const allowed = activeBindings.value.some((item) => item.elderId === id)
    if (!allowed) return { ok: false, message: '只能切换已经绑定并生效的老人' }
    state.value.selectedElderId = id
    touch()
    return { ok: true }
  }

  function bindingOf(elderId, familyName = FAMILY_NAME) {
    return state.value.bindings.find((item) => item.elderId === elderId && item.familyName === familyName) || null
  }

  /**
   * 字段权限：无权限时返回明确文案，不用空白冒充“没有这项资料”。
   * 系统管理员默认不看住址、电话和原始体征。
   */
  function fieldText(elderId, field, role) {
    const elder = elderById(elderId)
    if (!elder) return '无查看权限'
    const sensitive = field === 'address' || field === 'phone' || field === 'raw'
    if (!sensitive) return elder[field] || ''
    if (role === 'elder' && elderId === SELF_ELDER_ID) {
      if (field === 'raw') return '本人可查看最近一次测量摘要'
      return elder[field]
    }
    if (role === 'system') return '无查看权限'
    if (role === 'family') {
      const binding = bindingOf(elderId)
      const need = field === 'address' ? '住址' : field === 'phone' ? '电话' : '原始体征'
      if (!binding || binding.status !== '已生效' || !binding.scopes.includes(need)) return '无查看权限'
      return field === 'raw' ? '已授权查看原始体征' : elder[field]
    }
    if (role === 'staff' || role === 'community') return field === 'raw' ? '岗位授权可查看本次异常指标' : elder[field]
    return '无查看权限'
  }

  function vitalsOf(elderId) {
    return state.value.vitals[elderId] || state.value.vitals.E1003 || []
  }

  function noticesFor(audience, elderId) {
    return state.value.notices.filter((item) => item.audience === audience && (!elderId || !item.elderId || item.elderId === elderId))
  }

  function markNoticeRead(id) {
    const notice = state.value.notices.find((item) => item.id === id)
    if (!notice) return
    notice.read = true
    touch()
  }

  function primaryFollowup(elderId) {
    const list = state.value.followups.filter((item) => !elderId || item.elderId === elderId)
    return list.find((item) => !['已完成', '已关闭'].includes(item.status)) || list[0] || null
  }

  function primaryOrder(elderId) {
    const list = state.value.orders.filter((item) => item.elderId === elderId)
    for (const status of ORDER_RANK) {
      const hit = list.find((item) => item.status === status)
      if (hit) return hit
    }
    return list[0] || null
  }

  function openEvent(elderId) {
    return state.value.events.find((item) => item.elderId === elderId && !['已结案', '误报'].includes(item.status)) || null
  }

  async function submitFollowup(id, form, actor = '王老师') {
    if (!USE_MOCK) {
      try {
        const data = await careApi.submitFollowup(id, {
          note: form.note, refer: form.refer, retest: form.retest, retestAt: form.retestAt,
          referralTo: form.refer === '是' ? '社区卫生服务中心' : ''
        })
        await hydrate()
        return { ok: true, message: data.message }
      } catch (error) { return remoteError(error) }
    }
    const task = state.value.followups.find((item) => item.id === id)
    if (!task) return { ok: false, message: '没有找到这条随访' }
    if (['已完成', '已关闭'].includes(task.status)) return { ok: false, message: '该随访已关闭，请刷新列表' }
    if (!form?.note?.trim()) return { ok: false, message: '请填写处理备注' }
    if (form.retest === '是' && !form.retestAt) return { ok: false, message: '请填写复测时间' }
    task.records.push({ ...form, at: formatNow(), actor })
    const resultText = `${form.channel} / ${form.result}`
    timeline(task, '提交随访记录', resultText, actor)
    if (form.result === '未接通' || form.result === '需要家属协助') task.status = '联系中'
    else if (form.refer === '是') task.status = '转介中'
    else if (form.retest === '是') task.status = '待复测'
    else task.status = '已完成'
    if (form.retest === '是') timeline(task, '安排复测', form.retestAt, actor)
    if (form.refer === '是') timeline(task, '转介', '转介社区卫生服务中心', actor)
    pushNotice({
      audience: 'family', elderId: task.elderId, relatedId: task.id, icon: 'heart', tone: 'teal',
      title: '随访有新的进展', detail: `${elderName(task.elderId)} · ${task.metric} · ${task.status}`
    })
    pushNotice({
      audience: 'elder', elderId: task.elderId, relatedId: task.id, icon: 'heart', tone: 'teal',
      title: '工作人员已记录随访', detail: task.status === '待复测' ? `复测时间 ${form.retestAt}` : task.status
    })
    pushAudit({ action: '提交随访记录', operator: actor, target: `${task.id} / ${elderName(task.elderId)}`, result: task.status })
    touch()
    return { ok: true, message: `已记录 ${task.id}，当前状态：${task.status}` }
  }

  async function createOrder({ elderId, type, expectAt, note, creator }) {
    if (!USE_MOCK) {
      try {
        const data = await careApi.createOrder({
          elderId, serviceType: type, priority: '常规', note, scheduledTime: sqlTime(expectAt),
          requestKey: crypto.randomUUID().replace(/-/g, '')
        })
        await hydrate()
        return { ok: true, message: data.message, id: data.id }
      } catch (error) { return remoteError(error) }
    }
    if (!type || !expectAt) return { ok: false, message: '请选择服务类型和期望时间' }
    const id = `SO${Date.now().toString().slice(-8)}`
    state.value.orders.unshift({
      id, elderId, type, priority: '普通', status: '待评估', assignee: '', expectAt,
      creator, note: note?.trim() || '无补充说明', resultNote: '', failReason: '',
      rating: 0, ratingNote: '', complaint: '',
      timeline: [{ at: formatNow(), title: '提交需求', detail: note?.trim() || type, actor: creator }]
    })
    pushNotice({ audience: 'community', elderId, relatedId: id, icon: 'service', tone: 'amber', title: '新的服务需求', detail: `${elderName(elderId)} · ${type}` })
    pushAudit({ action: '提交服务需求', operator: creator, target: `${id} / ${type}` })
    touch()
    return { ok: true, message: `需求已提交，编号 ${id}，等待社区评估`, id }
  }

  async function reviewOrder(id, { decision, assignee, priority, reason, actor = '陈晓梅' }) {
    if (!USE_MOCK) {
      const staffId = (state.value.staffOptions || []).find((item) => item.name === assignee || item.id === assignee)?.id || assignee || ''
      try {
        if (decision === 'reject') {
          const data = await careApi.orderAction(id, { action: 'CANCEL', note: reason || '社区驳回需求' })
          await hydrate()
          return { ok: true, message: data.message }
        }
        if (decision === 'approve') {
          await careApi.orderAction(id, { action: 'APPROVE', note: reason || '社区评估通过' })
          if (staffId) await careApi.orderAction(id, { action: 'DISPATCH', note: '按评估结果派单', staffId })
          await hydrate()
          return { ok: true, message: staffId ? '已评估并派单' : '已评估，等待派单' }
        }
        if (decision === 'assign') {
          const data = await careApi.orderAction(id, { action: 'REASSIGN', note: reason || '社区改派', staffId })
          await hydrate()
          return { ok: true, message: data.message }
        }
        return { ok: false, message: '无法识别的操作' }
      } catch (error) { return remoteError(error) }
    }
    const order = state.value.orders.find((item) => item.id === id)
    if (!order) return { ok: false, message: '没有找到这张工单' }
    if (decision === 'reject') {
      if (order.status !== '待评估') return { ok: false, message: '只有待评估的需求可以驳回' }
      if (!reason?.trim()) return { ok: false, message: '驳回必须填写原因' }
      order.status = '已驳回'
      timeline(order, '驳回需求', reason.trim(), actor)
    } else if (decision === 'approve') {
      if (order.status !== '待评估') return { ok: false, message: '当前状态不能重复评估' }
      order.priority = priority || order.priority
      order.status = '待派单'
      timeline(order, '社区评估通过', `优先级 ${order.priority}`, actor)
      if (assignee) {
        order.assignee = assignee
        order.status = '待接单'
        timeline(order, '派单', `指派 ${assignee}`, actor)
      }
    } else if (decision === 'assign') {
      if (!['待派单', '待接单', '已接单'].includes(order.status)) return { ok: false, message: '当前状态不能改派' }
      if (!assignee) return { ok: false, message: '请选择工作人员' }
      if (!reason?.trim()) return { ok: false, message: '改派必须填写原因' }
      order.assignee = assignee
      order.status = '待接单'
      timeline(order, '改派', `${reason.trim()} → ${assignee}`, actor)
    } else {
      return { ok: false, message: '无法识别的操作' }
    }
    pushNotice({ audience: 'family', elderId: order.elderId, relatedId: order.id, icon: 'service', title: '服务进度更新', detail: `${order.type} · ${order.status}` })
    pushNotice({ audience: 'staff', elderId: order.elderId, relatedId: order.id, icon: 'service', tone: 'amber', title: '工单待处理', detail: `${order.id} · ${order.status}` })
    pushAudit({ action: '审核服务工单', operator: actor, target: `${order.id} / ${order.status}` })
    touch()
    return { ok: true, message: `${order.id} 已更新为${order.status}` }
  }

  async function staffOrder(id, action, payload = {}, actor = '王老师') {
    if (!USE_MOCK) {
      const mapped = { accept: 'ACCEPT', reject: 'REJECT', start: 'START', complete: 'COMPLETE', fail: 'UNREACHABLE' }[action]
      if (!mapped) return { ok: false, message: '当前后端没有这个工单动作' }
      try {
        const data = await careApi.orderAction(id, { action: mapped, note: payload.note || payload.reason || '工作人员处理工单', staffId: '' })
        await hydrate()
        return { ok: true, message: data.message }
      } catch (error) { return remoteError(error) }
    }
    const order = state.value.orders.find((item) => item.id === id)
    if (!order) return { ok: false, message: '没有找到这张工单' }
    if (action === 'accept') {
      if (order.status !== '待接单') return { ok: false, message: '当前状态不能接单，请刷新' }
      order.status = '已接单'
      timeline(order, '接单', '工作人员确认接受任务', actor)
    } else if (action === 'reject') {
      if (order.status !== '待接单') return { ok: false, message: '当前状态不能拒单' }
      if (!payload.reason?.trim()) return { ok: false, message: '拒单必须填写原因' }
      order.assignee = ''
      order.status = '待派单'
      timeline(order, '拒单', payload.reason.trim(), actor)
    } else if (action === 'start') {
      if (order.status !== '已接单') return { ok: false, message: '请先接单再开始服务' }
      order.status = '服务中'
      timeline(order, '开始服务', order.expectAt, actor)
    } else if (action === 'complete') {
      if (order.status !== '服务中') return { ok: false, message: '只有服务中的工单可以提交结果' }
      if (!payload.note?.trim()) return { ok: false, message: '请填写服务结果' }
      order.resultNote = payload.note.trim()
      order.status = '待确认'
      timeline(order, '提交服务结果', order.resultNote, actor)
      pushNotice({ audience: 'elder', elderId: order.elderId, relatedId: order.id, icon: 'check', title: '请确认服务是否完成', detail: order.type })
      pushNotice({ audience: 'family', elderId: order.elderId, relatedId: order.id, icon: 'check', title: '请确认服务是否完成', detail: `${elderName(order.elderId)} · ${order.type}` })
    } else if (action === 'fail') {
      if (!['服务中', '已接单'].includes(order.status)) return { ok: false, message: '当前状态不能标记未完成' }
      if (!payload.reason?.trim()) return { ok: false, message: '请填写未完成原因' }
      order.failReason = payload.reason.trim()
      order.status = '未完成'
      timeline(order, '无法完成', order.failReason, actor)
    } else {
      return { ok: false, message: '无法识别的操作' }
    }
    pushAudit({ action: '处理服务工单', operator: actor, target: `${order.id} / ${order.status}` })
    touch()
    return { ok: true, message: `${order.id} 当前状态：${order.status}` }
  }

  async function confirmOrder(id, { by, ok: passed, reason }) {
    if (!USE_MOCK) {
      if (!passed) return { ok: false, message: '服务确认后工单即为已完成。若未完成，请联系社区改派，不要在本地改状态。' }
      try {
        const data = await careApi.orderAction(id, { action: 'CONFIRM', note: reason || `${by}确认服务完成` })
        await hydrate()
        return { ok: true, message: data.message }
      } catch (error) { return remoteError(error) }
    }
    const order = state.value.orders.find((item) => item.id === id)
    if (!order) return { ok: false, message: '没有找到这张工单' }
    if (order.status !== '待确认') return { ok: false, message: '服务结果尚未提交，暂时不能确认' }
    if (!passed && !reason?.trim()) return { ok: false, message: '请填写未完成原因' }
    if (passed) {
      order.status = '待评价'
      timeline(order, '确认完成', `${by}确认服务已完成`, by)
    } else {
      order.status = '未完成'
      order.failReason = reason.trim()
      timeline(order, '确认未完成', reason.trim(), by)
    }
    pushAudit({ action: '确认服务结果', operator: by, target: `${order.id} / ${order.status}` })
    touch()
    return { ok: true, message: passed ? '已确认完成，可以继续评价' : '已记录未完成' }
  }

  async function feedbackOrder(id, { by, kind, note, score }) {
    if (!USE_MOCK) {
      return { ok: false, message: '评价已记录在确认说明里。独立评分表尚未接到五端页面。' }
    }
    const order = state.value.orders.find((item) => item.id === id)
    if (!order) return { ok: false, message: '没有找到这张工单' }
    if (!note?.trim()) return { ok: false, message: '请填写反馈内容' }
    if (kind === '投诉') {
      order.complaint = note.trim()
      order.status = order.status === '待评价' ? '投诉处理中' : order.status
      timeline(order, '提交投诉', note.trim(), by)
    } else {
      if (!['待评价', '已完成'].includes(order.status)) return { ok: false, message: '服务确认后才能评价' }
      order.rating = Number(score) || 5
      order.ratingNote = note.trim()
      order.status = '已完成'
      timeline(order, '提交评价', `${order.rating} 分 · ${note.trim()}`, by)
    }
    pushAudit({ action: kind === '投诉' ? '提交投诉' : '提交服务评价', operator: by, target: order.id })
    touch()
    return { ok: true, message: kind === '投诉' ? '投诉已提交，社区会处理' : '感谢你的评价' }
  }

  async function createEmergency({ elderId, situation, actor }) {
    if (!USE_MOCK) {
      try {
        const data = await careApi.createEvent({ elderId, situation })
        await hydrate()
        return { ok: true, message: data.message, id: data.id }
      } catch (error) { return remoteError(error) }
    }
    if (!situation) return { ok: false, message: '请选择当前情况' }
    const exists = openEvent(elderId)
    if (exists) return { ok: false, message: `已有未结案求助 ${exists.id}` }
    const id = `EV${Date.now().toString().slice(-8)}`
    state.value.events.unshift({
      id, elderId, level: '紧急', status: '待受理', situation, assignee: '',
      resultNote: '', closeReason: '', safeReason: '', familyNotified: true,
      contactedElder: false, retrospective: '',
      timeline: [
        { at: formatNow(), title: '发起紧急求助', detail: situation, actor },
        { at: formatNow(), title: '通知授权家属和社区', detail: '模拟通知已生成', actor: '系统' }
      ]
    })
    pushNotice({ audience: 'staff', elderId, relatedId: id, icon: 'alert', tone: 'red', title: '紧急求助待受理', detail: `${elderName(elderId)} · ${situation}` })
    pushNotice({ audience: 'family', elderId, relatedId: id, icon: 'alert', tone: 'red', title: '老人发起了紧急求助', detail: situation })
    pushNotice({ audience: 'community', elderId, relatedId: id, icon: 'alert', tone: 'red', title: '紧急事件待监督', detail: id })
    pushAudit({ action: '上报紧急事件', operator: actor, target: id, tone: 'danger', result: '待受理' })
    touch()
    return { ok: true, message: `求助已提交，编号 ${id}`, id }
  }

  async function actEvent(id, action, payload = {}, actor = '王老师') {
    if (!USE_MOCK) {
      const mapped = { accept: 'ACCEPT', dispatch: 'DISPATCH', arrive: 'ARRIVE', handle: 'CLOSE', close: 'CLOSE', false: 'FALSE_ALARM', safe: 'FALSE_ALARM' }[action]
      if (!mapped) return { ok: false, message: '这个事件动作还没有对应的后端接口' }
      try {
        const staffId = (state.value.staffOptions || []).find((item) => item.name === payload.assignee || item.id === payload.assignee)?.id || payload.assignee || ''
        const data = await careApi.eventAction(id, { action: mapped, note: payload.note || payload.reason || '事件处置', staffId })
        await hydrate()
        return { ok: true, message: data.message }
      } catch (error) { return remoteError(error) }
    }
    const event = state.value.events.find((item) => item.id === id)
    if (!event) return { ok: false, message: '没有找到这个事件' }
    if (['已结案', '误报'].includes(event.status) && action !== 'review') {
      return { ok: false, message: '事件已关闭' }
    }
    if (action === 'accept') {
      if (event.status !== '待受理') return { ok: false, message: '当前状态不能受理' }
      event.status = '已受理'
      event.contactedElder = true
      timeline(event, '受理', '工作人员已受理并联系老人', actor)
    } else if (action === 'dispatch') {
      if (event.status !== '已受理') return { ok: false, message: '请先受理再派遣' }
      if (!payload.assignee) return { ok: false, message: '请选择处置人员' }
      event.assignee = payload.assignee
      event.status = '已派遣'
      timeline(event, '派遣', payload.assignee, actor)
    } else if (action === 'arrive') {
      if (event.status !== '已派遣') return { ok: false, message: '请先派遣再记录到场' }
      event.status = '已到场'
      timeline(event, '到场', payload.note?.trim() || '已到达老人身边', actor)
    } else if (action === 'handle') {
      if (!['已到场', '处置中'].includes(event.status)) return { ok: false, message: '到场后才能填写处置' }
      if (!payload.note?.trim()) return { ok: false, message: '请填写处置结果' }
      event.resultNote = payload.note.trim()
      event.status = '待结案'
      timeline(event, '现场处置', event.resultNote, actor)
    } else if (action === 'close') {
      if (event.status !== '待结案') return { ok: false, message: '请先完成处置再结案' }
      if (!event.contactedElder || !event.familyNotified || !event.resultNote) {
        return { ok: false, message: '结案前需要已联系老人、已通知家属并填写处置结果' }
      }
      if (!payload.reason?.trim()) return { ok: false, message: '请填写结案原因' }
      event.closeReason = payload.reason.trim()
      event.status = '已结案'
      timeline(event, '结案', event.closeReason, actor)
    } else if (action === 'false') {
      if (!payload.reason?.trim()) return { ok: false, message: '误报必须填写原因' }
      event.status = '误报'
      event.safeReason = payload.reason.trim()
      timeline(event, '标记误报', payload.reason.trim(), actor)
    } else if (action === 'safe') {
      if (!payload.reason?.trim()) return { ok: false, message: '请填写“我已安全”的说明' }
      event.safeReason = payload.reason.trim()
      event.status = '误报'
      timeline(event, '老人确认已安全', payload.reason.trim(), actor)
    } else if (action === 'level') {
      if (!payload.level) return { ok: false, message: '请选择事件等级' }
      event.level = payload.level
      timeline(event, '调整等级', payload.level, actor)
    } else if (action === 'review') {
      if (event.status !== '已结案' && event.status !== '误报') return { ok: false, message: '结案后才能复盘' }
      if (!payload.note?.trim()) return { ok: false, message: '请填写复盘说明' }
      event.retrospective = payload.note.trim()
      timeline(event, '复盘', payload.note.trim(), actor)
    } else if (action === 'notify') {
      event.familyNotified = true
      timeline(event, '再次通知家属', '已向授权家属发送摘要', actor)
      pushNotice({ audience: 'family', elderId: event.elderId, relatedId: event.id, icon: 'alert', tone: 'red', title: '紧急事件进展', detail: `${event.id} · ${event.status}` })
    } else {
      return { ok: false, message: '无法识别的操作' }
    }
    pushNotice({ audience: 'family', elderId: event.elderId, relatedId: event.id, icon: 'alert', tone: 'red', title: '紧急事件有更新', detail: `${event.id} · ${event.status}` })
    pushAudit({ action: '处置紧急事件', operator: actor, target: `${event.id} / ${event.status}`, tone: event.status === '误报' ? 'danger' : 'green' })
    touch()
    return { ok: true, message: `${event.id} 当前状态：${event.status}` }
  }

  async function requestBinding({ elderCode, relation, scopes, familyName = FAMILY_NAME }) {
    if (!USE_MOCK) {
      try {
        const data = await careApi.requestBinding({ elderId: elderCode, relation, scopes })
        await hydrate()
        return { ok: true, message: data.message, id: data.id }
      } catch (error) { return remoteError(error) }
    }
    const elder = state.value.elders.find((item) => item.id === elderCode || item.name === elderCode)
    if (!elder) return { ok: false, message: '没有找到这个老人编号，请核对后重试' }
    const exists = state.value.bindings.find((item) => item.elderId === elder.id && item.familyName === familyName && ['待审核', '已生效'].includes(item.status))
    if (exists) return { ok: false, message: exists.status === '已生效' ? '已经绑定这位老人' : '已有待审核的绑定申请' }
    if (!relation) return { ok: false, message: '请选择关系' }
    const id = `B${Date.now().toString().slice(-6)}`
    state.value.bindings.unshift({
      id, elderId: elder.id, familyName, relation, scopes: scopes?.length ? scopes : ['健康摘要'],
      status: '待审核', reviewer: '', reviewedAt: '', expires: '', revokedAt: '', revokeReason: '', appliedAt: formatNow()
    })
    pushNotice({ audience: 'community', elderId: elder.id, relatedId: id, icon: 'user', title: '新的家属绑定申请', detail: `${familyName} 申请绑定 ${elder.name}` })
    pushAudit({ action: '提交家属绑定', operator: familyName, target: `${elder.name} / ${relation}` })
    touch()
    return { ok: true, message: `绑定申请已提交，编号 ${id}` }
  }

  async function reviewBinding(id, { pass, reason, expires, actor = '陈晓梅' }) {
    if (!USE_MOCK) {
      try {
        const data = await careApi.reviewBinding(id, { pass: pass ? 'true' : 'false', reason: reason || '', expires: expires || '' })
        await hydrate()
        return { ok: true, message: data.message }
      } catch (error) { return remoteError(error) }
    }
    const binding = state.value.bindings.find((item) => item.id === id)
    if (!binding) return { ok: false, message: '没有找到这条绑定申请' }
    if (binding.status !== '待审核') return { ok: false, message: '这条申请已经处理过' }
    if (!pass && !reason?.trim()) return { ok: false, message: '驳回必须填写原因' }
    binding.reviewer = actor
    binding.reviewedAt = formatNow()
    if (pass) {
      binding.status = '已生效'
      binding.expires = expires || '2027-06-30'
      // 授权范围保持申请时的勾选，社区端不能在这里扩大到住址和电话。
      binding.scopes = binding.scopes.filter((item) => ['健康摘要', '告警通知', '服务协同'].includes(item))
      if (!binding.scopes.length) binding.scopes = ['健康摘要']
    } else {
      binding.status = '已驳回'
      binding.revokeReason = reason.trim()
    }
    pushNotice({
      audience: 'family', elderId: binding.elderId, relatedId: binding.id, icon: 'user',
      title: pass ? '绑定申请已通过' : '绑定申请未通过',
      detail: `${elderName(binding.elderId)} · ${binding.status}`
    })
    pushAudit({ action: '审核家属绑定', operator: actor, target: `${binding.id} / ${binding.status}` })
    touch()
    return { ok: true, message: pass ? '绑定已生效' : '已驳回该申请' }
  }

  async function revokeBinding(id, reason, actor = '陈晓梅') {
    if (!USE_MOCK) {
      try {
        const data = await careApi.revokeBinding(id, reason)
        await hydrate()
        return { ok: true, message: data.message }
      } catch (error) { return remoteError(error) }
    }
    const binding = state.value.bindings.find((item) => item.id === id)
    if (!binding || binding.status !== '已生效') return { ok: false, message: '只能撤销已生效的绑定' }
    if (!reason?.trim()) return { ok: false, message: '请填写撤销原因' }
    binding.status = '已取消'
    binding.revokedAt = formatNow()
    binding.revokeReason = reason.trim()
    if (state.value.selectedElderId === binding.elderId) {
      const next = state.value.bindings.find((item) => item.status === '已生效' && item.familyName === binding.familyName)
      state.value.selectedElderId = next?.elderId || SELF_ELDER_ID
    }
    pushAudit({ action: '撤销家属授权', operator: actor, target: `${binding.id} / ${reason.trim()}` })
    touch()
    return { ok: true, message: '授权已撤销' }
  }

  function toggleUser(id, actor = '系统管理员') {
    const user = state.value.users.find((item) => item.id === id)
    if (!user) return { ok: false, message: '没有找到这个账号' }
    if (user.role === '系统管理员') return { ok: false, message: '不能在演示里停用系统管理员' }
    const next = user.status === '正常' ? '已停用' : '正常'
    const previous = user.status
    user.status = next
    pushAudit({ action: next === '已停用' ? '停用账号' : '启用账号', operator: actor, target: `${user.account}：${previous} → ${next}` })
    touch()
    return { ok: true, message: `${user.name} 已${next === '已停用' ? '停用' : '启用'}` }
  }

  function createUser(form, actor = '系统管理员') {
    if (!form?.name?.trim() || !form?.account?.trim() || !form?.role) return { ok: false, message: '请填写姓名、账号和角色' }
    if (state.value.users.some((item) => item.account === form.account.trim())) return { ok: false, message: '账号已存在' }
    state.value.users.unshift({
      id: `U${Date.now().toString().slice(-6)}`,
      name: form.name.trim(),
      account: form.account.trim(),
      role: form.role,
      org: form.org || '西湖社区',
      lastLogin: '尚未登录',
      status: '待激活'
    })
    pushAudit({ action: '创建账号', operator: actor, target: `${form.account.trim()} / ${form.role}` })
    touch()
    return { ok: true, message: '账号已创建，状态为待激活。自助注册不能获得这个权限。' }
  }

  function reviseRule(id, description, actor = '系统管理员') {
    const rule = state.value.rules.find((item) => item.id === id)
    if (!rule) return { ok: false, message: '没有找到这条规则' }
    if (!description?.trim()) return { ok: false, message: '请填写规则说明' }
    const [major, minor] = String(rule.version).replace('v', '').split('.').map((item) => Number(item) || 0)
    const nextVersion = `v${major}.${minor + 1}`
    rule.history.push({ version: rule.version, status: rule.status, at: formatNow(), description: rule.description })
    rule.description = description.trim()
    rule.version = nextVersion
    rule.status = '待发布'
    pushAudit({ action: '调整健康规则', operator: actor, target: `${rule.name}：生成 ${nextVersion}，历史异常仍引用旧版本` })
    touch()
    return { ok: true, message: `已生成 ${nextVersion}，发布前不会改变历史判断` }
  }

  function publishRule(id, actor = '系统管理员') {
    const rule = state.value.rules.find((item) => item.id === id)
    if (!rule) return { ok: false, message: '没有找到这条规则' }
    if (rule.status === '已发布') return { ok: false, message: '这条规则已经发布' }
    rule.status = '已发布'
    pushAudit({ action: '发布健康规则', operator: actor, target: `${rule.name} / ${rule.version}` })
    touch()
    return { ok: true, message: `${rule.version} 已发布` }
  }

  function toggleDict(id, actor = '系统管理员') {
    const dict = state.value.dictionaries.find((item) => item.id === id)
    if (!dict) return { ok: false, message: '没有找到这个字典' }
    // 已被历史记录使用的字典项只停用，不删除。
    dict.status = dict.status === '已启用' ? '已停用' : '已启用'
    pushAudit({ action: '调整数据字典', operator: actor, target: `${dict.name} / ${dict.status}` })
    touch()
    return { ok: true, message: `${dict.name}已${dict.status === '已启用' ? '启用' : '停用'}` }
  }

  function toggleOrg(id, actor = '系统管理员') {
    const org = state.value.orgs.find((item) => item.id === id)
    if (!org) return { ok: false, message: '没有找到这个组织' }
    const previous = org.status
    org.status = org.status === '已停用' ? (org.type === '社区' ? '运营中' : '合作中') : '已停用'
    pushAudit({ action: '调整组织状态', operator: actor, target: `${org.name}：${previous} → ${org.status}` })
    touch()
    return { ok: true, message: `${org.name} 当前为${org.status}` }
  }

  function recordExport({ title, range, fields, actor }) {
    const id = `EX${Date.now().toString().slice(-6)}`
    state.value.exports.unshift({ id, title, range, fields, actor, at: formatNow() })
    pushAudit({ action: '导出社区数据', operator: actor, target: `${title} · ${range}` })
    touch()
    return { ok: true, message: `导出任务 ${id} 已记录。敏感字段默认不包含在文件中。`, id }
  }

  function setFilters(partial) {
    state.value.filters = { ...state.value.filters, ...partial }
    touch()
  }

  const staffTasks = computed(() => {
    const list = []
    state.value.followups.forEach((item) => {
      if (['已完成', '已关闭'].includes(item.status)) return
      list.push({
        id: item.id, type: 'followup', title: `${elderName(item.elderId)} · ${item.metric}`,
        detail: `${item.value} · ${item.level}`, time: item.due, priority: item.level,
        status: item.status, tone: statusTone(item.level) === 'danger' ? 'red' : 'blue', icon: 'health'
      })
    })
    state.value.orders.forEach((item) => {
      if (['已完成', '已驳回', '未完成', '待评价', '投诉处理中'].includes(item.status)) return
      if (!['待接单', '已接单', '服务中', '待确认'].includes(item.status)) return
      list.push({
        id: item.id, type: 'order', title: `${item.type} · ${elderName(item.elderId)}`,
        detail: `${item.expectAt} · ${item.note}`, time: item.expectAt, priority: item.priority,
        status: item.status, tone: 'teal', icon: 'service'
      })
    })
    state.value.events.forEach((item) => {
      if (['已结案', '误报'].includes(item.status)) return
      list.push({
        id: item.id, type: 'event', title: `${elderName(item.elderId)} · ${item.situation}`,
        detail: `${item.level} · ${item.status}`, time: item.timeline[0]?.at || '', priority: item.level,
        status: item.status, tone: 'amber', icon: 'alert'
      })
    })
    return list
  })

  return {
    SELF_ELDER_ID,
    FAMILY_NAME,
    state,
    elders,
    bindings,
    followups,
    orders,
    events,
    notices,
    users,
    rules,
    dictionaries,
    audits,
    orgs,
    roles,
    updatedAt,
    filters,
    selectedElderId,
    selectedElder,
    selfElderId: computed(() => state.value.selfElderId || state.value.selectedElderId || ''),
    activeBindings,
    staffTasks,
    elderById,
    elderName,
    fieldText,
    vitalsOf,
    noticesFor,
    markNoticeRead,
    primaryFollowup,
    primaryOrder,
    openEvent,
    setSelectedElder,
    bindingOf,
    submitFollowup,
    createOrder,
    reviewOrder,
    staffOrder,
    confirmOrder,
    feedbackOrder,
    createEmergency,
    actEvent,
    requestBinding,
    reviewBinding,
    revokeBinding,
    toggleUser,
    createUser,
    reviseRule,
    publishRule,
    toggleDict,
    toggleOrg,
    recordExport,
    setFilters,
    pushAudit,
    hydrate
  }
})
