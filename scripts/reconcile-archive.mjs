/**
 * 档案统计对账：把数据库全量口径与 /api/v1/elder/list 返回的卡片口径逐项比对。
 *
 * 用法（需要数据库口令，脚本本身不保存任何凭据）：
 *   cd server && set -a && . ./db.env.local && set +a && cd ..
 *   node scripts/reconcile-archive.mjs
 *
 * 可选环境变量：
 *   API_BASE  默认 http://127.0.0.1:8080/api/v1
 *   RECON_USER 默认 admin
 *   PASSWORD  默认取 DEMO_PASSWORD
 *   MYSQL_BIN 默认 C:/Program Files/MySQL/MySQL Server 8.0/bin/mysql.exe
 */
import { execFileSync } from 'node:child_process'
import fs from 'node:fs'
import path from 'node:path'

const API = process.env.API_BASE || 'http://127.0.0.1:8080/api/v1'
const USER = process.env.RECON_USER || 'admin'
const PASS = process.env.PASSWORD || process.env.DEMO_PASSWORD || ''
const MYSQL = process.env.MYSQL_BIN || 'C:/Program Files/MySQL/MySQL Server 8.0/bin/mysql.exe'
const DB_PASSWORD = process.env.DB_PASSWORD || ''

// [库字段, 接口字段, 卡片名称]
const FIELDS = [
  ['total', 'total', '在册老人'],
  ['alone', 'alone', '独居老人'],
  ['device_bound', 'deviceBound', '已绑定设备'],
  ['multi_chronic', 'multiChronic', '多重慢病']
]

if (!PASS) { console.error('缺少登录口令：请设置 PASSWORD 或 DEMO_PASSWORD'); process.exit(2) }
if (!DB_PASSWORD) { console.error('缺少 DB_PASSWORD：请先 source server/db.env.local'); process.exit(2) }
if (!fs.existsSync(MYSQL)) { console.error(`找不到 mysql 客户端：${MYSQL}`); process.exit(2) }

const sql = fs.readFileSync(path.resolve('server/db/reconcile-archive.sql'), 'utf8')
const dbRows = execFileSync(MYSQL, ['--default-character-set=utf8mb4', '-h127.0.0.1', '-P3310', '-uroot', '-N', '-B', 'eldercare'], {
  input: sql,
  env: { ...process.env, MYSQL_PWD: DB_PASSWORD },
  encoding: 'utf8'
}).trim().split('\n').map((line) => line.split('\t'))

const expected = new Map()
for (const row of dbRows) {
  const [scope, total, alone, deviceBound, multiChronic] = row
  expected.set(scope === 'NULL' ? 'ALL' : scope, { total, alone, device_bound: deviceBound, multi_chronic: multiChronic })
}

const login = await fetch(`${API}/auth/login`, {
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ username: USER, password: PASS })
}).then((r) => r.json())
if (login.code !== 0) { console.error('登录失败:', login.message); process.exit(1) }
const token = login.data.accessToken

let failures = 0
const scopes = [...expected.keys()].sort((a, b) => (a === 'ALL' ? -1 : b === 'ALL' ? 1 : a.localeCompare(b)))
for (const scope of scopes) {
  const query = new URLSearchParams({ size: '1' })
  if (scope !== 'ALL') query.set('community', scope)
  const res = await fetch(`${API}/elder/list?${query}`, { headers: { Authorization: `Bearer ${token}` } }).then((r) => r.json())
  if (res.code !== 0) { console.log(`${scope}\t接口失败\t${res.message}`); failures += 1; continue }
  const stats = res.data.stats || {}
  const want = expected.get(scope)
  const diffs = FIELDS.filter(([, apiKey, ,]) => true).filter(([dbKey, apiKey]) => String(stats[apiKey] ?? '') !== String(want[dbKey]))
  if (diffs.length) {
    failures += 1
    console.log(`${scope}\t不一致\t` + diffs.map(([dbKey, apiKey, name]) => `${name} 接口=${stats[apiKey]} 库=${want[dbKey]}`).join('；'))
  } else {
    console.log(`${scope}\t一致\t在册 ${want.total} / 独居 ${want.alone} / 绑定 ${want.device_bound} / 多重慢病 ${want.multi_chronic}`)
  }
}

console.log(failures ? `\n对账未通过：${failures} 个范围存在差异` : '\n对账通过：全部范围卡片口径与数据库一致')
process.exit(failures ? 1 : 0)
