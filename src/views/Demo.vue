<template>
  <div class="demo-shell">
    <header class="demo-nav">
      <router-link class="demo-brand" to="/portal" aria-label="返回养老服务门户">
        <span class="demo-brand__mark"><AppIcon name="heart" :size="18" /></span>
        <span>
          <strong>社区养老服务</strong>
          <small>WEB EXPERIENCE</small>
        </span>
      </router-link>

      <div class="demo-nav__center">
        <span class="demo-nav__active">产品体验 Demo</span>
        <span>五端 · 八模块</span>
      </div>

      <div class="demo-nav__actions">
        <span class="demo-status"><i></i> 演示数据</span>
        <router-link class="demo-login" to="/login">进入系统 <span>↗</span></router-link>
      </div>
    </header>

    <main class="demo-main">
      <section class="demo-hero">
        <div class="hero-copy">
          <p class="eyebrow">COMMUNITY ELDERCARE / WEB EXPERIENCE</p>
          <h1>让每一次照护<br /><em>都有下一步</em></h1>
          <p class="hero-copy__desc">
            从健康异常到社区随访，从服务申请到紧急处置，五个网页端入口共同记录一位老人的照护轨迹。
          </p>
          <div class="hero-copy__actions">
            <router-link class="button button--primary" to="/portal">浏览养老服务 <span>↗</span></router-link>
          </div>
          <div class="hero-proof">
            <span><b>12</b> 个社区</span>
            <span><b>3,860</b> 位老人</span>
            <span><b>8</b> 个业务模块</span>
          </div>
        </div>

        <div class="hero-preview" aria-label="当前照护工作台预览">
          <div class="preview-glow"></div>
          <div class="preview-window">
            <div class="preview-window__top">
              <div class="window-dots"><i></i><i></i><i></i></div>
              <span>照护工作台</span>
              <span class="preview-window__date">12 月 08 日 · 周二</span>
            </div>
            <div class="preview-window__body">
              <div class="preview-side">
                <span class="preview-side__logo"><AppIcon name="heart" :size="14" /></span>
                <span class="preview-side__line is-active"></span>
                <span class="preview-side__line"></span>
                <span class="preview-side__line"></span>
                <span class="preview-side__line"></span>
              </div>
              <div class="preview-content">
                <div class="preview-content__head">
                  <div>
                    <span class="preview-kicker">今日照护概览</span>
                    <strong>社区运营状态</strong>
                  </div>
                  <span class="preview-avatar">管</span>
                </div>
                <div class="preview-stats">
                  <div v-for="stat in previewStats" :key="stat.label" class="preview-stat">
                    <span>{{ stat.label }}</span>
                    <strong>{{ stat.value }}</strong>
                    <small :class="stat.tone">{{ stat.note }}</small>
                  </div>
                </div>
                <div class="preview-chart">
                  <div class="preview-chart__head"><span>服务与健康趋势</span><small>近 30 天</small></div>
                  <svg viewBox="0 0 420 118" role="img" aria-label="服务与健康趋势示意图">
                    <defs>
                      <linearGradient id="demo-area" x1="0" y1="0" x2="0" y2="1">
                        <stop offset="0" stop-color="var(--c-primary)" stop-opacity=".28" />
                        <stop offset="1" stop-color="var(--c-primary)" stop-opacity="0" />
                      </linearGradient>
                    </defs>
                    <path class="chart-grid" d="M0 24H420M0 59H420M0 94H420" />
                    <path class="chart-area" d="M0 88 C32 74 44 81 68 63 S108 78 130 55 S164 61 188 45 S220 63 244 49 S280 66 304 38 S340 61 362 43 S395 48 420 22 V118 H0 Z" />
                    <path class="chart-line" d="M0 88 C32 74 44 81 68 63 S108 78 130 55 S164 61 188 45 S220 63 244 49 S280 66 304 38 S340 61 362 43 S395 48 420 22" />
                    <path class="chart-line chart-line--secondary" d="M0 101 C30 88 51 97 73 84 S106 91 130 77 S165 82 188 67 S218 84 244 72 S280 87 304 61 S340 80 362 67 S396 73 420 45" />
                    <circle cx="304" cy="38" r="4" class="chart-dot" />
                  </svg>
                </div>
              </div>
            </div>
          </div>
          <div class="preview-note preview-note--left"><span class="note-icon"><AppIcon name="heart" :size="14" /></span><span><b>健康异常已跟进</b><small>张阿姨 · 10 分钟前</small></span></div>
          <div class="preview-note preview-note--right"><span class="note-icon note-icon--amber"><AppIcon name="clock" :size="14" /></span><span><b>待处理工单 12</b><small>今日完成率 94.6%</small></span></div>
        </div>
      </section>

      <section class="demo-service">
        <div class="section-heading section-heading--compact">
          <div>
            <p class="eyebrow">PUBLIC SERVICE PORTAL</p>
            <h2>访客和子女都能使用的养老服务</h2>
          </div>
          <router-link class="text-link" to="/portal">查看完整门户 <span>↗</span></router-link>
        </div>
        <div class="service-grid">
          <router-link v-for="service in services" :key="service.title" class="service-card" :to="service.to">
            <span class="service-card__icon" :class="`service-card__icon--${service.tone}`"><AppIcon :name="service.icon" :size="19" /></span>
            <span class="service-card__body"><strong>{{ service.title }}</strong><small>{{ service.detail }}</small></span>
            <span class="service-card__arrow">↗</span>
          </router-link>
        </div>
      </section>

      <section class="demo-journey">
        <div class="journey-copy">
          <p class="eyebrow">ONE CARE JOURNEY</p>
          <h2>一次异常，如何变成一次完整照护</h2>
          <p>把健康数据、任务、通知和结果串在同一条时间线上，社区每一次处理都能被看见、被追踪、被复盘。</p>
          <button class="button button--primary" type="button" @click="toggleJourney">
            {{ journeyOpen ? '收起流程' : '展开照护流程' }} <span>{{ journeyOpen ? '↑' : '↓' }}</span>
          </button>
        </div>
        <div class="journey-track" :class="{ 'is-open': journeyOpen }">
          <div v-for="(step, index) in journey" :key="step.title" class="journey-step">
            <span class="journey-step__dot">0{{ index + 1 }}</span>
            <span class="journey-step__body"><b>{{ step.title }}</b><small>{{ step.detail }}</small></span>
          </div>
        </div>
      </section>
    </main>

    <footer class="demo-footer">
      <span>社区养老服务与健康监测可视化系统</span>
      <span>网页端体验 Demo · 模拟数据</span>
    </footer>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import AppIcon from '@/components/AppIcon.vue'

