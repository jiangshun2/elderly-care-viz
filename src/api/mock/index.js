/**
 * ============================================================
 *  Mock 适配器
 *  —— 模拟后端 REST 接口：按「METHOD /path」匹配路由并返回约定响应体
 *  —— 关闭 VITE_USE_MOCK 后本文件不生效，前端自动请求真实后端
 * ============================================================
 */
import * as mock from './data'
import { COMMUNITIES } from './communities'

const eventOverrides = new Map()
const eventHistory = new Map()
const healthOverrides = new Map()
const healthHistory = new Map()
let mockEventRows
let mockStaffRows
let mockOrderRows
let mockElderRows
const orderOverrides = new Map()
const orderHistory = new Map()
const orderRequestKeys = new Map()
const mockCreatedOrderIds = new Set()

function getMockEventRows() {
  if (!mockEventRows) mockEventRows = mock.getEmergencyList(500).list || []
  return mockEventRows
}

function getMockStaffRows() {
  if (!mockStaffRows) mockStaffRows = mock.getStaffList(500).list || []
  return mockStaffRows
}

function getMockOrderRows() {
  if (!mockOrderRows) {
    mockOrderRows = mock.getOrderList(500).list || []
    const seededStatuses = ['待派单', '待接单', '已接单', '服务中', '待确认']
    for (const [index, status] of seededStatuses.entries()) {
      const row = mockOrderRows[index]
      if (row) mockOrderRows[index] = { ...row, priority: row.priority || '常规', note: row.note || '已记录服务需求，按安排提供服务。', scheduledTime: row.scheduledTime || '', status, statusColor: status === '待派单' ? '#f2a63b' : '#3a6ff0', staff: index === 0 ? '待分配' : row.staff }
    }
  }
  return mockOrderRows
}

function getMockElderRows() {
  if (!mockElderRows) mockElderRows = mock.getElderList(500).list || []
  return mockElderRows
}

function orderList(params = {}) {
  const result = { total: 18642 + mockCreatedOrderIds.size, list: getMockOrderRows().slice(0, Number(params.size) || 60).map((row) => ({ ...row, ...(orderOverrides.get(row.id) || {}) })) }
  return filterRows(result, params)
}

function serviceSummary() {
  const summary = mock.getServiceSummary()
  const active = new Set(['待审核','待派单','待接单','已接单','服务中','待确认','待回访'])
  const pendingDelta = [...orderOverrides.entries()].filter(([id]) => !mockCreatedOrderIds.has(id)).reduce((delta, [id, updated]) => {
    const original = getMockOrderRows().find((row) => row.id === id)
    return delta + (Number(active.has(updated.status)) - Number(active.has(original?.status)))
  }, 0)
  const createdPending = [...mockCreatedOrderIds].filter((id) => active.has((orderOverrides.get(id) || getMockOrderRows().find((row) => row.id === id))?.status)).length
  return { ...summary, pending: Math.max(0, summary.pending + pendingDelta + createdPending) }
}

function createMockOrder(config, params) {
  const body = typeof config.data === 'string' ? JSON.parse(config.data || '{}') : (config.data || {})
  const key = String(body.requestKey || '')
  if (key && orderRequestKeys.has(key)) return { id: orderRequestKeys.get(key) }
  const note = String(body.note || '').trim()
  if (note.length < 4 || note.length > 500) throw new Error('需求说明需为 4 至 500 个字符')
  if (!body.requestKey || !body.elderId || !body.serviceType || !['紧急','优先','常规'].includes(body.priority)) throw new Error('请完整填写服务对象、服务类型和优先级')
  if (!['上门护理','康复理疗','慢病管理','助餐助浴','健康体检','精神慰藉','助洁助行','紧急救护'].includes(body.serviceType)) throw new Error('请选择有效的服务类型')
  const elder = getMockElderRows().find((row) => row.id === body.elderId)
  if (!elder || (params.community && params.community !== 'all' && elder.community !== COMMUNITIES.find((c) => c.id === params.community)?.name)) throw new Error('未找到当前授权社区内的老人档案')
  const id = `SO${Date.now().toString(36).toUpperCase()}`
  const time = new Date().toLocaleString('zh-CN', { hour12: false })
  const row = { id, elder: elder.name, type: body.serviceType, priority: body.priority || '常规', note, scheduledTime: body.scheduledTime || '', community: elder.community, staff: '待分配', staffId: '', status: '待审核', statusColor: '#f2a63b', time, duration: 0 }
  getMockOrderRows().unshift(row)
  mockCreatedOrderIds.add(id)
  if (key) orderRequestKeys.set(key, id)
  orderHistory.set(id, [{ action: 'CREATE', fromStatus: '新建', toStatus: '待审核', actor: '演示社工', note, time }])
  return { id }
}

