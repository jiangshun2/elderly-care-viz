/**
 * 项目展示 PPT 生成脚本（仅开发用，不参与打包）
 * 用法：node scripts/build-ppt.mjs <姓名> <GitHub仓库URL>
 * 截图素材来自 .shots/ppt/（由 capture-ppt-shots.mjs 生成，需先截取 repo.png）
 */
import PptxGenJS from 'pptxgenjs'
import fs from 'node:fs'
import path from 'node:path'

const MEMBER = process.argv[2] || ''
const REPO_URL = process.argv[3] || ''
if (!MEMBER || !REPO_URL) {
  console.error('用法：node scripts/build-ppt.mjs <姓名> <GitHub仓库URL>')
  process.exit(2)
}

const SHOTS = path.resolve('.shots/ppt')
const OUT = path.resolve('社区养老服务与健康监测可视化系统-项目展示.pptx')

/* ---------------- 设计令牌（沿用项目设计系统 variables.scss） ---------------- */
const C = {
  bg: 'F1F4F9',
  surface: 'FFFFFF',
  ink: '17223A',
  muted: '5B6880',
  faint: '96A2B6',
  accent: '3A6FF0',
  accentDark: '2A56C4',
  teal: '12B0A4',
  amber: 'F2A63B',
  red: 'E5544B',
  hairline: 'E4E9F2'
}
const FONT = 'Microsoft YaHei'
const PAGE_W = 13.333
const PAGE_H = 7.5
const MARGIN = 0.55

const pptx = new PptxGenJS()
pptx.defineLayout({ name: 'W16x9', width: PAGE_W, height: PAGE_H })
pptx.layout = 'W16x9'

/* ---------------- 基础图元 ---------------- */

/** 短 token 保护：序号、日期、URL、页码等不换行 */
function addToken(slide, text, opts) {
  slide.addText(text, {
    margin: 0, wrap: false, fit: 'shrink', vert: 'horz', fontFace: FONT,
    color: C.muted, fontSize: 11, ...opts
  })
}

/** 页眉：section label + 标题 */
function addHeader(slide, label, title) {
  addToken(slide, label, { x: MARGIN, y: 0.34, w: 6, h: 0.26, fontSize: 11.5, bold: true, color: C.accent, charSpacing: 2 })
  slide.addText(title, { x: MARGIN, y: 0.62, w: PAGE_W - MARGIN * 2, h: 0.5, fontFace: FONT, fontSize: 22, bold: true, color: C.ink, margin: 0, wrap: false, fit: 'shrink' })
  slide.addShape('rect', { x: MARGIN, y: 1.22, w: 0.5, h: 0.045, fill: { color: C.accent }, line: { type: 'none' } })
  slide.addShape('rect', { x: MARGIN + 0.54, y: 1.22, w: 0.22, h: 0.045, fill: { color: C.teal }, line: { type: 'none' } })
}

/** 页脚：分隔线 + 项目名 + 页码 */
function addFooter(slide, pageNo, total) {
  slide.addShape('rect', { x: MARGIN, y: PAGE_H - 0.42, w: PAGE_W - MARGIN * 2, h: 0.01, fill: { color: C.hairline }, line: { type: 'none' } })
  addToken(slide, '社区养老服务与健康监测可视化系统', { x: MARGIN, y: PAGE_H - 0.34, w: 4, h: 0.22, fontSize: 9.5, color: C.faint })
  addToken(slide, `${String(pageNo).padStart(2, '0')} / ${String(total).padStart(2, '0')}`, { x: PAGE_W - MARGIN - 1.2, y: PAGE_H - 0.34, w: 1.2, h: 0.22, fontSize: 9.5, color: C.faint, align: 'right' })
}

/** 截图面板：16:9 原图直接放入，带描边与轻阴影 */
function addShot(slide, file, x, y, w) {
  const h = (w * 9) / 16
  slide.addImage({
    path: path.join(SHOTS, file), x, y, w, h,
    line: { color: C.hairline, width: 1 },
    shadow: { type: 'outer', color: '17223A', opacity: 0.14, blur: 10, offset: 3, angle: 90 }
  })
  return h
}

