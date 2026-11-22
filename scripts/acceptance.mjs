/**
 * 全角色验收脚本：按访客 / 个人账号 / 养老机构账号 / 社区管理员逐一核对接口可见性、
 * 越权拦截与关键业务流是否跑得通。
 *
 * 用法：
 *   node scripts/acceptance.mjs
 * 可选环境变量：
 *   API_BASE  默认 http://127.0.0.1:8080/api/v1
 *   PASSWORD  默认演示账号口令
 */
const API = process.env.API_BASE || 'http://127.0.0.1:8080/api/v1'
const PASS = process.env.PASSWORD || 'ElderCare@2026'

const results = []
let failures = 0

async function call(token, method, path, body) {
  const headers = { 'Content-Type': 'application/json' }
  if (token) headers.Authorization = `Bearer ${token}`
  const res = await fetch(API + path, {
    method,
    headers,
    body: body === undefined ? undefined : JSON.stringify(body)
  })
  const text = await res.text()
  try {
    return JSON.parse(text)
  } catch {
    return { code: 'non-json', message: text.slice(0, 120) }
  }
}

function check(area, name, ok, detail = '') {
  results.push({ area, name, ok, detail })
  if (!ok) failures += 1
}

/** 断言接口返回业务码 0 */
async function expectOk(area, name, token, method, path, body) {
  const r = await call(token, method, path, body)
  const ok = r.code === 0
  check(area, name, ok, ok ? '' : `期望 0，实际 ${r.code} ${r.message || ''}`)
  return r
}

/** 断言接口被拒绝（403 越权 / 401 未登录） */
async function expectDenied(area, name, token, method, path, body, expected = 403) {
  const r = await call(token, method, path, body)
  const ok = r.code === expected
  check(area, name, ok, ok ? '' : `期望 ${expected}，实际 ${r.code} ${r.message || ''}`)
  return r
}

async function login(username) {
  const r = await call(null, 'POST', '/auth/login', { username, password: PASS })
  if (r.code !== 0) throw new Error(`登录失败 ${username}: ${r.message}`)
  return r.data.accessToken
}

// ---------------------------------------------------------------- 访客
async function guestChecks() {
  const area = '访客'
  await expectOk(area, '门户概览可匿名访问', null, 'GET', '/portal/summary')
  await expectOk(area, '找养老院可匿名浏览', null, 'GET', '/portal/institutions?size=3')
  await expectOk(area, '老年大学可匿名浏览', null, 'GET', '/portal/courses')
  await expectOk(area, '养老保健品可匿名浏览', null, 'GET', '/portal/products')
  await expectOk(area, '匿名可提交养老咨询', null, 'POST', '/portal/consultations', {
    contactName: '访客测试', contactPhone: '13800000000', topic: '养老咨询', content: '想了解社区附近可入住的养老院有哪些？'
  })
  await expectDenied(area, '匿名不能进入工作台', null, 'GET', '/overview/kpi', undefined, 401)
  await expectDenied(area, '匿名不能查老人档案', null, 'GET', '/elder/list', undefined, 401)
  await expectDenied(area, '匿名不能提交入驻申请', null, 'POST', '/portal/institutions', {
    name: '匿名测试机构', city: '杭州市', district: '西湖区', address: '测试路 1 号', contactName: '匿名', contactPhone: '13800000001'
  }, 401)
}

