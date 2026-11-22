/**
 * ============================================================
 *  仿真数据生成器
 *  —— 复用前端 Mock 的 mulberry32 固定种子，保证同一份种子产出的数据稳定
 *  —— 输出 db/data.sql，直接导入 MySQL
 *  用法： node db/gen-data.mjs
 * ============================================================
 */
import { writeFileSync } from 'node:fs'
import { dirname, resolve } from 'node:path'
import { fileURLToPath } from 'node:url'

const __dirname = dirname(fileURLToPath(import.meta.url))

/* ---------------- 随机数（与前端一致） ---------------- */
function mulberry32(seed) {
  let a = seed
  return function () {
    a |= 0
    a = (a + 0x6d2b79f5) | 0
    let t = Math.imul(a ^ (a >>> 15), 1 | a)
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296
  }
}
const rnd = mulberry32(20260424)
const rand = (min, max) => min + rnd() * (max - min)
const randInt = (min, max) => Math.floor(rand(min, max + 1))
const round = (n, p = 1) => Math.round(n * 10 ** p) / 10 ** p
const pick = (arr) => arr[randInt(0, arr.length - 1)]

function pickWeighted(list) {
  const total = list.reduce((s, i) => s + i.w, 0)
  let r = rnd() * total
  for (const item of list) {
    r -= item.w
    if (r <= 0) return item
  }
  return list[list.length - 1]
}

/* ---------------- 时间工具 ---------------- */
const TODAY = new Date()
TODAY.setHours(0, 0, 0, 0)