/* ---------------- 幻灯片 1：封面 ---------------- */
{
  const s = pptx.addSlide()
  s.background = { color: C.bg }
  // 顶部品牌渐变条（两段拼色）
  s.addShape('rect', { x: 0, y: 0, w: PAGE_W * 0.62, h: 0.09, fill: { color: C.accent }, line: { type: 'none' } })
  s.addShape('rect', { x: PAGE_W * 0.62, y: 0, w: PAGE_W * 0.38, h: 0.09, fill: { color: C.teal }, line: { type: 'none' } })

  addToken(s, '项目展示汇报 · PROJECT PRESENTATION', { x: MARGIN, y: 1.15, w: 7, h: 0.3, fontSize: 12, bold: true, color: C.accent, charSpacing: 3 })
  s.addText('社区养老服务与健康监测可视化系统', { x: MARGIN, y: 1.62, w: 7.4, h: 1.0, fontFace: FONT, fontSize: 34, bold: true, color: C.ink, margin: 0, wrap: false, fit: 'shrink' })
  s.addText('面向社区养老服务机构的数据驾驶舱与服务门户', { x: MARGIN, y: 2.66, w: 7.4, h: 0.4, fontFace: FONT, fontSize: 15, color: C.muted, margin: 0, wrap: false, fit: 'shrink' })

  // 信息块
  const infoY = 3.75
  s.addShape('rect', { x: MARGIN, y: infoY, w: 0.05, h: 1.28, fill: { color: C.accent }, line: { type: 'none' } })
  s.addText([
    { text: '汇报成员', options: { fontSize: 10.5, color: C.faint, breakLine: true } },
    { text: MEMBER, options: { fontSize: 16, bold: true, color: C.ink, breakLine: true } },
    { text: ' ', options: { fontSize: 6, breakLine: true } },
    { text: '项目仓库', options: { fontSize: 10.5, color: C.faint, breakLine: true } },
    { text: REPO_URL, options: { fontSize: 12, color: C.accent, breakLine: true } },
    { text: ' ', options: { fontSize: 6, breakLine: true } },
    { text: '技术栈　Vue 3 · Spring Boot 3 · MySQL 8 · ECharts 5', options: { fontSize: 11, color: C.muted } }
  ], { x: MARGIN + 0.22, y: infoY + 0.04, w: 6.6, h: 1.3, fontFace: FONT, margin: 0, valign: 'top', lineSpacingMultiple: 1.15 })

  // 右侧封面图（门户首页截图，16:9 原比例）
  addShot(s, '00-门户首页.png', 8.35, 1.62, 4.45)
  addToken(s, '在线演示站运行截图', { x: 8.35, y: 4.2, w: 4.45, h: 0.24, fontSize: 10, color: C.faint })

  addToken(s, '2026-12', { x: MARGIN, y: PAGE_H - 0.6, w: 2, h: 0.26, fontSize: 11, color: C.faint })
}

/* ---------------- 幻灯片 2：成员介绍 ---------------- */
{
  const s = pptx.addSlide()
  s.background = { color: C.surface }
  addHeader(s, '成员介绍 · MEMBER', '汇报成员与项目仓库')

  // 左侧信息
  addToken(s, '姓名', { x: MARGIN, y: 1.75, w: 2, h: 0.26, fontSize: 11, color: C.faint, charSpacing: 2 })
  s.addText(MEMBER, { x: MARGIN, y: 2.05, w: 4.6, h: 0.7, fontFace: FONT, fontSize: 30, bold: true, color: C.ink, margin: 0, wrap: false, fit: 'shrink' })
  s.addShape('rect', { x: MARGIN, y: 2.95, w: 4.4, h: 0.01, fill: { color: C.hairline }, line: { type: 'none' } })

  addToken(s, 'GitHub 仓库', { x: MARGIN, y: 3.2, w: 4, h: 0.26, fontSize: 11, color: C.faint, charSpacing: 2 })
  s.addText(REPO_URL, { x: MARGIN, y: 3.5, w: 4.9, h: 0.34, fontFace: FONT, fontSize: 12.5, color: C.accent, margin: 0, wrap: false, fit: 'shrink', hyperlink: { url: REPO_URL } })

  addToken(s, '在线演示', { x: MARGIN, y: 4.1, w: 4, h: 0.26, fontSize: 11, color: C.faint, charSpacing: 2 })
  s.addText('https://37l9lop7qg0d0yrzm7x.traesite.cn', { x: MARGIN, y: 4.4, w: 4.9, h: 0.34, fontFace: FONT, fontSize: 12.5, color: C.accent, margin: 0, wrap: false, fit: 'shrink', hyperlink: { url: 'https://37l9lop7qg0d0yrzm7x.traesite.cn' } })

  // 右侧仓库截图
  const repoFile = path.join(SHOTS, 'repo.png')
  if (fs.existsSync(repoFile)) {
    addShot(s, 'repo.png', 5.75, 1.7, 7.05)
    addToken(s, 'GitHub 仓库主页截图', { x: 5.75, y: 1.7 + (7.05 * 9) / 16 + 0.12, w: 7.05, h: 0.24, fontSize: 10, color: C.faint })
  }

  addFooter(s, 2, 10)
}