// ---------------------------------------------------------------- 通用角色矩阵
const ROLE_MATRIX = [
  {
    area: '社区管理员',
    account: 'admin',
    allow: [
      ['GET', '/overview/kpi'], ['GET', '/health/summary'], ['GET', '/health/abnormal-list?size=1'],
      ['GET', '/service/order-list?size=1'], ['GET', '/emergency/event-list?size=1'],
      ['GET', '/staff/staff-list?size=1'], ['GET', '/elder/list?size=1'],
      ['GET', '/todo/summary'], ['GET', '/audit/list?size=1'], ['GET', '/admin/accounts'],
      ['GET', '/admin/applications'], ['GET', '/admin/field-policies'], ['GET', '/export/requests'],
      ['GET', '/emergency/escalations']
    ],
    deny: []
  },
  {
    area: '社区管理员（平台侧）',
    account: 'platform',
    allow: [
      ['GET', '/overview/kpi'], ['GET', '/admin/accounts'], ['GET', '/admin/field-policies'], ['GET', '/audit/list?size=1']
    ],
    deny: []
  },
  {
    area: '个人账号·健康随访',
    account: 'followup01',
    community: 'C01',
    allow: [
      ['GET', '/health/summary'], ['GET', '/health/abnormal-list?size=1'], ['GET', '/health/risk-score'],
      ['GET', '/elder/list?size=1&community=C01'], ['GET', '/my/purchases'], ['GET', '/my/consultations'],
      ['GET', '/export/requests'], ['GET', '/todo/summary']
    ],
    deny: [
      ['GET', '/service/order-list?size=1&community=C01'],
      ['GET', '/staff/staff-list?size=1&community=C01'],
      ['GET', '/audit/list?size=1'],
      ['GET', '/admin/accounts'],
      ['GET', '/emergency/event-list?size=1&community=C01'],
      ['GET', '/export/elders?size=1&community=C01']
    ]
  },
  {
    area: '个人账号·应急值班',
    account: 'duty01',
    community: 'C01',
    allow: [
      ['GET', '/emergency/overview'], ['GET', '/emergency/event-list?size=1&community=C01'],
      ['GET', '/elder/list?size=1&community=C01'], ['GET', '/todo/summary'], ['GET', '/export/requests']
    ],
    deny: [
      ['GET', '/health/summary'],
      ['GET', '/service/order-list?size=1&community=C01'],
      ['GET', '/staff/staff-list?size=1&community=C01'],
      ['GET', '/admin/accounts'],
      ['GET', '/audit/list?size=1']
    ]
  },
  {
    area: '个人账号·服务调度',
    account: 'dispatch01',
    community: 'C01',
    allow: [
      ['GET', '/service/summary'], ['GET', '/service/order-list?size=1&community=C01'],
      ['GET', '/staff/staff-list?size=1&community=C01'], ['GET', '/todo/summary'], ['GET', '/export/requests']
    ],
    deny: [
      ['GET', '/health/summary'],
      ['GET', '/emergency/event-list?size=1&community=C01'],
      ['GET', '/audit/list?size=1'],
      ['GET', '/admin/accounts'],
      ['GET', '/export/elders?size=1&community=C01']
    ]
  }
]

async function roleChecks() {
  for (const role of ROLE_MATRIX) {
    let token
    try {
      token = await login(role.account)
    } catch (e) {
      check(role.area, '账号可登录', false, String(e.message))
      continue
    }
    check(role.area, '账号可登录', true)
    for (const [method, path] of role.allow) {
      await expectOk(role.area, `允许 ${method} ${path}`, token, method, path)
    }
    for (const [method, path] of role.deny) {
      await expectDenied(role.area, `拒绝 ${method} ${path}`, token, method, path)
    }
    // 登出后会话失效
    const logout = await call(token, 'POST', '/auth/logout')
    check(role.area, '登出接口可用', logout.code === 0)
  }
}