function filterRows(result, params = {}) {
  let list = result.list || []
  if (params.community && params.community !== 'all') {
    const communityName = COMMUNITIES.find((item) => item.id === params.community)?.name
    list = list.filter((row) => row.community === communityName)
  }
  if (params.keyword) {
    const keyword = String(params.keyword).toLowerCase()
    list = list.filter((row) => Object.values(row).some((value) => String(value ?? '').toLowerCase().includes(keyword)))
  }
  return { ...result, total: list.length, list }
}

function eventList(params = {}) {
  const base = getMockEventRows().slice(0, Number(params.size) || 40)
  const list = base.map((row) => ({ ...row, ...(eventOverrides.get(row.id) || {}) }))
  return filterRows({ total: 386, list }, params)
}

function applyMockEventAction(id, config, params) {
  const all = getMockEventRows()
  const current = all.find((row) => row.id === id)
  if (!current) throw new Error('未找到该事件')
  const row = { ...current, ...(eventOverrides.get(id) || {}) }
  const body = typeof config.data === 'string' ? JSON.parse(config.data || '{}') : (config.data || {})
  const note = String(body.note || '').trim()
  if (note.length < 4 || note.length > 500) throw new Error('处理说明需为 4 至 500 个字符')
  const transitions = {
    ACCEPT: ['待响应', '已受理'],
    DISPATCH: ['已受理', '已派单'],
    ARRIVE: ['已派单', '处置中'],
    CLOSE: ['处置中', '已结案'],
    FALSE_ALARM: [['待响应', '已受理'], '误报'],
    DUPLICATE: [['待响应', '已受理'], '重复事件']
  }
  const transition = transitions[body.action]
  const allowed = Array.isArray(transition?.[0]) ? transition[0].includes(row.status) : row.status === transition?.[0]
  if (!allowed) throw new Error('事件状态已变化或当前状态不允许此操作，请刷新后重试')
  const next = transition[1]
  const updated = { status: next, statusColor: next === '已结案' ? '#28a86b' : next === '误报' || next === '重复事件' ? '#98a2b3' : '#3a6ff0', result: note }
  if (body.action === 'DISPATCH') {
    const responder = getMockStaffRows().find((item) => item.id === body.staffId && item.community === row.community)
    if (!responder) throw new Error('请选择本社区的有效服务人员')
    updated.staff = responder.name
  }
  eventOverrides.set(id, updated)
  const history = eventHistory.get(id) || []
  history.push({ action: body.action, fromStatus: row.status, toStatus: next, actor: '演示操作员', staffId: body.staffId || '', note, time: new Date().toLocaleString('zh-CN', { hour12: false }) })
  eventHistory.set(id, history)
  return null
}

/** 待办汇总：与台账使用同一份内存数据，保证红点数与列表一致 */
function todoSummary(params = {}) {
  const activeEventStatuses = ['待响应', '已受理', '已派单', '处置中']
  const activeOrderStatuses = ['待审核', '待派单', '待接单', '已接单', '服务中', '待确认', '待回访']
  const community = params.community && params.community !== 'all' ? params.community : ''
  const events = eventList({ size: 60, community }).list
  const orders = orderList({ size: 60, community }).list
  const emergencyPending = events.filter((row) => activeEventStatuses.includes(row.status)).length
  const ordersPending = orders.filter((row) => activeOrderStatuses.includes(row.status)).length
  return {
    community,
    generatedAt: new Date().toLocaleString('zh-CN', { hour12: false }),
    pending: emergencyPending + ordersPending,
    overdue: 0,
    emergency: {
      pending: emergencyPending,
      overdue: 0,
      unaccepted: events.filter((row) => row.status === '待响应').length
    },
    orders: {
      pending: ordersPending,
      overdue: 0,
      waitingDispatch: orders.filter((row) => row.status === '待派单').length
    },
    followup: { pending: 0, overdue: 0 },
    escalations: { pendingAck: 0 },
    sla: { '紧急': { '受理': 5, '到场': 15 }, '待派单': 30 }
  }
}