const pad = (n) => String(n).padStart(2, '0')
const ymd = (d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
const dt = (d) => `${ymd(d)} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
const addDays = (d, n) => {
  const x = new Date(d)
  x.setDate(x.getDate() + n)
  return x
}
const addMin = (d, m) => new Date(d.getTime() + m * 60000)
function atTime(day, hour, minute) {
  const x = new Date(day)
  x.setHours(hour, minute, randInt(0, 59), 0)
  return x
}
/** 今天的记录不允许落到「未来」，把超出当前时刻的时段压回今天已过去的范围 */
function atTimeToday(day, hour) {
  const now = new Date()
  if (ymd(day) === ymd(now)) {
    const maxHour = now.getHours()
    const h = hour > maxHour ? randInt(0, Math.max(0, maxHour)) : hour
    const t = atTime(day, h, h === maxHour ? randInt(0, Math.max(0, now.getMinutes())) : randInt(0, 59))
    // 秒也可能越界，统一压回当前时刻之前
    return t > now ? new Date(now.getTime() - randInt(60, 3600) * 1000) : t
  }
  return atTime(day, hour, randInt(0, 59))
}
/** 最近 n 天的日期数组（含今天） */
function lastDays(n) {
  const out = []
  for (let i = n - 1; i >= 0; i--) out.push(addDays(TODAY, -i))
  return out
}

/* ---------------- 基础字典 ---------------- */
const COMMUNITIES = [
  { id: 'C01', name: '阳光社区', elders: 386, staff: 14, radius: 580 },
  { id: 'C02', name: '幸福社区', elders: 342, staff: 12, radius: 610 },
  { id: 'C03', name: '康乐社区', elders: 428, staff: 15, radius: 720 },
  { id: 'C04', name: '和谐社区', elders: 315, staff: 11, radius: 560 },
  { id: 'C05', name: '平安社区', elders: 396, staff: 13, radius: 760 },
  { id: 'C06', name: '和美社区', elders: 288, staff: 10, radius: 520 },
  { id: 'C07', name: '安康社区', elders: 355, staff: 12, radius: 640 },
  { id: 'C08', name: '颐和社区', elders: 267, staff: 9, radius: 500 },
  { id: 'C09', name: '长青社区', elders: 378, staff: 13, radius: 605 },
  { id: 'C10', name: '金桂社区', elders: 241, staff: 8, radius: 480 },
  { id: 'C11', name: '锦绣社区', elders: 263, staff: 9, radius: 545 },
  { id: 'C12', name: '同心社区', elders: 201, staff: 8, radius: 505 }
]
const TOTAL_ELDERS = COMMUNITIES.reduce((s, c) => s + c.elders, 0)
const TOTAL_STAFF = COMMUNITIES.reduce((s, c) => s + c.staff, 0)

const SURNAMES = '赵钱孙李周吴郑王冯陈褚卫蒋沈韩杨朱秦尤许何吕施张孔曹严华金魏陶姜戚谢邹喻柏水窦章云苏潘葛奚范彭郎鲁韦昌马苗凤花方俞任袁柳'.split('')
const MALE_GIVEN = ['志强', '国安', '德山', '建华', '长林', '文远', '守义', '永福', '庆祥', '振海', '荣华', '宝田', '明礼', '玉坤', '连生']
const FEMALE_GIVEN = ['秀英', '桂芳', '玉兰', '淑珍', '凤霞', '云英', '慧芳', '素梅', '金花', '兰英', '秀兰', '淑华', '玉珍', '春梅', '翠英']

const LIVING = [
  { w: 38, name: '独居' },
  { w: 35, name: '与配偶同住' },
  { w: 27, name: '与子女同住' }
]

const CHRONIC_TARGET = [
  { name: '高血压', w: 1286 },
  { name: '2型糖尿病', w: 872 },
  { name: '冠心病', w: 541 },
  { name: '骨质疏松', w: 468 },
  { name: '慢阻肺', w: 356 },
  { name: '脑卒中后遗症', w: 289 },
  { name: '阿尔茨海默病', w: 173 },
  { name: '风湿性关节炎', w: 158 }
]
const CHRONIC_POOL = ['高血压', '糖尿病', '冠心病', '慢阻肺', '骨质疏松', '脑卒中后遗症', '风湿性关节炎']

const RISK_LEVELS = [
  { w: 47.5, name: '低风险', min: 5, max: 30 },
  { w: 31.2, name: '中风险', min: 31, max: 60 },
  { w: 13.9, name: '高风险', min: 61, max: 80 },
  { w: 7.4, name: '极高风险', min: 81, max: 99 }
]

const SERVICE_TYPES = [
  { name: '上门护理', w: 2680 },
  { name: '康复理疗', w: 2140 },
  { name: '慢病管理', w: 1980 },
  { name: '助餐助浴', w: 1720 },
  { name: '健康体检', w: 1490 },
  { name: '精神慰藉', w: 1180 },
  { name: '助洁助行', w: 960 },
  { name: '紧急救护', w: 720 }
]

const EMERGENCY_TYPES = [
  { name: '跌倒受伤', w: 214 },
  { name: '突发心梗/脑梗', w: 138 },
  { name: '紧急呼叫按钮', w: 176 },
  { name: '独居老人无应答', w: 121 },
  { name: '燃气/烟雾告警', w: 96 },
  { name: '走失', w: 54 },
  { name: '情绪异常', w: 71 },
  { name: '用药不良反应', w: 43 }
]

const STAFF_ROLES = [
  { name: '护理员', w: 46 },
  { name: '社区社工', w: 22 },
  { name: '康复治疗师', w: 18 },
  { name: '家庭医生', w: 12 },
  { name: '急救员', w: 10 },
  { name: '协调调度员', w: 8 }
]
const SKILL_INDICATORS = ['应急处置', '康复护理', '慢病管理', '心理疏导', '沟通协调', '家政照护']

const INDICATORS = [
  { key: 'sbp', name: '收缩压', avg: 134.6, abnRate: 18.6 },
  { key: 'dbp', name: '舒张压', avg: 81.5, abnRate: 12.4 },
  { key: 'glu', name: '空腹血糖', avg: 6.2, abnRate: 15.2 },
  { key: 'hr', name: '心率', avg: 73.4, abnRate: 9.8 },
  { key: 'spo2', name: '血氧饱和度', avg: 96.1, abnRate: 6.3 },
  { key: 'bmi', name: '体重指数', avg: 23.6, abnRate: 11.5 }
]

const REVIEW_CONTENT = {
  5: ['护理员很专业，伤口护理做得很细致。', '上门很准时，态度好，家里老人很满意。', '独居老人有专人定期上门，心里踏实多了。', '服务很贴心，还会主动提醒用药。'],
  4: ['康复训练安排得不错，希望周末能多开一班。', '助餐准时，量也够，就是希望菜品再多一些花样。', '整体不错，就是预约等待时间稍长。', '服务到位，建议增加夜间应急人手。'],
  3: ['基本能满足需求，细节还可以再完善。', '上门时间偶尔不准，沟通一下就好。'],
  2: ['预约后等待时间偏长，体验一般。', '服务内容与描述的略有出入。'],
  1: ['上门延迟较久，希望改进调度效率。']
}

/* ---------------- 内存数据 ---------------- */
const elders = []
const elderChronics = []
const staffList = []
const staffSkills = []
const orders = []
const reviews = []
const events = []
const vitals = []
const abnormals = []
const dailyStats = []
const notices = []

/* ---------------- 1. 社区 ---------------- */
const communityRows = COMMUNITIES.map((c) => [c.id, c.name, c.elders, c.radius])

/* ---------------- 2. 老人档案 ---------------- */
let elderSeq = 0
const eldersByCommunity = new Map(COMMUNITIES.map((c) => [c.id, []]))

for (const c of COMMUNITIES) {
  for (let i = 0; i < c.elders; i++) {
    elderSeq += 1
    const id = `E${100000 + elderSeq}`
    const gender = rnd() > 0.48 ? '女' : '男'
    const age = (() => {
      const band = pickWeighted([
        { w: 16, name: [60, 64] }, { w: 19, name: [65, 69] }, { w: 21, name: [70, 74] },
        { w: 18, name: [75, 79] }, { w: 15, name: [80, 84] }, { w: 11, name: [85, 94] }
      ])
      return randInt(band.name[0], band.name[1])
    })()
    const name = SURNAMES[elderSeq % SURNAMES.length] + (gender === '男' ? pick(MALE_GIVEN) : pick(FEMALE_GIVEN))
    const live = pickWeighted(LIVING).name
    const rl = pickWeighted(RISK_LEVELS)

    // 异常人群池：约 23.6% 的老人至少一项指标异常；
    // 池内按各指标目标占比命中（0.236 × q ≈ 目标异常率），保证「异常人群」<「各指标异常人数之和」且口径自洽
    const inAbnormalPool = rnd() < 0.236
    const hitProb = { sbp: 0.79, dbp: 0.53, glu: 0.64, hr: 0.42, spo2: 0.27, bmi: 0.49 }
    const flags = { sbp: false, dbp: false, glu: false, hr: false, spo2: false, bmi: false }
    if (inAbnormalPool) {
      for (const k of Object.keys(flags)) flags[k] = rnd() < hitProb[k]
      if (!Object.values(flags).some(Boolean)) {
        const target = pickWeighted([
          { w: 186, k: 'sbp' }, { w: 124, k: 'dbp' }, { w: 152, k: 'glu' },
          { w: 98, k: 'hr' }, { w: 63, k: 'spo2' }, { w: 115, k: 'bmi' }
        ]).k
        flags[target] = true
      }
    }
    const sbpAbn = flags.sbp
    const dbpAbn = flags.dbp
    const gluAbn = flags.glu
    const hrAbn = flags.hr
    const spo2Abn = flags.spo2
    const bmiAbn = flags.bmi
    const abnormal = inAbnormalPool ? 1 : 0

    const sbp = sbpAbn ? randInt(141, 179) : randInt(108, 139)
    const dbp = dbpAbn ? randInt(91, 106) : randInt(62, 89)
    const glu = gluAbn ? round(rand(7.2, 13.4), 1) : round(rand(4.4, 6.1), 1)
    const hr = hrAbn ? (rnd() > 0.5 ? randInt(50, 54) : randInt(101, 112)) : randInt(60, 95)
    const spo2 = spo2Abn ? randInt(88, 93) : randInt(94, 99)
    const bmi = bmiAbn ? round(rnd() > 0.5 ? rand(16.8, 18.4) : rand(28.1, 32.4), 1) : round(rand(19.2, 25.8), 1)

    const riskScore = randInt(rl.min, rl.max)
    const score = round(Math.max(32, Math.min(99, 97 - riskScore * 0.52 + rand(-5, 5))), 1)
    const archived = rnd() < 0.945 ? 1 : 0
    // 未建档不允许纳入持续监测，避免出现「监测中但没有档案」的矛盾数据
    const monitored = archived && rnd() < 0.874 ? 1 : 0
    const lastCheck = addDays(TODAY, -randInt(0, 6))

    const elder = {
      id, name, gender, age, communityId: c.id, communityName: c.name,
      address: `${c.name}${pick([1, 2, 3, 5, 6, 8])}号楼${randInt(1, 24)}0${randInt(1, 4)}`,
      living: live, score, riskScore, riskLevel: rl.name,
      sbp, dbp, glu, hr, spo2, bmi, abnormal, monitored, archived,
      device: monitored ? (rnd() < 0.92 ? '已绑定' : '未绑定') : '未绑定',
      lastCheck
    }
    elders.push(elder)
    eldersByCommunity.get(c.id).push(elder)

    // 慢病标签
    const nChronic = pickWeighted([{ w: 34, name: 0 }, { w: 33, name: 1 }, { w: 20, name: 2 }, { w: 9, name: 3 }, { w: 4, name: 4 }]).name
    const used = new Set()
    for (let k = 0; k < nChronic; k++) {
      const d = pickWeighted(CHRONIC_TARGET)
      if (used.has(d.name)) continue
      used.add(d.name)
      elderChronics.push([id, d.name])
    }
  }
}

/* ---------------- 3. 服务人员 ---------------- */
const staffByCommunity = new Map(COMMUNITIES.map((c) => [c.id, []]))
let staffSeq = 0
const roleQuota = (count) => {
  const total = STAFF_ROLES.reduce((s, r) => s + r.w, 0)
  const base = STAFF_ROLES.map((r) => Math.max(1, Math.round((r.w / total) * count)))
  let diff = base.reduce((s, v) => s + v, 0) - count
  let i = 0
  while (diff > 0) {
    if (base[i % base.length] > 1) { base[i % base.length] -= 1; diff -= 1 }
    i += 1
  }
  return base
}

for (const c of COMMUNITIES) {
  const quota = roleQuota(c.staff)
  quota.forEach((cnt, ri) => {
    const role = STAFF_ROLES[ri]
    for (let i = 0; i < cnt; i++) {
      staffSeq += 1
      const id = `SF${100000 + staffSeq}`
      const gender = rnd() > 0.6 ? '男' : '女'
      const name = SURNAMES[(staffSeq * 3) % SURNAMES.length] + (gender === '男' ? pick(MALE_GIVEN) : pick(FEMALE_GIVEN))
      const onDuty = rnd() < 0.74 ? 1 : 0
      const staff = {
        id, name, role: role.name, communityId: c.id, communityName: c.name,
        age: randInt(24, 56),
        phone: `138****${randInt(1000, 9999)}`,
        orders: randInt(120, 980),
        response: round(rand(3.2, 14.6), 1),
        satisfaction: round(rand(3.8, 5), 1),
        onDuty,
        hireDate: addDays(TODAY, -randInt(120, 2200))
      }
      staffList.push(staff)
      staffByCommunity.get(c.id).push(staff)

      // 技能评分：按岗位给不同强项
      const base = {
        护理员: [72, 82, 68, 70, 74, 88],
        社区社工: [66, 55, 62, 86, 90, 60],
        康复治疗师: [70, 92, 74, 66, 68, 58],
        家庭医生: [88, 68, 90, 62, 72, 50],
        急救员: [94, 66, 58, 60, 66, 62],
        协调调度员: [78, 52, 60, 74, 92, 56]
      }[role.name]
      SKILL_INDICATORS.forEach((ind, si) => {
        staffSkills.push([id, role.name, ind, round(Math.max(45, Math.min(98, base[si] + rand(-9, 9))), 1)])
      })
    }
  })
}

const allStaffByRole = (role) => staffList.filter((s) => s.role === role)

/* ---------------- 4. 体征明细（最近 7 天） ---------------- */
const DEVICES = ['智能血压计', '智能手环', '智能血糖仪', '体脂秤']
const monElders = elders.filter((e) => e.monitored === 1)
const recent7 = lastDays(7)

for (const day of recent7) {
  for (const e of monElders) {
    // 以档案基准值做小幅波动，避免同一老人每天数值跳变
    const jitter = (ratio, amp) => round(ratio * (1 + rand(-amp, amp)), 1)
    // 波动不能跨越临床阈值，否则“档案异常”与“明细异常”会互相打脸，也会冲掉异常人群池的口径
    const sbp = Math.round(jitter(e.sbp, 0.05))
    const dbp = Math.round(jitter(e.dbp, 0.05))
    const glu = jitter(e.glu, 0.09)
    const hr = Math.round(jitter(e.hr, 0.07))
    const spo2 = Math.round(jitter(e.spo2, 0.02))
    const bmi = jitter(e.bmi, 0.03)
    const vs = {
      sbp: e.sbp >= 140 ? Math.max(140, sbp) : Math.min(139, sbp),
      dbp: e.dbp >= 90 ? Math.max(90, dbp) : Math.min(89, dbp),
      glu: e.glu >= 7.0 ? Math.max(7.0, glu) : Math.min(6.9, glu),
      hr: e.hr < 55 ? Math.min(54, hr) : e.hr > 100 ? Math.max(101, hr) : Math.min(99, Math.max(56, hr)),
      spo2: e.spo2 < 94 ? Math.min(93, spo2) : Math.min(99, Math.max(94, spo2)),
      bmi: e.bmi < 18.5 ? Math.min(18.4, bmi) : e.bmi >= 28 ? Math.max(28, bmi) : Math.min(27.9, Math.max(18.5, bmi))
    }
    const hour = randInt(6, 20)
    const checkTime = atTimeToday(day, hour)
    const device = pick(DEVICES)
    const flags = []
    if (vs.sbp >= 140) flags.push(['收缩压', 'sbp', vs.sbp])
    if (vs.dbp >= 90) flags.push(['舒张压', 'dbp', vs.dbp])
    if (vs.glu >= 7.0) flags.push(['空腹血糖', 'glu', vs.glu])
    if (vs.hr < 55 || vs.hr > 100) flags.push(['心率', 'hr', vs.hr])
    if (vs.spo2 < 94) flags.push(['血氧饱和度', 'spo2', vs.spo2])
    if (vs.bmi < 18.5 || vs.bmi >= 28) flags.push(['体重指数', 'bmi', vs.bmi])

    vitals.push([e.id, e.communityId, dt(checkTime), vs.sbp, vs.dbp, vs.glu, vs.hr, vs.spo2, vs.bmi, flags.length ? 1 : 0, device])

    // 异常明细只保留最近 3 天，控制数据量
    if (flags.length && day >= addDays(TODAY, -2)) {
      for (const [name, key, value] of flags) {
        let level = '轻度'
        if (key === 'sbp' && value >= 160) level = '严重'
        else if (key === 'glu' && value >= 10) level = '严重'
        else if (key === 'spo2' && value <= 90) level = '严重'
        else if ((key === 'sbp' && value >= 150) || (key === 'glu' && value >= 8.5) || (key === 'spo2' && value <= 92)) level = '中度'
        abnormals.push([e.id, e.communityId, dt(checkTime), name, key, value, level, device])
      }
    }
  }
}

/* ---------------- 4b. 档案快照对齐最近一次体征 ---------------- */
// elder 表里的“最近一次监测结果”是 vital_sign 的冗余冗余快照，这里统一按明细回填，避免两份值互相矛盾
const latestVitalByElder = new Map()
for (const v of vitals) {
  const prev = latestVitalByElder.get(v[0])
  if (!prev || String(v[2]) > String(prev[2])) latestVitalByElder.set(v[0], v)
}
const elderById = new Map(elders.map((e) => [e.id, e]))
for (const [elderId, v] of latestVitalByElder) {
  const e = elderById.get(elderId)
  if (!e) continue
  e.sbp = v[3]
  e.dbp = v[4]
  e.glu = v[5]
  e.hr = v[6]
  e.spo2 = v[7]
  e.bmi = v[8]
  e.abnormal = v[9]
  e.lastCheck = new Date(String(v[2]).replace(' ', 'T'))
}

/* ---------------- 5. 健康日统计（90 天 × 12 社区 × 6 指标） ---------------- */
const recent90 = lastDays(90)
INDICATORS.forEach((ind, idx) => {
  recent90.forEach((day, di) => {
    const wave = Math.sin((di + idx * 3) / 3.6) * 1.2
    for (const c of COMMUNITIES) {
      const sample = Math.round(c.elders * 0.78 * rand(0.72, 1.0))
      const rate = Math.max(1.5, ind.abnRate + wave + rand(-1.1, 1.1))
      dailyStats.push([
        ymd(day), c.id, ind.key, sample, Math.round((sample * rate) / 100), round(ind.avg + rand(-1.6, 1.6), 2)
      ])
    }
  })
})

/* ---------------- 6. 服务工单（90 天） ---------------- */
const recent90ForOrders = lastDays(90)
let orderSeq = 0
const ORDER_STATUS_DAY = [
  { w: 60, name: '已完成' }, { w: 25, name: '服务中' }, { w: 13, name: '待派单' }, { w: 2, name: '已取消' }
]
// 只有今天的工单允许挂在「服务中/待派单」；历史工单必须已收口，否则待办与超时会越积越多
const ORDER_STATUS_RECENT = [
  { w: 88, name: '已完成' }, { w: 5, name: '服务中' }, { w: 4, name: '待派单' }, { w: 3, name: '已取消' }
]
const ORDER_STATUS_PAST = [
  { w: 96, name: '已完成' }, { w: 4, name: '已取消' }
]

for (const day of recent90ForOrders) {
  const isToday = ymd(day) === ymd(TODAY)
  const daysAgo = Math.round((TODAY - day) / 86400000)
  const statusPool = daysAgo === 0 ? ORDER_STATUS_DAY : daysAgo === 1 ? ORDER_STATUS_RECENT : ORDER_STATUS_PAST
  const weekday = day.getDay()
  const weekend = weekday === 0 || weekday === 6 ? 0.82 : 1
  const season = 1 + Math.sin(recent90ForOrders.indexOf(day) / 22) * 0.07
  const dailyTotal = Math.round(rand(340, 420) * weekend * season)

  for (const c of COMMUNITIES) {
    const weight = c.elders / TOTAL_ELDERS
    const cnt = Math.max(1, Math.round(dailyTotal * weight))
    for (let i = 0; i < cnt; i++) {
      orderSeq += 1
      const elder = pick(eldersByCommunity.get(c.id))
      const type = pickWeighted(SERVICE_TYPES)
      let status = pickWeighted(statusPool).name
      const hour = pickWeighted([
        { w: 10, name: 7 }, { w: 26, name: 9 }, { w: 34, name: 10 }, { w: 30, name: 11 },
        { w: 20, name: 13 }, { w: 32, name: 14 }, { w: 28, name: 15 }, { w: 24, name: 16 },
        { w: 18, name: 18 }, { w: 10, name: 19 }
      ]).name
      const createTime = atTimeToday(day, hour)
      const now = new Date()

      // 已完成必须有开始与结束时间，且都不能落到未来
      let startTime = null
      let finishTime = null
      let duration = null
      if (status === '已完成' || status === '服务中') {
        startTime = addMin(createTime, randInt(2, 20))
        if (startTime > now) startTime = now
      }
      if (status === '已完成') {
        finishTime = addMin(startTime, randInt(25, 110))
        if (finishTime > now) {
          status = '服务中'
          finishTime = null
        } else {
          duration = Math.max(1, Math.round((finishTime - startTime) / 60000))
        }
      }
      const finished = status === '已完成'
      const staff = finished || status === '服务中' ? pick(staffByCommunity.get(c.id)) : null
      orders.push([
        `SO${ymd(day).replace(/-/g, '')}${String(orderSeq % 100000).padStart(5, '0')}`,
        elder.id,
        c.id,
        type.name,
        staff ? staff.id : null,
        status,
        dt(createTime),
        finishTime ? dt(finishTime) : null,
        startTime ? dt(startTime) : null,
        duration,
        status === '待派单' ? null : round(rand(0.6, 5.8), 1)
      ])
    }
  }
}

/* ---------------- 7. 服务评价（已完成工单的 35%） ---------------- */
const RATING_DIST = [{ w: 56, name: 5 }, { w: 34.8, name: 4 }, { w: 7.1, name: 3 }, { w: 1.6, name: 2 }, { w: 0.5, name: 1 }]
for (const o of orders) {
  const status = o[5]
  if (status !== '已完成' || rnd() > 0.35) continue
  const rating = pickWeighted(RATING_DIST).name
  const dim = (offset = 0) => round(Math.max(3, Math.min(5, rating + offset + rand(-0.45, 0.45))), 1)
  const elderId = o[1]
  reviews.push([
    o[0], elderId, o[2], rating,
    dim(0.2), dim(-0.1), dim(0.15), dim(0), dim(0.1), dim(-0.05),
    pick(REVIEW_CONTENT[rating]),
    dt(addMin(new Date(o[6].replace(' ', 'T')), randInt(60, 1440)))
  ])
}

/* ---------------- 8. 紧急事件（180 天） ---------------- */
const recent180 = lastDays(180)
let eventSeq = 0
const LEVELS = [{ w: 20, name: '紧急' }, { w: 40, name: '重要' }, { w: 40, name: '一般' }]

for (const day of recent180) {
  const isToday = ymd(day) === ymd(TODAY)
  const cnt = randInt(9, 16)
  for (let i = 0; i < cnt; i++) {
    eventSeq += 1
    const c = pickWeighted(COMMUNITIES.map((x) => ({ w: x.elders, name: x }))).name
    const elder = pick(eldersByCommunity.get(c.id))
    const type = pickWeighted(EMERGENCY_TYPES)
    const level = pickWeighted(LEVELS).name
    const hour = pickWeighted([
      { w: 8, name: 0 }, { w: 5, name: 1 }, { w: 4, name: 2 }, { w: 3, name: 3 }, { w: 4, name: 4 }, { w: 6, name: 5 },
      { w: 14, name: 6 }, { w: 18, name: 7 }, { w: 16, name: 8 }, { w: 12, name: 9 }, { w: 9, name: 10 },
      { w: 7, name: 11 }, { w: 7, name: 12 }, { w: 8, name: 13 }, { w: 8, name: 14 }, { w: 9, name: 15 },
      { w: 10, name: 16 }, { w: 13, name: 17 }, { w: 16, name: 18 }, { w: 20, name: 19 }, { w: 18, name: 20 },
      { w: 14, name: 21 }, { w: 11, name: 22 }, { w: 8, name: 23 }
    ]).name
    const report = atTimeToday(day, hour)

    // 响应时长：78% 在 5 分钟内，其余为长尾
    const responseTime = rnd() < 0.78 ? round(rand(2.1, 4.9), 1) : rnd() < 0.82 ? round(rand(5, 9.8), 1) : round(rand(10, 18), 1)
    const acceptMin = round(rand(0.4, 1.8), 1)
    const dispatchMin = round(rand(0.3, 1.1), 1)
    const handleTime = round(rand(15, 52), 1)

    // 历史事件必须已结案；只有近两天允许存在未处置工单，避免超时清单被陈年事件灌满
    const eventDaysAgo = Math.round((TODAY - day) / 86400000)
    let status = eventDaysAgo === 0
      ? pickWeighted([{ w: 55, name: '已处置' }, { w: 30, name: '处置中' }, { w: 15, name: '待响应' }]).name
      : eventDaysAgo <= 2
        ? pickWeighted([{ w: 80, name: '已处置' }, { w: 15, name: '处置中' }, { w: 5, name: '待响应' }]).name
        : '已处置'

    let acceptTime = null, dispatchTime = null, arriveTime = null, finishTime = null, resp = null, handle = null
    if (status !== '待响应') {
      acceptTime = addMin(report, acceptMin)
      dispatchTime = addMin(acceptTime, dispatchMin)
      // 到达时间必须晚于派单时间，否则漏斗与响应时长会自相矛盾
      const arriveMin = Math.max(dispatchMin + rand(0.2, 0.8), responseTime - acceptMin)
      arriveTime = addMin(acceptTime, arriveMin)
      resp = round((arriveTime - report) / 60000, 1)
      if (status === '已处置') {
        finishTime = addMin(arriveTime, handleTime)
        handle = round((finishTime - arriveTime) / 60000, 1)
        // 今天的记录不能出现“未来已结案”
        if (finishTime > new Date()) {
          status = '处置中'
          finishTime = null
          handle = null
        }
      }
    }

    const staff = status === '待响应' ? null : pick(allStaffByRole(rnd() > 0.35 ? '急救员' : '护理员'))
    events.push([
      `EM${ymd(day).replace(/-/g, '')}${String(eventSeq % 10000).padStart(4, '0')}`,
      type.name,
      level,
      c.id,
      elder.id,
      rnd() > 0.5 ? '一键呼叫器' : '智能手表',
      rnd() > 0.5 ? '手动触发' : '设备自动告警',
      staff ? staff.id : null,
      dt(report),
      acceptTime ? dt(acceptTime) : null,
      dispatchTime ? dt(dispatchTime) : null,
      arriveTime ? dt(arriveTime) : null,
      finishTime ? dt(finishTime) : null,
      resp,
      handle,
      status,
      status === '已处置' ? '老人转危为安，已通知家属并安排随访' : status === '处置中' ? '救援人员已到达现场处置中' : '等待救援人员响应'
    ])
  }
}

/* ---------------- 8b. 人员派生指标按明细回填 ---------------- */
// staff 表里的累计单量、响应时长、满意度是冗余快照，统一按工单与评价明细回填，避免与明细对不上
const ordersByStaff = new Map()
const waitByStaff = new Map()
for (const o of orders) {
  const sid = o[4]
  if (!sid) continue
  ordersByStaff.set(sid, (ordersByStaff.get(sid) || 0) + 1)
  if (o[10] != null) {
    if (!waitByStaff.has(sid)) waitByStaff.set(sid, [])
    waitByStaff.get(sid).push(o[10])
  }
}
const staffOfOrder = new Map(orders.map((o) => [o[0], o[4]]))
const ratingsByStaff = new Map()
for (const r of reviews) {
  const sid = staffOfOrder.get(r[0])
  if (!sid) continue
  if (!ratingsByStaff.has(sid)) ratingsByStaff.set(sid, [])
  ratingsByStaff.get(sid).push(r[3])
}
for (const s of staffList) {
  const waits = waitByStaff.get(s.id) || []
  const ratings = ratingsByStaff.get(s.id) || []
  s.orders = ordersByStaff.get(s.id) || 0
  s.response = waits.length ? round(waits.reduce((a, b) => a + b, 0) / waits.length, 1) : 0
  s.satisfaction = ratings.length ? round(ratings.reduce((a, b) => a + b, 0) / ratings.length, 1) : 0
}

/* ---------------- 9. 通知公告 ---------------- */
const noticeSeed = [
  ['danger', '康乐社区 王秀英 老人跌倒告警，等待救援', 2],
  ['warning', '安康社区 智能手环电量低于 10%，请及时更换', 18],
  ['info', '和平路社区新增「上门护理」服务排班，请查收', 62],
  ['info', '本月慢病随访任务已完成 92%，剩余 38 人', 186],
  ['warning', '平安社区 3 户独居老人连续 2 天无体征上报', 240],
  ['danger', '和谐社区 紧急呼叫按钮触发，已派单', 320],
  ['info', '本周新增建档老人 46 人，累计建档率 94.5%', 420],
  ['info', '系统将于本周日凌晨进行数据备份，期间只读', 600]
]
noticeSeed.forEach(([level, title, mins]) => notices.push([level, title, dt(addMin(new Date(), -mins))]))

/* ---------------- 10. 养老服务门户数据（养老机构 / 老年大学 / 养老保健品） ---------------- */
const PORTAL_CITIES = [
  ['杭州市', '西湖区'], ['杭州市', '拱墅区'], ['杭州市', '滨江区'], ['杭州市', '余杭区'],
  ['上海市', '徐汇区'], ['上海市', '杨浦区'], ['上海市', '浦东新区'], ['上海市', '静安区'],
  ['北京市', '海淀区'], ['北京市', '朝阳区'], ['北京市', '西城区'], ['北京市', '通州区'],
  ['苏州市', '姑苏区'], ['苏州市', '相城区'], ['南京市', '鼓楼区'], ['成都市', '锦江区']
]
const INST_TYPES = ['民办', '民办非', '公办民营']
const INST_CATEGORIES = ['老年公寓', '社区照料中心', '综合性养老机构', '护理院']
const INST_TAG_POOL = ['高端养老院', '医养结合', '失能老人护理', '医保定点', '连锁品牌', '可试住体验', '候鸟旅居', '适老化改造']
const INST_NAME_A = ['颐养', '康和', '长青', '安和', '松鹤', '福寿', '怡养', '夕阳红', '悦享', '慈孝']
const INST_NAME_B = ['社区养老服务中心', '老年公寓', '照护中心', '颐养院', '康养中心', '日间照料中心']
const INST_INTRO = [
  '以医养结合为特色，配备康复训练室与营养膳食，护理团队持证上岗。',
  '社区嵌入式养老服务，覆盖助餐、康复、日间照料与短期托养。',
  '失能失智照护专区，24 小时轮班护理，提供家属探视与远程看护。',
  '连锁品牌运营，支持候鸟旅居与短期试住，价格透明可查。'
]
const institutions = []
for (let i = 0; i < 16; i++) {
  const [city, district] = PORTAL_CITIES[i % PORTAL_CITIES.length]
  const tags = [...new Set([pick(INST_TAG_POOL), pick(INST_TAG_POOL), pick(INST_TAG_POOL)])].filter(Boolean)
  institutions.push([
    `INS${String(1001 + i)}`,
    `${city.slice(0, 2)}${pick(INST_NAME_A)}${pick(INST_NAME_B)}`,
    pick(INST_TYPES),
    pick(INST_CATEGORIES),
    city,
    district,
    `${district}${pick(['文一西路', '学院路', '人民路', '解放大道', '建设街', '新华路'])}${randInt(1, 288)}号`,
    randInt(40, 420),
    pick([1200, 1800, 2200, 2600, 3200, 3800, 4500, 5200, 6800, 8800]),
    tags.join(','),
    pick(['护理床位、康复训练室、营养餐', '助浴间、医务室、康复器械', '无障碍设施、书画室、棋牌室', '失智专区、户外花园、监控系统']),
    pick(INST_INTRO),
    pick(['王建国', '李秀兰', '周文斌', '陈美玲', '赵国强', '孙丽华']),
    `1${randInt(3, 9)}${randInt(100000000, 999999999)}`,
    'approved',
    null,
    null,
    '',
    null,
    null
  ])
}

const COURSE_CATEGORIES = ['文化课程', '健康课程', '科技课程', '艺术课程', '体育课程']
const COURSES = [
  ['老年书法入门', '文化课程', '沈墨', '每周二 09:00-10:30', '社区文化活动中心', 30, 0, 0, '从永字八法开始，适合零基础学员。'],
  ['智能手机应用', '科技课程', '吴晓', '每周四 14:00-15:30', '社区数字化教室', 25, 0, 0, '微信、视频挂号与生活缴费实操。'],
  ['八段锦与养生', '健康课程', '周医', '每周一、三 07:30-08:30', '社区健康步道', 40, 0, 0, '慢病老人可跟练，动作舒缓安全。'],
  ['合唱团周末班', '艺术课程', '林清', '每周六 15:00-17:00', '社区多功能厅', 35, 0, 0, '社区退休职工合唱团常年招生。'],
  ['老年模特形体', '体育课程', '陶然', '每周五 16:00-17:00', '社区文体广场', 25, 0, 0, '轻形体训练，改善体态与平衡。'],
  ['营养膳食搭配课', '健康课程', '方医生', '每周三 09:30-11:00', '社区食堂', 30, 0, 0, '针对糖尿病与高血压人群的实用食谱。'],
  ['摄影与后期', '科技课程', '罗成', '每周日 09:00-11:00', '社区摄影沙龙', 20, 0, 0, '从构图到手机修图，一学就会。'],
  ['古琴雅集', '艺术课程', '顾之', '每周日 15:00-16:30', '社区活动室', 15, 0, 0, '零基础体验课，提供古琴。'],
  ['防跌倒居家改造', '健康课程', '何护', '每月首个周六 10:00-11:30', '社区居家照护中心', 30, 0, 0, '浴室、走廊与床边的防跌倒改造建议。'],
  ['社区智能手机互助', '科技课程', '孙萍', '每周日 14:00-15:30', '社区志愿服务站', 30, 0, 0, '志愿者一对一教学，带自己的手机来。']
]

const PRODUCT_CATEGORIES = ['营养保健', '护理用品', '康复器械', '老年食品']
const PRODUCTS = [
  ['高钙维生素D片', '营养保健', '颐康', 128, '瓶', 320, 268, '每片含钙 600mg 与维生素D，60 片装。'],
  ['鱼油软胶囊', '营养保健', '海之选', 168, '瓶', 210, 402, 'EPA+DHA 含量高，60 粒装。'],
  ['血压计（电子臂式）', '康复器械', '康泰', 268, '台', 80, 156, '大屏显示、一键测量，含收纳袖带。'],
  ['血糖仪试纸（50 条）', '康复器械', '稳糖', 198, '盒', 140, 233, '配合血糖仪使用，采血量小。'],
  ['老人防滑洗澡垫', '护理用品', '安行', 59, '张', 260, 388, '加厚防漏，吸盘强，不易移位。'],
  ['成人纸尿裤（M 码）', '护理用品', '舒洁', 89, '包', 300, 421, '透气腰围，吸收量足，适合卧床老人。'],
  ['适老防滑拖鞋', '护理用品', '稳步', 45, '双', 240, 312, '鞋底加宽防滑，穿脱方便。'],
  ['低脂软烂营养餐', '老年食品', '膳和', 32, '份', 180, 276, '低盐低脂，软烂易咀嚼，可按日订。'],
  ['无糖粗粮饼干', '老年食品', '谷养', 26, '袋', 300, 245, '添加膳食纤维，适合控糖人群。'],
  ['助行器（四脚可调）', '康复器械', '行稳', 139, '台', 90, 121, '高度可调，折叠收纳。'],
  ['记忆药盒（7 格）', '护理用品', '定时', 49, '盒', 220, 198, '到点提醒，避免漏服与重复服药。'],
  ['老年人专用水杯', '护理用品', '轻握', 39, '个', 260, 167, '轻捏杯身，开盖省力，防呛设计。']
]

/* ---------------- 输出 SQL ---------------- */
const chunks = []
chunks.push(`-- 由 db/gen-data.mjs 自动生成，生成时间 ${dt(new Date())}`)
chunks.push('SET NAMES utf8mb4;')
chunks.push('SET SESSION sql_mode = "NO_ENGINE_SUBSTITUTION";')
chunks.push('SET autocommit = 0;')
chunks.push('SET UNIQUE_CHECKS = 0;')
chunks.push('SET FOREIGN_KEY_CHECKS = 0;')
chunks.push('USE eldercare;')
chunks.push('')
chunks.push('TRUNCATE TABLE service_order_action;')
chunks.push('TRUNCATE TABLE emergency_event_action;')
chunks.push('TRUNCATE TABLE health_followup_action;')
chunks.push('TRUNCATE TABLE health_followup_case;')
chunks.push('TRUNCATE TABLE notice;')
chunks.push('TRUNCATE TABLE emergency_event;')
chunks.push('TRUNCATE TABLE service_review;')
chunks.push('TRUNCATE TABLE service_order;')
chunks.push('TRUNCATE TABLE staff_skill;')
chunks.push('TRUNCATE TABLE staff;')
chunks.push('TRUNCATE TABLE health_daily_stat;')
chunks.push('TRUNCATE TABLE vital_abnormal;')
chunks.push('TRUNCATE TABLE vital_sign;')
chunks.push('TRUNCATE TABLE elder_chronic;')
chunks.push('TRUNCATE TABLE elder;')
chunks.push('TRUNCATE TABLE purchase;');
chunks.push('TRUNCATE TABLE consultation;');
chunks.push('TRUNCATE TABLE health_product;');
chunks.push('TRUNCATE TABLE elder_course;');
chunks.push('TRUNCATE TABLE institution;');
chunks.push('TRUNCATE TABLE community;')
chunks.push('')

function esc(v) {
  if (v === null || v === undefined) return 'NULL'
  if (typeof v === 'number') return String(v)
  return `'${String(v).replace(/\\/g, '\\\\').replace(/'/g, "''")}'`
}