const journeyOpen = ref(false)

const previewStats = [
  { label: '在册老人', value: '3,860', note: '稳定', tone: 'is-green' },
  { label: '今日服务', value: '1,284', note: '+12.4%', tone: 'is-blue' },
  { label: '待处理事件', value: '17', note: '3 件紧急', tone: 'is-red' }
]

const services = [
  { title: '找养老院', detail: '机构信息与入住咨询', icon: 'building', tone: 'blue', to: '/portal/institutions' },
  { title: '老年大学', detail: '课程报名与活动安排', icon: 'service', tone: 'teal', to: '/portal/courses' },
  { title: '养老商品', detail: '适老好物与购买记录', icon: 'health', tone: 'amber', to: '/portal/products' },
  { title: '养老咨询', detail: '向社区和机构提问', icon: 'bell', tone: 'purple', to: '/portal/consult' }
]

const journey = [
  { title: '指标异常', detail: '血压数据超过规则阈值' },
  { title: '通知家属', detail: '授权子女收到健康提醒' },
  { title: '工作人员复核', detail: '联系老人并安排复测' },
  { title: '社区服务', detail: '必要时创建上门服务工单' },
  { title: '记录结果', detail: '确认、评价与后续复盘' }
]

function toggleJourney() {
  journeyOpen.value = !journeyOpen.value
}

</script>

<style lang="scss" scoped>
.demo-shell {
  min-height: 100dvh;
  overflow-x: hidden;
  color: $text-1;
  background:
    radial-gradient(900px 440px at 86% 0%, color-mix(in srgb, $primary 9%, transparent), transparent 70%),
    radial-gradient(760px 360px at 3% 28%, color-mix(in srgb, $teal 7%, transparent), transparent 66%),
    $bg;
}

.demo-nav {
  width: min(1320px, calc(100% - 56px));
  margin: 0 auto;
  min-height: 76px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  border-bottom: 1px solid color-mix(in srgb, $border 74%, transparent);
}

.demo-brand {
  display: inline-flex;
  align-items: center;
  gap: 11px;
  color: $text-1;
}