/** 路由表：key = "get /api/v1/xxx" */
const routes = {
  // —— 总览 ——
  'get /api/v1/overview/kpi': () => mock.getKpi(),
  'get /api/v1/overview/notices': () => mock.getNotices(),
  'get /api/v1/todo/summary': (p) => todoSummary(p),

  // —— 健康指标 ——
  'get /api/v1/health/summary': () => mock.getHealthSummary(),
  'get /api/v1/health/indicator-trend': (p) => mock.getIndicatorTrend(Number(p.days) || 30),
  'get /api/v1/health/age-profile': () => mock.getAgeProfile(),
  'get /api/v1/health/chronic-disease': () => mock.getChronicDisease(),
  'get /api/v1/health/community-compare': () => mock.getCommunityCompare(),
  'get /api/v1/health/risk-score': () => mock.getRiskScore(),
  'get /api/v1/health/abnormal-list': (p) => {
    const result = mock.getAbnormalList(Number(p.size) || 60)
    return { ...result, list: result.list.map((row, index) => ({ ...row, abnormalId: row.abnormalId || index + 1, followupStatus: '待核实', nextFollowupDate: '', ...(healthOverrides.get(row.abnormalId || index + 1) || {}) })) }
  },

  // —— 服务需求 ——
  'get /api/v1/service/summary': serviceSummary,
  'get /api/v1/service/demand-trend': (p) => mock.getDemandTrend(Number(p.days) || 30),
  'get /api/v1/service/type-rank': () => mock.getServiceTypeRank(),
  'get /api/v1/service/heatmap': () => mock.getServiceHeatmap(),
  'get /api/v1/service/supply-gap': () => mock.getSupplyGap(),
  'get /api/v1/service/satisfaction': () => mock.getSatisfaction(),
  'get /api/v1/service/order-list': orderList,
    'get /api/v1/service/order-candidates': (p) => filterRows({ total: getMockElderRows().length, list: getMockElderRows().map(({ id, name, age, community }) => ({ id, name, age, community })) }, p),

  // —— 紧急事件 ——
  'get /api/v1/emergency/overview': () => mock.getEmergencySummary(),
  'get /api/v1/emergency/type-dist': (p) => mock.getEmergencyTypeDist(Number(p.months) || 6),
  'get /api/v1/emergency/hour-dist': () => mock.getEmergencyHourDist(),
  'get /api/v1/emergency/handle-funnel': () => mock.getHandleFunnel(),
  'get /api/v1/emergency/response-trend': (p) => mock.getEmergencyResponseTrend(Number(p.days) || 30),
  'get /api/v1/emergency/event-list': eventList,

  // —— 服务人员 ——
  'get /api/v1/staff/overview': () => mock.getStaffSummary(),
  'get /api/v1/staff/distribution': () => mock.getStaffDistribution(),
  'get /api/v1/staff/response-time': () => mock.getResponseTime(),
  'get /api/v1/staff/load-satisfaction': () => mock.getLoadSatisfaction(),
  'get /api/v1/staff/skill-radar': () => mock.getSkillRadar(),
  'get /api/v1/staff/staff-list': (p) => filterRows(mock.getStaffList(Number(p.size) || 50), p),

  // —— 老人档案 ——
  'get /api/v1/elder/list': (p) => filterRows(mock.getElderList(Number(p.size) || 60), p),

  // —— 养老服务门户 ——
  'get /api/v1/portal/summary': () => portal.summary(),
  'get /api/v1/portal/institutions': (p) => portal.institutions(p),
  'get /api/v1/portal/courses': (p) => portal.courses(p),
  'get /api/v1/portal/products': (p) => portal.products(p),
  'post /api/v1/portal/institutions': () => portal.apply(),
  'post /api/v1/portal/consultations': () => portal.consult(),
  'post /api/v1/portal/purchases': () => portal.purchase()
}