/* ---------------- 幻灯片 3-9：页面逐页展示 ---------------- */
const PAGES = [
  { file: '00-门户首页.png', title: '一站式养老服务门户', points: ['找养老院 / 老年大学 / 适老商品一站可达', '机构入驻与养老咨询在线提交', '访客免登录即可浏览全部内容'] },
  { file: '01-数据驾驶舱.png', title: '数据驾驶舱：全局态势一屏掌握', points: ['6 项核心 KPI 实时总览', '风险分级环形图与生命体征仪表', '供需趋势与事件类型分布联动'] },
  { file: '02-健康指标分析.png', title: '健康指标：异常识别到随访闭环', points: ['指标异常率 / 人数双轨趋势', '慢病构成与社区横向对比', '异常明细随访处置状态机'] },
  { file: '03-服务需求分析.png', title: '服务需求：供需缺口与工单流转', points: ['需求与供给缺口逐日趋势', '星期 × 时段需求热力图', '工单登记、派单到确认全流程'] },
  { file: '04-紧急事件监测.png', title: '紧急事件：处置全链路留痕', points: ['响应时长与 SLA 达标率监测', '上报到结案五阶段处置漏斗', '超时升级与送达确认机制'] },
  { file: '05-人员分布与响应.png', title: '人员分布：配置、技能与响应', points: ['社区人员配置与覆盖率分析', '岗位技能雷达与负荷散点', '响应时长箱线图评估稳定性'] },
  { file: '06-老人健康档案.png', title: '老人档案：全量口径与受控导出', points: ['档案卡片与数据库全量对账', '指标异常值自动标红提示', 'CSV 导出审批与字段级权限'] }
]

PAGES.forEach((p, i) => {
  const s = pptx.addSlide()
  s.background = { color: C.bg }
  addHeader(s, `页面展示 ${String(i + 1).padStart(2, '0')} / 07`, p.title)

  // 左侧截图
  addShot(s, p.file, MARGIN, 1.5, 9.35)

  // 右侧看点
  const rx = MARGIN + 9.35 + 0.32
  const rw = PAGE_W - rx - MARGIN
  s.addShape('rect', { x: rx, y: 1.5, w: rw, h: 5.26, fill: { color: C.surface }, line: { color: C.hairline, width: 1 } })
  addToken(s, '本页看点', { x: rx + 0.22, y: 1.74, w: rw - 0.44, h: 0.26, fontSize: 11, bold: true, color: C.accent, charSpacing: 2 })
  s.addShape('rect', { x: rx + 0.22, y: 2.06, w: 0.34, h: 0.035, fill: { color: C.teal }, line: { type: 'none' } })
  const items = p.points.map((text) => ({ text, options: { bullet: { code: '25AA', color: C.accent }, fontSize: 12, color: C.muted, lineSpacingMultiple: 1.25, paraSpaceAfter: 10 } }))
  s.addText(items, { x: rx + 0.22, y: 2.3, w: rw - 0.44, h: 4.2, fontFace: FONT, margin: 0, valign: 'top' })

  addFooter(s, 3 + i, 10)
})

/* ---------------- 幻灯片 10：结尾 ---------------- */
{
  const s = pptx.addSlide()
  s.background = { color: C.surface }
  s.addShape('rect', { x: 0, y: PAGE_H - 0.09, w: PAGE_W * 0.62, h: 0.09, fill: { color: C.accent }, line: { type: 'none' } })
  s.addShape('rect', { x: PAGE_W * 0.62, y: PAGE_H - 0.09, w: PAGE_W * 0.38, h: 0.09, fill: { color: C.teal }, line: { type: 'none' } })

  s.addText('谢谢观看', { x: 0, y: 2.3, w: PAGE_W, h: 0.9, fontFace: FONT, fontSize: 36, bold: true, color: C.ink, align: 'center', margin: 0 })
  s.addText('社区养老服务与健康监测可视化系统', { x: 0, y: 3.3, w: PAGE_W, h: 0.4, fontFace: FONT, fontSize: 15, color: C.muted, align: 'center', margin: 0, wrap: false, fit: 'shrink' })

  const y = 4.15
  addToken(s, '项目仓库', { x: PAGE_W / 2 - 3.6, y, w: 1.6, h: 0.26, fontSize: 11, color: C.faint, align: 'right' })
  s.addText(REPO_URL, { x: PAGE_W / 2 - 1.85, y: y - 0.02, w: 4.4, h: 0.3, fontFace: FONT, fontSize: 12.5, color: C.accent, margin: 0, wrap: false, fit: 'shrink', hyperlink: { url: REPO_URL } })
  addToken(s, '在线演示', { x: PAGE_W / 2 - 3.6, y: y + 0.42, w: 1.6, h: 0.26, fontSize: 11, color: C.faint, align: 'right' })
  s.addText('https://37l9lop7qg0d0yrzm7x.traesite.cn', { x: PAGE_W / 2 - 1.85, y: y + 0.4, w: 4.4, h: 0.3, fontFace: FONT, fontSize: 12.5, color: C.accent, margin: 0, wrap: false, fit: 'shrink', hyperlink: { url: 'https://37l9lop7qg0d0yrzm7x.traesite.cn' } })

  addToken(s, `${MEMBER} · 2026-12`, { x: 0, y: 5.3, w: PAGE_W, h: 0.28, fontSize: 11, color: C.faint, align: 'center' })
}

await pptx.writeFile({ fileName: OUT })
console.log(`已生成：${OUT}`)
console.log(`幻灯片数量：${pptx.slides.length}`)