.demo-brand__mark {
  width: 35px;
  height: 35px;
  display: grid;
  place-items: center;
  border-radius: 11px;
  color: #fff;
  background: linear-gradient(135deg, $primary, $teal);
  box-shadow: 0 8px 18px color-mix(in srgb, $primary 20%, transparent);
}

.demo-brand strong,
.demo-brand small {
  display: block;
}

.demo-brand strong {
  font-size: 13px;
  letter-spacing: .02em;
}

.demo-brand small {
  margin-top: 2px;
  color: $text-3;
  font-size: 8px;
  letter-spacing: .16em;
}

.demo-nav__center {
  display: flex;
  align-items: center;
  gap: 24px;
  color: $text-3;
  font-size: 12px;
}

.demo-nav__active {
  color: $text-1;
  font-weight: 600;
}

.demo-nav__actions {
  display: flex;
  align-items: center;
  gap: 18px;
  font-size: 12px;
}

.demo-status {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: var(--c-green-ink);
}

.demo-status i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: $green;
  box-shadow: 0 0 0 4px color-mix(in srgb, $green 13%, transparent);
}

.demo-login,
.text-link {
  color: $primary;
  font-weight: 600;
}

.demo-main {
  width: min(1320px, calc(100% - 56px));
  margin: 0 auto;
}

.demo-hero {
  min-height: 560px;
  display: grid;
  grid-template-columns: minmax(0, .83fr) minmax(560px, 1.17fr);
  align-items: center;
  gap: 60px;
  padding: 66px 0 76px;
}

.eyebrow,
.section-label {
  color: $primary;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: .18em;
}

.hero-copy h1 {
  margin: 18px 0 20px;
  font-size: clamp(42px, 5vw, 74px);
  line-height: 1.05;
  letter-spacing: -.065em;
  font-weight: 700;
}

.hero-copy h1 em {
  color: $primary;
  font-style: normal;
}

.hero-copy__desc {
  max-width: 440px;
  margin: 0;
  color: $text-2;
  font-size: 16px;
  line-height: 1.85;
}

.hero-copy__actions {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 30px;
}

.button {
  min-height: 44px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  padding: 0 17px;
  border: 1px solid transparent;
  border-radius: 9px;
  cursor: pointer;
  font: inherit;
  font-size: 12px;
  font-weight: 600;
  transition: transform .2s ease, box-shadow .2s ease, background .2s ease;
}

.button:hover {
  transform: translateY(-2px);
}

.button--primary {
  color: #fff;
  background: $primary;
  box-shadow: 0 10px 20px color-mix(in srgb, $primary 22%, transparent);
}

.button--primary:hover {
  background: $primary-dark;
  box-shadow: 0 13px 24px color-mix(in srgb, $primary 28%, transparent);
}

.button--ghost {
  color: $text-1;
  background: $panel;
  border-color: $border;
}

.button--dark {
  color: #fff;
  background: $text-1;
}

.hero-proof {
  display: flex;
  gap: 25px;
  margin-top: 38px;
  color: $text-3;
  font-size: 11px;
}

.hero-proof span {
  position: relative;
}

.hero-proof span + span::before {
  content: '';
  position: absolute;
  left: -13px;
  top: 2px;
  width: 1px;
  height: 14px;
  background: $border;
}

.hero-proof b {
  margin-right: 3px;
  color: $text-1;
  font-family: 'DIN Alternate', 'Bahnschrift', Arial, sans-serif;
  font-size: 17px;
}

.hero-preview {
  position: relative;
  min-height: 410px;
  display: grid;
  place-items: center;
}

.preview-glow {
  position: absolute;
  inset: 12% 8% 8%;
  border-radius: 42px;
  background: linear-gradient(135deg, color-mix(in srgb, $primary 15%, transparent), color-mix(in srgb, $teal 11%, transparent));
  filter: blur(24px);
  transform: rotate(-4deg);
}

.preview-window {
  position: relative;
  width: min(100%, 670px);
  overflow: hidden;
  border: 1px solid color-mix(in srgb, $primary 17%, $border);
  border-radius: 17px;
  background: color-mix(in srgb, $panel 94%, transparent);
  box-shadow: $shadow-xl;
  transform: rotate(1deg);
}

.preview-window__top {
  height: 38px;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  border-bottom: 1px solid $border-soft;
  color: $text-2;
  font-size: 10px;
}

.window-dots {
  position: absolute;
  left: 15px;
  display: flex;
  gap: 5px;
}