/** 养老服务门户的演示数据 */
const portal = (() => {
  const cities = [['杭州市', '西湖区'], ['上海市', '杨浦区'], ['北京市', '朝阳区'], ['苏州市', '姑苏区']]
  const institutions = cities.flatMap(([city, district], c) => [0, 1, 2, 3].map((i) => ({
    id: `INS${c}${i}`,
    name: `${city.slice(0, 2)}${['颐养', '康和', '长青', '安和'][i]}${['社区养老服务中心', '老年公寓', '照护中心', '颐养院'][i]}`,
    type: ['民办', '民办非', '公办民营'][i % 3],
    category: ['老年公寓', '社区照料中心', '综合性养老机构', '护理院'][i],
    city,
    district,
    address: `${district}人民路${100 + i * 7}号`,
    beds: 60 + i * 40,
    priceMonth: 2200 + i * 900,
    tags: ['医养结合', '连锁品牌', '适老化改造'].slice(0, 1 + (i % 3)).join(','),
    facilities: '护理床位、康复训练室、营养餐',
    intro: '以医养结合为特色，配备康复训练室与营养膳食，护理团队持证上岗。'
  })))
  const courses = [
    { id: 'EC1001', name: '老年书法入门', category: '文化课程', teacher: '沈墨', schedule: '每周二 09:00-10:30', place: '社区文化活动中心', capacity: 30, enrolled: 21, price: 0, intro: '从永字八法开始，适合零基础学员。' },
    { id: 'EC1002', name: '八段锦与养生', category: '健康课程', teacher: '周医', schedule: '每周一、三 07:30-08:30', place: '社区健康步道', capacity: 40, enrolled: 33, price: 0, intro: '慢病老人可跟练，动作舒缓安全。' },
    { id: 'EC1003', name: '智能手机应用', category: '科技课程', teacher: '吴晓', schedule: '每周四 14:00-15:30', place: '社区数字化教室', capacity: 25, enrolled: 12, price: 0, intro: '微信、视频挂号与生活缴费实操。' }
  ]
  const products = [
    { id: 'HP1001', name: '高钙维生素D片', category: '营养保健', brand: '颐康', price: 128, unit: '瓶', stock: 320, sales: 268, intro: '每片含钙 600mg 与维生素D，60 片装。' },
    { id: 'HP1002', name: '血压计（电子臂式）', category: '康复器械', brand: '康泰', price: 268, unit: '台', stock: 80, sales: 156, intro: '大屏显示、一键测量，含收纳袖带。' },
    { id: 'HP1003', name: '老人防滑洗澡垫', category: '护理用品', brand: '安行', price: 59, unit: '张', stock: 260, sales: 388, intro: '加厚防漏，吸盘强，不易移位。' }
  ]
  return {
    summary: () => ({ institutions: institutions.length, courses: courses.length, products: products.length }),
    institutions: (p = {}) => {
      const list = institutions.filter((row) => {
        if (p.city && row.city !== p.city) return false
        if (p.keyword && !row.name.includes(p.keyword) && !row.tags.includes(p.keyword)) return false
        return true
      })
      return { total: list.length, list, cities: [...new Set(institutions.map((row) => row.city))] }
    },
    courses: () => ({ total: courses.length, list: courses }),
    products: () => ({ total: products.length, list: products }),
    detail: (kind, id) => ({ institutions, courses, products }[kind] || []).find((row) => String(row.id) === String(id)) || null,
    apply: () => ({ id: `APPLY${Date.now().toString(36).toUpperCase()}`, message: '入驻申请已提交，社区工作人员将在 3 个工作日内联系您' }),
    consult: () => ({ id: `CONSULT${Date.now().toString(36).toUpperCase()}`, message: '咨询已提交，我们会尽快电话回访' }),
    purchase: () => ({ id: `ORDER${Date.now().toString(36).toUpperCase()}`, message: '购买需求已登记，工作人员会联系您确认' })
  }
})()

/** 解析 query 参数 */
function parseParams(config) {
  const params = { ...(config.params || {}) }
  if (config.url && config.url.includes('?')) {
    const [path, qs] = config.url.split('?')
    config.url = path
    new URLSearchParams(qs).forEach((v, k) => {
      if (params[k] === undefined) params[k] = v
    })
  }
  return params
}

/**
 * axios 自定义适配器
 * @returns {Promise<{data:any,status:number,statusText:string,headers:object,config:object}>}
 */
