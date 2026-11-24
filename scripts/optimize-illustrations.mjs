/**
 * 插画优化：抠图结果 → 裁掉透明边 → 缩放到目标尺寸 → 输出 WebP（主）+ PNG（回退）。
 *
 * 用法：node scripts/optimize-illustrations.mjs
 * 依赖：本机 Chrome（puppeteer-core 已在 devDependencies），无需任何图像库。
 */
import puppeteer from 'puppeteer-core'
import fs from 'node:fs'
import path from 'node:path'

const CHROME = 'C:/Program Files/Google/Chrome/Application/chrome.exe'
const RAW = path.resolve('src/assets/illustrations/raw')
const OUT = path.resolve('src/assets/illustrations')

// 不同用途给不同尺寸：登录主视觉更大，空态插画按展示尺寸给 2 倍余量
const TARGETS = {
  'hero-login': 720,
  'community-safe': 420,
  'health-care': 420,
  'home-service': 420,
  'emergency-response': 420,
  'staff-roster': 420,
  'elder-archive': 420,
  'admin-audit': 420,
  'institution': 460,
  'university': 460,
  'wellness': 460,
  'partnership': 460,
  'product-medical': 460,
  'product-care': 460,
  'product-nutrition': 460,
  'course-health': 460,
  'course-activity': 460,
  'institution-care': 460
}

const browser = await puppeteer.launch({ executablePath: CHROME, headless: 'new', args: ['--no-sandbox', '--disable-gpu'] })
const page = await browser.newPage()
await page.setContent('<!doctype html><meta charset="utf-8"><body></body>')

// 抠图素材按裁切后缩放；横幅等不透明素材单独指定宽度
const HERO = { 'hero-landing-clean.png': 1200 }
const files = fs.readdirSync(RAW).filter((f) => f.endsWith('-cut.png') || f in HERO)
for (const file of files) {
  const isHero = file in HERO
  const name = isHero ? file.replace('.png', '') : file.replace('-cut.png', '')
  const target = isHero ? HERO[file] : (TARGETS[name] || 420)
  const b64 = fs.readFileSync(path.join(RAW, file)).toString('base64')

  const result = await page.evaluate(async (dataUrl, width, trim) => {
    const img = new Image()
    await new Promise((resolve, reject) => { img.onload = resolve; img.onerror = reject; img.src = dataUrl })
    const w = img.width
    const h = img.height
    const canvas = document.createElement('canvas')
    canvas.width = w
    canvas.height = h
    const ctx = canvas.getContext('2d')
    ctx.drawImage(img, 0, 0)

    // 找到非透明像素的包围盒，裁掉四周空白（不透明素材保持原构图）
    const data = ctx.getImageData(0, 0, w, h).data
    let minX = w, minY = h, maxX = 0, maxY = 0
    if (!trim) { minX = 0; minY = 0; maxX = w - 1; maxY = h - 1 }
    for (let y = 0; y < h; y += 2) {
      for (let x = 0; x < w; x += 2) {
        if (data[(y * w + x) * 4 + 3] > 8) {
          if (x < minX) minX = x
          if (x > maxX) maxX = x
          if (y < minY) minY = y
          if (y > maxY) maxY = y
        }
      }
    }
    const pad = 8
    minX = Math.max(0, minX - pad); minY = Math.max(0, minY - pad)
    maxX = Math.min(w - 1, maxX + pad); maxY = Math.min(h - 1, maxY + pad)
    const cw = maxX - minX + 1
    const ch = maxY - minY + 1

    const scale = Math.min(width / cw, width / ch)
    const ow = Math.max(1, Math.round(cw * scale))
    const oh = Math.max(1, Math.round(ch * scale))
    const out = document.createElement('canvas')
    out.width = ow
    out.height = oh
    const octx = out.getContext('2d')
    octx.imageSmoothingQuality = 'high'
    octx.drawImage(img, minX, minY, cw, ch, 0, 0, ow, oh)

    return {
      webp: out.toDataURL('image/webp', 0.86).split(',')[1],
      png: out.toDataURL(trim ? 'image/png' : 'image/jpeg', trim ? undefined : 0.86).split(',')[1],
      width: ow,
      height: oh
    }
  }, `data:image/png;base64,${b64}`, target, !isHero)

  fs.writeFileSync(path.join(OUT, `${name}.webp`), Buffer.from(result.webp, 'base64'))
  const fallbackExt = isHero ? 'jpg' : 'png'
  fs.writeFileSync(path.join(OUT, `${name}.${fallbackExt}`), Buffer.from(result.png, 'base64'))
  const size = (ext) => fs.statSync(path.join(OUT, `${name}.${ext}`)).size
  console.log(`${name.padEnd(20)} ${result.width}x${result.height}  webp ${Math.round(size('webp') / 1024)}KB  ${isHero ? 'jpg' : 'png'} ${Math.round(size(isHero ? 'jpg' : 'png') / 1024)}KB`)
}

await browser.close()