.window-dots i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: $border;
}

.preview-window__date {
  position: absolute;
  right: 15px;
  color: $text-3;
}

.preview-window__body {
  display: grid;
  grid-template-columns: 48px minmax(0, 1fr);
  min-height: 330px;
}

.preview-side {
  display: flex;
  align-items: center;
  flex-direction: column;
  gap: 18px;
  padding-top: 18px;
  background: color-mix(in srgb, $primary 7%, $panel);
  border-right: 1px solid $border-soft;
}

.preview-side__logo {
  display: grid;
  place-items: center;
  width: 25px;
  height: 25px;
  border-radius: 8px;
  color: #fff;
  background: linear-gradient(135deg, $primary, $teal);
}

.preview-side__line {
  width: 17px;
  height: 17px;
  border-radius: 5px;
  background: $border-soft;
}

.preview-side__line.is-active {
  background: $primary;
  box-shadow: 0 5px 12px color-mix(in srgb, $primary 22%, transparent);
}

.preview-content {
  padding: 24px 26px;
}

.preview-content__head,
.preview-chart__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
}

.preview-kicker,
.preview-content__head strong {
  display: block;
}

.preview-kicker {
  color: $text-3;
  font-size: 9px;
}

.preview-content__head strong {
  margin-top: 5px;
  color: $text-1;
  font-size: 17px;
}

.preview-avatar {
  display: grid;
  place-items: center;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  color: #fff;
  background: $primary;
  font-size: 11px;
  font-weight: 700;
}

.preview-stats {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 9px;
  margin-top: 22px;
}

.preview-stat {
  padding: 11px 12px;
  border: 1px solid $border-soft;
  border-radius: 9px;
  background: $panel-sub;
}

.preview-stat span,
.preview-stat small {
  display: block;
}

.preview-stat span {
  color: $text-3;
  font-size: 9px;
}

.preview-stat strong {
  display: block;
  margin: 5px 0;
  color: $text-1;
  font-family: 'DIN Alternate', 'Bahnschrift', Arial, sans-serif;
  font-size: 20px;
}

.preview-stat small {
  font-size: 9px;
}

.is-green { color: var(--c-green-ink); }
.is-blue { color: $primary; }
.is-red { color: var(--c-red-ink); }

.preview-chart {
  margin-top: 22px;
  padding: 14px 14px 8px;
  border: 1px solid $border-soft;
  border-radius: 10px;
  background: $panel;
}

.preview-chart__head {
  color: $text-2;
  font-size: 10px;
}

.preview-chart__head small {
  color: $text-3;
}

.preview-chart svg {
  display: block;
  width: 100%;
  margin-top: 8px;
}

