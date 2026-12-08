/**
 * PPT 素材截图脚本（仅开发用，不参与打包）
 * 用法：node scripts/capture-ppt-shots.mjs [REPO_URL]
 *
 * 截取演示站 7 个页面（16:9 视口）+ 可选 GitHub 仓库页，
 * 输出到 .shots/ppt/
 */
import puppeteer from 'puppeteer-core'
import fs from 'node:fs'
import path from 'node:path'

const CHROME = 'C:/Program Files/Google/Chrome/Application/chrome.exe'
const BASE = process.env.BASE || 'https://37l9lop7qg0d0yrzm7x.traesite.cn/#'
const REPO_URL = process.argv[2] || ''
const OUT = path.resolve('.shots/ppt')
fs.mkdirSync(OUT, { recursive: true })

const PAGES = [
  { hash: '/portal', name: '00-门户首页' },
  { hash: '/dashboard', name: '01-数据驾驶舱' },
  { hash: '/health', name: '02-健康指标分析' },
  { hash: '/service', name: '03-服务需求分析' },
  { hash: '/emergency', name: '04-紧急事件监测' },
  { hash: '/staff', name: '05-人员分布与响应' },
  { hash: '/archive', name: '06-老人健康档案' }
]

const browser = await puppeteer.launch({
  executablePath: CHROME,
  headless: 'new',
  args: ['--no-sandbox', '--disable-gpu', '--hide-scrollbars']
})

for (const p of PAGES) {
  const page = await browser.newPage()
  await page.setViewport({ width: 1600, height: 900, deviceScaleFactor: 1 })
  await page.emulateMediaFeatures([{ name: 'prefers-color-scheme', value: 'light' }])
  await page.evaluateOnNewDocument(() => {
    try { localStorage.setItem('care-color-theme', 'light') } catch { /* 忽略 */ }
  })
  await page.goto(`${BASE}${p.hash}`, { waitUntil: 'networkidle0', timeout: 60000 })
  await new Promise((r) => setTimeout(r, 2000))
  const file = path.join(OUT, `${p.name}.png`)
  await page.screenshot({ path: file })
  console.log(`已截取 ${p.name}.png`)
  await page.close()
}

if (REPO_URL) {
  const page = await browser.newPage()
  await page.setViewport({ width: 1600, height: 900, deviceScaleFactor: 1 })
  await page.goto(REPO_URL, { waitUntil: 'domcontentloaded', timeout: 120000 })
  await new Promise((r) => setTimeout(r, 9000))
  await page.screenshot({ path: path.join(OUT, 'repo.png') })
  console.log('已截取 repo.png')
  await page.close()
}

await browser.close()
console.log(`\n输出目录：${OUT}`)