function emit(table, columns, rows, batch = 500) {
  if (!rows.length) return
  for (let i = 0; i < rows.length; i += batch) {
    const slice = rows.slice(i, i + batch)
    chunks.push(`INSERT INTO ${table} (${columns.join(', ')}) VALUES`)
    chunks.push(slice.map((r) => `(${r.map(esc).join(',')})`).join(',\n') + ';')
  }
  chunks.push('')
}

emit('community', ['id', 'name', 'elders', 'service_radius'], communityRows)
emit('elder', ['id', 'name', 'gender', 'age', 'community_id', 'address', 'living', 'score', 'risk_score', 'risk_level',
  'sbp', 'dbp', 'glu', 'hr', 'spo2', 'bmi', 'sbp_abn', 'dbp_abn', 'glu_abn', 'hr_abn', 'spo2_abn', 'bmi_abn',
  'abnormal_flag', 'archived', 'monitored', 'device_bound', 'last_check'],
  elders.map((e) => [
    e.id, e.name, e.gender, e.age, e.communityId, e.address, e.living, e.score, e.riskScore, e.riskLevel,
    e.sbp, e.dbp, e.glu, e.hr, e.spo2, e.bmi,
    e.sbp >= 140 ? 1 : 0, e.dbp >= 90 ? 1 : 0, e.glu >= 7.0 ? 1 : 0,
    e.hr < 55 || e.hr > 100 ? 1 : 0, e.spo2 < 94 ? 1 : 0, e.bmi < 18.5 || e.bmi >= 28 ? 1 : 0,
    e.abnormal, e.archived, e.monitored, e.device, ymd(e.lastCheck)
  ]))
