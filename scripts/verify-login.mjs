import puppeteer from 'puppeteer-core'
import fs from 'node:fs'
import path from 'node:path'

const CHROME = 'C:/Program Files/Google/Chrome/Application/chrome.exe'
const BASE = 'http://127.0.0.1:5173/#'
const OUT = path.resolve('.shots/login-check')
fs.mkdirSync(OUT, { recursive: true })

const PAGES = [
  { hash: '/dashboard', name: '01-dashboard' },
  { hash: '/health', name: '02-health' },
  { hash: '/service', name: '03-service' },
  { hash: '/emergency', name: '04-emergency' },
  { hash: '/staff', name: '05-staff' },
  { hash: '/archive', name: '06-archive' }
]

// 账号口令只从环境变量读取，仓库里不保存任何演示口令
if (!process.env.U || !process.env.P) {
  console.error('请用环境变量传入账号口令，例如：U=admin P=你的口令 node scripts/verify-login.mjs')
  process.exit(2)
}

const browser = await puppeteer.launch({
  executablePath: CHROME,
  headless: 'new',
  args: ['--no-sandbox', '--disable-gpu', '--hide-scrollbars']
})

const page = await browser.newPage()
await page.setViewport({ width: 1600, height: 980 })
const errors = []
page.on('pageerror', (e) => errors.push(`[pageerror] ${e.message}`))
page.on('console', (m) => {
  if (m.type() === 'error') errors.push(`[console] ${m.text()}`)
})
const forbidden = new Set()
page.on('response', (r) => {
  if (r.status() === 403) forbidden.add(r.url())
})

await page.goto(`${BASE}/login`, { waitUntil: 'networkidle0', timeout: 45000 })
await page.type('input[placeholder="账号"]', process.env.U || 'admin')
await page.type('input[placeholder="密码"]', process.env.P || '')
await page.click('button.submit')
await page.waitForFunction(() => !location.hash.includes('/login'), { timeout: 20000 })
await new Promise((r) => setTimeout(r, 1500))
console.log('登录后 URL:', page.url())

const report = []
for (const p of PAGES) {
  await page.goto(`${BASE}${p.hash}`, { waitUntil: 'networkidle0', timeout: 45000 })
  await new Promise((r) => setTimeout(r, 2200))
  const stat = await page.evaluate(() => {
    const canvases = [...document.querySelectorAll('canvas')]
    const blank = canvases.filter((c) => c.width === 0 || c.height === 0).length
    const empties = [...document.querySelectorAll('.chart__empty')].map((n) => n.textContent.trim())
    const alerts = [...document.querySelectorAll('[role="alert"]')].map((n) => n.textContent.trim())
    const tableRows = document.querySelectorAll('.el-table__body tbody tr').length
    return { canvases: canvases.length, blank, empties, alerts, tableRows, title: document.title }
  })
  await page.screenshot({ path: path.join(OUT, `${p.name}.png`) })
  report.push({ page: p.hash, ...stat })
  console.log(JSON.stringify({ page: p.hash, ...stat }))
}

console.log('错误数:', errors.length)
if (errors.length) console.log([...new Set(errors)].slice(0, 10).join('\n'))
console.log('403 接口:', [...forbidden].join('\n'))
await browser.close()