.chart-grid { fill: none; stroke: $border-soft; stroke-dasharray: 3 4; }
.chart-area { fill: url(#demo-area); }
.chart-line { fill: none; stroke: $primary; stroke-width: 3; stroke-linecap: round; }
.chart-line--secondary { stroke: $teal; stroke-width: 2; stroke-dasharray: 5 5; }
.chart-dot { fill: $primary; stroke: $panel; stroke-width: 3; }

.preview-note {
  position: absolute;
  z-index: 2;
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 10px 12px 10px 10px;
  border: 1px solid color-mix(in srgb, $border 75%, transparent);
  border-radius: 11px;
  background: color-mix(in srgb, $panel 92%, transparent);
  box-shadow: $shadow-lg;
  transform: rotate(-3deg);
}

.preview-note--left { left: -30px; bottom: 38px; }
.preview-note--right { right: -25px; top: 38px; transform: rotate(3deg); }

.note-icon {
  display: grid;
  place-items: center;
  width: 26px;
  height: 26px;
  border-radius: 8px;
  color: var(--c-green-ink);
  background: color-mix(in srgb, $green 14%, transparent);
}

.note-icon--amber {
  color: var(--c-amber-ink);
  background: color-mix(in srgb, $amber 16%, transparent);
}

.preview-note b,
.preview-note small {
  display: block;
}

.preview-note b { color: $text-1; font-size: 10px; }
.preview-note small { margin-top: 3px; color: $text-3; font-size: 9px; }

.demo-workspace,
.demo-service,
.demo-journey {
  padding: 86px 0;
  border-top: 1px solid color-mix(in srgb, $border 76%, transparent);
}

.section-heading {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 30px;
  margin-bottom: 28px;
}

.section-heading h2,
.journey-copy h2 {
  margin: 11px 0 0;
  color: $text-1;
  font-size: clamp(25px, 3vw, 39px);
  letter-spacing: -.045em;
}

.section-heading > p {
  max-width: 260px;
  margin: 0;
  color: $text-3;
  font-size: 12px;
  line-height: 1.7;
}

.role-switcher {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 10px;
  margin-bottom: 16px;
}

.role-tab {
  min-height: 70px;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px;
  border: 1px solid $border;
  border-radius: 11px;
  color: $text-2;
  background: color-mix(in srgb, $panel 82%, transparent);
  cursor: pointer;
  text-align: left;
  transition: transform .2s ease, border-color .2s ease, background .2s ease, box-shadow .2s ease;
}

.role-tab:hover,
.role-tab.is-active {
  transform: translateY(-2px);
  border-color: color-mix(in srgb, var(--role-color) 45%, $border);
  background: color-mix(in srgb, var(--role-color) 9%, $panel);
  box-shadow: $shadow-md;
}

.role-tab__icon {
  display: grid;
  place-items: center;
  width: 32px;
  height: 32px;
  flex-shrink: 0;
  border-radius: 9px;
  color: var(--role-color);
  background: color-mix(in srgb, var(--role-color) 13%, transparent);
}

.role-tab b,
.role-tab small {
  display: block;
}

.role-tab b { color: $text-1; font-size: 12px; }
.role-tab small { margin-top: 4px; color: $text-3; font-size: 10px; }
.role-tab--family { --role-color: #c35481; }
.role-tab--elder { --role-color: #2c9d8d; }
.role-tab--staff { --role-color: #3a6ff0; }
.role-tab--community { --role-color: #7a5bf0; }
.role-tab--system { --role-color: #a86a12; }

.role-layout {
  display: grid;
  grid-template-columns: minmax(0, 1.15fr) minmax(390px, .85fr);
  gap: 16px;
}

.role-focus {
  min-height: 385px;
  position: relative;
  overflow: hidden;
  padding: 28px;
  border: 1px solid color-mix(in srgb, var(--role-color) 18%, $border);
  border-radius: $radius;
  background: linear-gradient(145deg, color-mix(in srgb, var(--role-color) 10%, $panel), $panel 68%);
  box-shadow: $shadow-sm;
}

.role-focus::after {
  content: '';
  position: absolute;
  width: 260px;
  height: 260px;
  right: -100px;
  top: -110px;
  border-radius: 50%;
  background: color-mix(in srgb, var(--role-color) 12%, transparent);
}

.role-focus--family { --role-color: #c35481; }
.role-focus--elder { --role-color: #2c9d8d; }
.role-focus--staff { --role-color: #3a6ff0; }
.role-focus--community { --role-color: #7a5bf0; }
.role-focus--system { --role-color: #a86a12; }

.role-focus__top,
.role-focus__bottom {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 20px;
}

.role-focus__eyebrow {
  color: color-mix(in srgb, var(--role-color) 85%, $text-1);
  font-size: 10px;
  letter-spacing: .14em;
}

.role-focus h3 {
  margin: 11px 0 8px;
  color: $text-1;
  font-size: 29px;
  letter-spacing: -.045em;
}

.role-focus p {
  max-width: 430px;
  margin: 0;
  color: $text-2;
  font-size: 13px;
  line-height: 1.75;
}

.role-focus__badge {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 7px 9px;
  border-radius: 99px;
  color: color-mix(in srgb, var(--role-color) 78%, $text-1);
  background: color-mix(in srgb, var(--role-color) 12%, transparent);
  font-size: 10px;
  white-space: nowrap;
}

.role-metrics {
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
  margin: 34px 0 38px;
}

.role-metric {
  min-height: 104px;
  padding: 14px;
  border: 1px solid color-mix(in srgb, var(--role-color) 13%, $border);
  border-radius: 10px;
  background: color-mix(in srgb, $panel 62%, transparent);
}

.role-metric span,
.role-metric small {
  display: block;
  color: $text-3;
  font-size: 10px;
}

.role-metric strong {
  display: block;
  margin: 12px 0 7px;
  color: $text-1;
  font-family: 'DIN Alternate', 'Bahnschrift', Arial, sans-serif;
  font-size: 23px;
}

.role-next__label,
.role-next strong,
.role-next span:last-child {
  display: block;
}

.role-next__label { color: $text-3; font-size: 10px; }
.role-next strong { margin-top: 4px; color: $text-1; font-size: 14px; }
.role-next span:last-child { margin-top: 3px; color: $text-3; font-size: 10px; }

.module-board {
  padding: 22px;
  border: 1px solid $border;
  border-radius: $radius;
  background: $panel;
  box-shadow: $shadow-sm;
}

.module-board__head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  padding-bottom: 14px;
  border-bottom: 1px solid $border-soft;
}

.module-board h3 { margin: 8px 0 0; font-size: 16px; letter-spacing: -.02em; }
.module-count { color: $primary; font-family: 'DIN Alternate', 'Bahnschrift', Arial, sans-serif; font-size: 20px; }

.module-list { display: grid; }

.module-row {
  display: grid;
  grid-template-columns: 27px minmax(0, 1fr) auto;
  gap: 9px;
  align-items: center;
  padding: 13px 0;
  border: 0;
  border-bottom: 1px solid $border-soft;
  color: inherit;
  background: transparent;
  cursor: pointer;
  text-align: left;
}

.module-row:last-child { border-bottom: 0; padding-bottom: 2px; }
.module-row__index { color: $text-3; font-size: 10px; font-family: 'DIN Alternate', 'Bahnschrift', Arial, sans-serif; }
.module-row__body { min-width: 0; }
.module-row__body b, .module-row__body small { display: block; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.module-row__body b { color: $text-1; font-size: 11px; }
.module-row__body small { margin-top: 4px; color: $text-3; font-size: 9px; }
.module-row__state { color: $text-3; font-size: 9px; }
.module-row.is-selected .module-row__index,
.module-row.is-selected .module-row__body b,
.module-row.is-selected .module-row__state { color: $primary; }

.module-progress {
  display: block;
  height: 3px;
  margin-top: 8px;
  overflow: hidden;
  border-radius: 10px;
  background: $border-soft;
}

.module-progress i {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, $primary, $teal);
}

.section-heading--compact { align-items: center; }
.text-link { font-size: 12px; white-space: nowrap; }

.service-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
}

.service-card {
  min-height: 126px;
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 19px;
  border: 1px solid $border;
  border-radius: 12px;
  background: $panel;
  box-shadow: $shadow-sm;
  transition: transform .2s ease, box-shadow .2s ease, border-color .2s ease;
}

.service-card:hover { transform: translateY(-3px); border-color: color-mix(in srgb, $primary 35%, $border); box-shadow: $shadow-md; }
.service-card__icon { display: grid; place-items: center; width: 34px; height: 34px; flex-shrink: 0; border-radius: 10px; }
.service-card__icon--blue { color: $primary; background: $primary-soft; }
.service-card__icon--teal { color: $teal; background: color-mix(in srgb, $teal 13%, transparent); }
.service-card__icon--amber { color: var(--c-amber-ink); background: color-mix(in srgb, $amber 15%, transparent); }
.service-card__icon--purple { color: $purple; background: color-mix(in srgb, $purple 13%, transparent); }
.service-card__body { flex: 1; min-width: 0; }
.service-card__body strong, .service-card__body small { display: block; }
.service-card__body strong { color: $text-1; font-size: 13px; }
.service-card__body small { margin-top: 8px; color: $text-3; font-size: 10px; line-height: 1.5; }
.service-card__arrow { color: $text-3; font-size: 14px; }

.demo-journey {
  display: grid;
  grid-template-columns: .75fr 1.25fr;
  gap: 74px;
  align-items: center;
}

.journey-copy h2 { max-width: 380px; }
.journey-copy > p:not(.eyebrow) { max-width: 380px; margin: 18px 0 25px; color: $text-2; font-size: 13px; line-height: 1.8; }

.journey-track {
  position: relative;
  display: grid;
  gap: 0;
  padding: 10px 0 10px 4px;
}

.journey-track::before {
  content: '';
  position: absolute;
  left: 19px;
  top: 26px;
  bottom: 26px;
  width: 1px;
  background: linear-gradient($primary, $teal, $amber);
  opacity: .5;
}

.journey-step {
  position: relative;
  display: flex;
  align-items: center;
  gap: 17px;
  min-height: 66px;
}

.journey-step__dot {
  z-index: 1;
  display: grid;
  place-items: center;
  width: 32px;
  height: 32px;
  border: 5px solid $bg;
  border-radius: 50%;
  color: #fff;
  background: $primary;
  font-family: 'DIN Alternate', 'Bahnschrift', Arial, sans-serif;
  font-size: 9px;
}

.journey-step:nth-child(2) .journey-step__dot { background: $teal; }
.journey-step:nth-child(3) .journey-step__dot { background: $purple; }
.journey-step:nth-child(4) .journey-step__dot { background: $amber; }
.journey-step:nth-child(5) .journey-step__dot { background: $green; }
.journey-step__body b, .journey-step__body small { display: block; }
.journey-step__body b { color: $text-1; font-size: 13px; }
.journey-step__body small { margin-top: 4px; color: $text-3; font-size: 11px; }

/* 点击「展开照护流程」后，节点沿时间线依次进入。 */
.journey-track { max-height: 0; overflow: hidden; opacity: 0; transform: translateY(12px); pointer-events: none; transition: max-height .62s ease, opacity .32s ease, transform .62s ease; }
.journey-track.is-open { max-height: 430px; opacity: 1; transform: translateY(0); pointer-events: auto; }
.journey-track::before { transform: scaleY(0); transform-origin: top; transition: transform .55s ease .08s; }
.journey-track.is-open::before { transform: scaleY(1); }
.journey-step { opacity: 0; transform: translateX(18px); transition: opacity .36s ease, transform .46s ease; }
.journey-track.is-open .journey-step { opacity: 1; transform: translateX(0); }
.journey-track.is-open .journey-step:nth-child(1) { transition-delay: .12s; }
.journey-track.is-open .journey-step:nth-child(2) { transition-delay: .24s; }
.journey-track.is-open .journey-step:nth-child(3) { transition-delay: .36s; }
.journey-track.is-open .journey-step:nth-child(4) { transition-delay: .48s; }
.journey-track.is-open .journey-step:nth-child(5) { transition-delay: .60s; }

.demo-footer {
  width: min(1320px, calc(100% - 56px));
  min-height: 78px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  margin: 0 auto;
  border-top: 1px solid color-mix(in srgb, $border 76%, transparent);
  color: $text-3;
  font-size: 10px;
}

@media (max-width: 1120px) {
  .demo-hero { grid-template-columns: 1fr; padding-top: 52px; }
  .hero-copy { max-width: 700px; }
  .hero-preview { justify-content: center; }
  .demo-journey { grid-template-columns: 1fr 1fr; gap: 35px; }
}

@media (max-width: 900px) {
  .demo-nav, .demo-main, .demo-footer { width: min(100% - 32px, 760px); }
  .demo-nav__center { display: none; }
  .demo-hero { min-height: auto; }
  .role-switcher { grid-template-columns: repeat(3, 1fr); }
  .role-layout, .demo-journey { grid-template-columns: 1fr; }
  .module-board { order: -1; }
  .service-grid { grid-template-columns: repeat(2, 1fr); }
}

@media (max-width: 620px) {
  .demo-nav__actions .demo-status { display: none; }
  .demo-hero { padding: 40px 0 58px; }
  .hero-copy h1 { font-size: 48px; }
  .hero-copy__actions, .hero-proof { flex-wrap: wrap; }
  .hero-proof { gap: 17px; }
  .preview-window { transform: none; }
  .preview-note { display: none; }
  .preview-window__date { display: none; }
  .preview-content { padding: 18px; }
  .preview-stats { gap: 6px; }
  .preview-stat { padding: 9px 8px; }
  .preview-stat strong { font-size: 16px; }
  .role-switcher { grid-template-columns: repeat(2, 1fr); }
  .role-metrics { grid-template-columns: 1fr; margin: 26px 0; }
  .role-focus__top, .role-focus__bottom, .section-heading { align-items: flex-start; flex-direction: column; }
  .role-focus { padding: 22px; }
  .service-grid { grid-template-columns: 1fr; }
  .demo-workspace, .demo-service, .demo-journey { padding: 60px 0; }
  .demo-footer { align-items: flex-start; flex-direction: column; justify-content: center; padding: 20px 0; }
}

@media (prefers-reduced-motion: reduce) {
  .button, .role-tab, .service-card { transition: none; }
  .button:hover, .role-tab:hover, .service-card:hover { transform: none; }
  .journey-track, .journey-track::before, .journey-step { transition: none; transform: none; }
  .journey-track { max-height: none; opacity: 1; }
  .journey-track:not(.is-open) { display: none; }
  .journey-step { opacity: 1; }
}
</style>