emit('elder_chronic', ['elder_id', 'chronic_name'], elderChronics)
emit('staff', ['id', 'name', 'role_name', 'community_id', 'age', 'phone', 'total_orders', 'avg_response', 'satisfaction', 'status', 'on_duty'],
  staffList.map((s) => [s.id, s.name, s.role, s.communityId, s.age, s.phone, s.orders, s.response, s.satisfaction, s.onDuty ? '在岗' : '休息', s.onDuty]))
emit('staff_skill', ['staff_id', 'role_name', 'indicator', 'score'], staffSkills)
emit('vital_sign', ['elder_id', 'community_id', 'check_time', 'sbp', 'dbp', 'glu', 'hr', 'spo2', 'bmi', 'abnormal_flag', 'device'], vitals)
emit('vital_abnormal', ['elder_id', 'community_id', 'check_time', 'indicator', 'indicator_key', 'value', 'level_name', 'device'], abnormals)
emit('health_daily_stat', ['stat_date', 'community_id', 'indicator_key', 'sample_cnt', 'abnormal_cnt', 'avg_value'], dailyStats)
emit('service_order', ['id', 'elder_id', 'community_id', 'service_type', 'staff_id', 'status', 'create_time', 'finish_time', 'service_start_time', 'duration', 'wait_minutes'], orders)
emit('service_review', ['order_id', 'elder_id', 'community_id', 'rating', 'dim_timely', 'dim_profession', 'dim_attitude', 'dim_match', 'dim_privacy', 'dim_family', 'content', 'create_time'], reviews)
emit('emergency_event', ['id', 'type_name', 'level_name', 'community_id', 'elder_id', 'device', 'trigger_type', 'staff_id',
  'report_time', 'accept_time', 'dispatch_time', 'arrive_time', 'finish_time', 'response_time', 'handle_time', 'status', 'result'], events)