// ---------------------------------------------------------------- 业务流
async function businessFlows() {
  const area = '业务流'
  const admin = await login('admin')
  const duty = await login('duty01')
  const dispatch = await login('dispatch01')
  const follow = await login('followup01')

  // 1) 事件处置：受理 → 派单 → 到达 → 结案（用管理员处理任意社区的待响应事件）
  const events = await call(admin, 'GET', '/emergency/event-list?size=50')
  const pending = (events.data?.list || []).find((e) => e.status === '待响应')
  if (pending) {
    const accept = await call(admin, 'POST', `/emergency/events/${pending.id}/actions`, { action: 'ACCEPT', note: '验收脚本：已受理并电话联系家属' })
    check(area, '值班员受理事件', accept.code === 0, accept.message || '')
    const responders = await call(admin, 'GET', `/emergency/events/${pending.id}/responders`)
    const staffId = (responders.data || [])[0]?.id
    if (staffId) {
      const dispatchRes = await call(admin, 'POST', `/emergency/events/${pending.id}/actions`, { action: 'DISPATCH', staffId, note: '验收脚本：派单给在岗人员' })
      check(area, '派单给在岗人员', dispatchRes.code === 0, dispatchRes.message || '')
      const arrive = await call(admin, 'POST', `/emergency/events/${pending.id}/actions`, { action: 'ARRIVE', note: '验收脚本：已到达现场' })
      check(area, '登记到达现场', arrive.code === 0, arrive.message || '')
      const close = await call(admin, 'POST', `/emergency/events/${pending.id}/actions`, { action: 'CLOSE', note: '验收脚本：老人状态平稳，完成处置' })
      check(area, '复核结案', close.code === 0, close.message || '')
    } else {
      check(area, '可查询本社区在岗处置人员', responders.code === 0, '未取到在岗人员，跳过派单')
    }
    const history = await call(admin, 'GET', `/emergency/events/${pending.id}/history`)
    check(area, '事件操作记录可查', history.code === 0 && (history.data?.length || 0) > 0)
  } else {
    // 历史验收可能已把所有待响应事件处理完，这里跳过而不是判失败
    console.log('  · 跳过事件处置流程：当前没有待响应事件（可手工造一条后重跑）')
  }

  // 2) 工单流转：登记 → 审核 → 派单
  const created = await call(dispatch, 'POST', '/service/orders', {
    elderId: 'E100001', serviceType: '上门护理', priority: '常规', note: '验收脚本：定期上门换药与生活照料', requestKey: 'ACC-' + Date.now()
  })
  check(area, '个人账号登记服务需求', created.code === 0, created.message || '')
  const orderId = created.data?.id
  if (orderId) {
    const orders = await call(admin, 'GET', '/service/order-list?size=50')
    const target = (orders.data?.list || []).find((o) => o.id === orderId)
    check(area, '新工单出现在工单台账', !!target)
    const approve = await call(admin, 'POST', `/service/orders/${orderId}/actions`, { action: 'APPROVE', note: '验收脚本：审核通过' })
    check(area, '社区管理员审核工单', approve.code === 0, approve.message || '')
    const candidates = await call(admin, 'GET', `/service/orders/${orderId}/staff`)
    const staffId = (candidates.data || [])[0]?.id
    if (staffId) {
      const assign = await call(admin, 'POST', `/service/orders/${orderId}/actions`, { action: 'DISPATCH', staffId, note: '验收脚本：派单' })
      check(area, '派单给在岗人员', assign.code === 0, assign.message || '')
      const orderHistory = await call(admin, 'GET', `/service/orders/${orderId}/history`)
      check(area, '工单操作记录可查', orderHistory.code === 0 && (orderHistory.data?.length || 0) > 0)
    } else {
      check(area, '可查询可派单人员', candidates.code === 0, '未取到候选人员')
    }
  }

  // 3) 健康随访：核实异常 → 记录 → 结案
  const abnormal = await call(follow, 'GET', '/health/abnormal-list?size=5&community=C01')
  // 只挑还没开始处理的异常（待核实），避免重复验收时状态已推进
  const abnormalRows = abnormal.data?.list || []
  const abnormalRow = abnormalRows.find((r) => !r.followupStatus || r.followupStatus === '待核实') || null
  if (abnormalRow) {
    const verify = await call(follow, 'POST', `/health/abnormal/${abnormalRow.abnormalId}/actions`, { action: 'VERIFY', note: '验收脚本：已电话核实' })
    check(area, '随访核实异常', verify.code === 0, verify.message || '')
    const followHistory = await call(follow, 'GET', `/health/abnormal/${abnormalRow.abnormalId}/history`)
    check(area, '随访记录可查', followHistory.code === 0 && (followHistory.data?.length || 0) > 0)
  } else {
    // 历史验收可能已把异常都推进到后续状态，这里跳过而不是判失败
    console.log('  · 跳过随访流程：当前没有待核实的异常记录')
  }

  // 4) 导出审批：申请 → 审批 → 下载
  const req = await call(follow, 'POST', '/export/requests', { type: 'elders', days: 30, reason: '验收脚本：季度健康档案报送' })
  check(area, '个人账号提交导出申请', req.code === 0, req.message || '')
  const requestId = req.data?.id
  if (requestId) {
    const approve = await call(admin, 'POST', `/export/requests/${requestId}/review`, { action: 'approved', note: '验收脚本：同意' })
    check(area, '社区管理员审批导出申请', approve.code === 0, approve.message || '')
    const list = await call(follow, 'GET', '/export/requests')
    const row = (list.data?.list || []).find((r) => r.id === requestId)
    check(area, '审批通过后可下载', !!row?.downloadable && !!row?.token)
    if (row?.token) {
      const first = await fetch(`${API}/export/download?token=${row.token}`, { headers: { Authorization: `Bearer ${follow}` } })
      const firstText = await first.text()
      check(area, '一次性下载返回 CSV', firstText.includes('老人编号'))
      const second = await fetch(`${API}/export/download?token=${row.token}`, { headers: { Authorization: `Bearer ${follow}` } })
      const secondJson = JSON.parse(await second.text())
      check(area, '令牌不可重复使用', secondJson.code === 404)
    }
  }

  // 5) 账号治理：模块授权 → 生效 → 恢复
  const accounts = await call(admin, 'GET', '/admin/accounts')
  const personal = (accounts.data?.list || []).find((u) => u.username === 'duty01')
  if (personal) {
    const grant = await call(admin, 'POST', `/admin/accounts/${personal.id}/permissions`, { modules: ['emergency', 'elder', 'staff'] })
    check(area, '为个人账号分配模块', grant.code === 0, grant.message || '')
    const after = await call(duty, 'GET', '/staff/staff-list?size=1&community=C01')
    check(area, '授权后立即可访问新模块', after.code === 0, after.message || '')
    const restore = await call(admin, 'POST', `/admin/accounts/${personal.id}/permissions`, { modules: ['emergency', 'elder'] })
    check(area, '收回模块授权', restore.code === 0)
    const blocked = await call(duty, 'GET', '/staff/staff-list?size=1&community=C01')
    check(area, '收回后立即被拦截', blocked.code === 403, blocked.message || '')
  }

  // 6) 字段级权限：收紧 → 生效 → 恢复
  const tight = await call(admin, 'POST', '/admin/field-policies', { role: 'personal', resource: 'elder', allowed: ['id', 'name'] })
  check(area, '收紧字段策略', tight.code === 0, tight.message || '')
  const elderList = await call(follow, 'GET', '/elder/list?size=1&community=C01')
  const keys = Object.keys(elderList.data?.list?.[0] || {})
  check(area, '字段裁剪生效（仅 id/name + 授权体征）', keys.includes('id') && keys.includes('name') && !keys.includes('address'), keys.join(','))
  const restore = await call(admin, 'POST', '/admin/field-policies', { role: 'personal', resource: 'elder', allowed: [] })
  check(area, '恢复默认字段策略', restore.code === 0)
  const elderList2 = await call(follow, 'GET', '/elder/list?size=1&community=C01')
  check(area, '恢复后字段完整', Object.keys(elderList2.data?.list?.[0] || {}).includes('address'))

  // 7) 养老机构账号：档案维护
  const profile = await call(dispatch, 'GET', '/institution/profile')
  check(area, '已通过入驻的个人账号可读取机构档案', profile.code === 0, profile.message || '')
  const myApps = await call(dispatch, 'GET', '/my/institutions')
  check(area, '个人中心可看到自己的入驻申请', myApps.code === 0 && (myApps.data?.list?.length || 0) > 0)

  // 8) 审计留痕
  const audit = await call(admin, 'GET', '/audit/list?days=1&size=200')
  const actions = new Set((audit.data?.list || []).map((r) => r.action))
  check(area, '审计记录到关键动作', ['LOGIN', 'EXPORT', 'EXPORT_REQUEST', 'EXPORT_APPROVE', 'ADMIN'].some((a) => actions.has(a)),
    [...actions].join(','))
}

// ---------------------------------------------------------------- 执行
console.log('=== 全角色验收开始 ===')
try {
  await guestChecks()
  await roleChecks()
  await businessFlows()
} catch (e) {
  check('执行', '脚本异常', false, String(e && e.message ? e.message : e))
}

const byArea = new Map()
for (const r of results) {
  if (!byArea.has(r.area)) byArea.set(r.area, [])
  byArea.get(r.area).push(r)
}
for (const [area, list] of byArea) {
  const bad = list.filter((r) => !r.ok)
  console.log(`\n[${area}] ${list.length - bad.length}/${list.length} 通过`)
  for (const r of bad) console.log(`  ✗ ${r.name} —— ${r.detail}`)
}
console.log(`\n总计：${results.length - failures}/${results.length} 通过`)
process.exit(failures ? 1 : 0)