export function mockAdapter(config) {
  const method = (config.method || 'get').toLowerCase()
  const params = parseParams(config)

  // axios 传入的是相对路径，baseURL 由适配器自行拼接，这里还原成完整路径再匹配路由
  const base = (config.baseURL || '').replace(/\/+$/, '')
  const url = (config.url || '').replace(/\/+$/, '')
  const fullPath = `${base}${url}`

  let handler = routes[`${method} ${fullPath}`] || routes[`${method} ${url}`]
  if (!handler && method === 'post' && /\/api\/v1\/service\/orders\/?$/.test(fullPath)) handler = () => createMockOrder(config, params)
  const workflowMatch = fullPath.match(/\/api\/v1\/emergency\/events\/([^/]+)\/(responders|history|actions)$/)
  if (!handler && workflowMatch) {
    const [, eventId, resource] = workflowMatch
    if (method === 'get' && resource === 'responders') {
      handler = (p) => {
        const event = getMockEventRows().find((row) => row.id === eventId)
        if (!event) return []
        return getMockStaffRows().filter((staff) => staff.community === event.community && staff.status === '在岗' && ['急救员', '护理员', '社区社工'].includes(staff.role)).map(({ id, name }) => ({ id, name }))
      }
    } else if (method === 'get' && resource === 'history') {
      handler = () => eventHistory.get(eventId) || []
    } else if (method === 'post' && resource === 'actions') {
      handler = (p) => applyMockEventAction(eventId, config, p)
    }
  }
  const healthMatch = fullPath.match(/\/api\/v1\/health\/abnormal\/(\d+)\/(history|actions)$/)
  if (!handler && healthMatch) {
    const [, rawId, resource] = healthMatch
    const id = Number(rawId)
    if (method === 'get' && resource === 'history') handler = () => healthHistory.get(id) || []
    if (method === 'post' && resource === 'actions') handler = () => {
      const body = typeof config.data === 'string' ? JSON.parse(config.data || '{}') : (config.data || {})
      const current = healthOverrides.get(id) || { followupStatus: '待核实' }
      const transitions = { VERIFY: ['待核实','待联系'], CONTACT: ['待联系','已联系待随访'], START: ['已联系待随访','随访中'], REFER: ['随访中','已转介'], OBSERVE: ['随访中','持续观察'], RESOLVE: [['随访中','已转介','持续观察'],'已处理'], FALSE_ALERT: [['待核实','待联系'],'误报'], DUPLICATE: [['待核实','待联系'],'重复'] }
      const [from, to] = transitions[body.action] || []
      const allowed = Array.isArray(from) ? from.includes(current.followupStatus) : current.followupStatus === from
      const note = String(body.note || '').trim()
      if (!allowed) throw new Error('随访状态已变化或当前状态不允许此操作，请刷新后重试')
      if (note.length < 4 || note.length > 500) throw new Error('处理说明需为 4 至 500 个字符')
      if (body.action === 'CONTACT' && !body.contactTarget) throw new Error('请选择联系对象')
      if (body.action === 'REFER' && !String(body.referralTo || '').trim()) throw new Error('请填写转介去向')
      if (body.action === 'OBSERVE' && !body.nextFollowupDate) throw new Error('请填写下次随访日期')
      const updated = { ...current, followupStatus: to, nextFollowupDate: body.nextFollowupDate || '' }
      healthOverrides.set(id, updated)
      const history = healthHistory.get(id) || []
      history.unshift({ action: body.action, fromStatus: current.followupStatus, toStatus: to, actor: '演示随访员', contactTarget: body.contactTarget, referralTo: body.referralTo, nextFollowupDate: body.nextFollowupDate, note, time: new Date().toLocaleString('zh-CN', { hour12: false }) })
      healthHistory.set(id, history)
      return null
    }
  }
  const portalDetailMatch = fullPath.match(/\/api\/v1\/portal\/(institutions|courses|products)\/([^/]+)$/)
  if (!handler && method === 'get' && portalDetailMatch) {
    const [, kind, id] = portalDetailMatch
    handler = () => portal.detail(kind, id)
  }
  const orderMatch = fullPath.match(/\/api\/v1\/service\/orders\/([^/]+)\/(staff|history|actions)$/)
  if (!handler && orderMatch) {
    const [, id, resource] = orderMatch
    const order = getMockOrderRows().find((row) => row.id === id)
    if (!order) throw new Error('未找到该工单')
    if (method === 'get' && resource === 'staff') handler = () => getMockStaffRows().filter((staff) => staff.community === order.community && staff.status === '在岗').map(({ id: staffId, name }) => ({ id: staffId, name }))
    if (method === 'get' && resource === 'history') handler = () => orderHistory.get(id) || []
    if (method === 'post' && resource === 'actions') handler = () => {
      const body = typeof config.data === 'string' ? JSON.parse(config.data || '{}') : (config.data || {})
      const current = { ...order, ...(orderOverrides.get(id) || {}) }
      const transitions = { APPROVE: ['待审核','待派单'], DISPATCH: ['待派单','待接单'], REASSIGN: [['待接单','已接单','待回访'],'待接单'], REJECT: ['待接单','待派单'], UNREACHABLE: [['待接单','已接单'],'待回访'], RESCHEDULE: [['待派单','待接单','已接单','待回访'],current.status], ACCEPT: ['待接单','已接单'], START: ['已接单','服务中'], COMPLETE: ['服务中','待确认'], CONFIRM: ['待确认','已完成'], CANCEL: [['待审核','待派单','待接单','已接单','待回访'],'已取消'] }
      const [from,to] = transitions[body.action] || []
      const allowed = Array.isArray(from) ? from.includes(current.status) : current.status === from
      const note = String(body.note || '').trim()
      if (!allowed) throw new Error('工单状态已变化或当前状态不允许此操作，请刷新后重试')
      if (note.length < 4 || note.length > 500) throw new Error('处理说明需为 4 至 500 个字符')
      let staff = current.staff
      let staffId = body.action === 'REJECT' ? '' : (body.staffId || current.staffId)
      if (body.action === 'UNREACHABLE' && !['待接单','已接单'].includes(current.status)) throw new Error('当前工单状态不能标记无法联系')
      if (body.action === 'UNREACHABLE' && !['老人本人','家属','紧急联系人'].includes(body.contactTarget)) throw new Error('请选择本次联系对象')
      if (body.action === 'UNREACHABLE' && !['电话','短信','上门'].includes(body.contactChannel)) throw new Error('请选择联系渠道')
      if (body.action === 'UNREACHABLE' && !['无人接听','拒绝接听','号码无效','未能找到本人'].includes(body.contactOutcome)) throw new Error('请选择联系结果')
      if (body.action === 'RESCHEDULE') {
        const scheduled = String(body.scheduledTime || '')
        if (!scheduled || new Date(scheduled.replace(' ', 'T')) < new Date()) throw new Error('请选择今天或之后的有效预约时间')
        current.scheduledTime = scheduled
      }
      if (['DISPATCH','REASSIGN'].includes(body.action)) {
        const candidate = getMockStaffRows().find((item) => item.id === body.staffId && item.community === current.community && item.status === '在岗')
        if (!candidate) throw new Error('请选择本社区当前在岗的服务人员')
        staff = candidate.name
      }
      if (body.action === 'REJECT') staff = '待分配'
      orderOverrides.set(id, { ...current, status: to, staff, staffId, statusColor: to === '已完成' ? '#28a86b' : to === '已取消' ? '#98a2b3' : ['待回访','待派单'].includes(to) ? '#f2a63b' : '#3a6ff0' })
      const history = orderHistory.get(id) || []
      history.unshift({ action: body.action, fromStatus: current.status, toStatus: to, actor: '演示调度员', staff, contactTarget: body.contactTarget || '', contactChannel: body.contactChannel || '', contactOutcome: body.contactOutcome || '', note, time: new Date().toLocaleString('zh-CN', { hour12: false }) })
      orderHistory.set(id, history)
      return null
    }
  }

  return new Promise((resolve, reject) => {
    // 模拟网络延迟 120~360ms
    const latency = 120 + Math.random() * 240
    setTimeout(() => {
      if (!handler) {
        reject(
          Object.assign(new Error(`Mock 未实现的接口: ${method} ${fullPath}`), {
            config,
            response: {
              status: 404,
              data: { code: 404, message: `Mock 未实现的接口: ${method} ${fullPath}`, data: null }
            }
          })
        )
        return
      }
      try {
        const data = handler(params)
        resolve({
          data: { code: 0, message: 'ok', data },
          status: 200,
          statusText: 'OK',
          headers: { 'content-type': 'application/json' },
          config
        })
      } catch (e) {
        reject(e)
      }
    }, latency)
  })
}