emit('notice', ['level', 'title', 'create_time'], notices)

emit('institution', ['id', 'name', 'type', 'category', 'city', 'district', 'address', 'beds', 'price_month', 'tags', 'facilities', 'intro', 'contact_name', 'contact_phone', 'status', 'applicant_id', 'account_id', 'review_note', 'reviewed_by', 'reviewed_at', 'created_at'],
  institutions.map((row, index) => [...row.slice(0, 15), null, null, '', null, null, `${ymd(addDays(TODAY, -index - 1))} 09:30:00`]))
emit('elder_course', ['id', 'name', 'category', 'teacher', 'schedule', 'place', 'capacity', 'enrolled', 'price', 'intro', 'created_at'],
  COURSES.map((row, index) => [`EC${1001 + index}`, ...row, `${ymd(addDays(TODAY, -index))} 09:00:00`]))
emit('health_product', ['id', 'name', 'category', 'brand', 'price', 'unit', 'stock', 'sales', 'intro', 'created_at'],
  PRODUCTS.map((row, index) => [`HP${1001 + index}`, ...row, `${ymd(addDays(TODAY, -index))} 10:00:00`]))

chunks.push('COMMIT;')
chunks.push('SET UNIQUE_CHECKS = 1;')
chunks.push('SET FOREIGN_KEY_CHECKS = 1;')

const outFile = resolve(__dirname, 'data.sql')
writeFileSync(outFile, chunks.join('\n'), 'utf8')

const sizeMb = (Buffer.byteLength(chunks.join('\n')) / 1024 / 1024).toFixed(2)
console.log(`[gen-data] 老人 ${elders.length} / 慢病标签 ${elderChronics.length} / 人员 ${staffList.length} / 技能 ${staffSkills.length}`)
console.log(`[gen-data] 体征 ${vitals.length} / 异常 ${abnormals.length} / 日统计 ${dailyStats.length}`)
console.log(`[gen-data] 工单 ${orders.length} / 评价 ${reviews.length} / 事件 ${events.length} / 通知 ${notices.length}`)
console.log(`[gen-data] 输出 ${outFile} (${sizeMb} MB)`)
