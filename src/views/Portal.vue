<template>
  <div class="page">
    <section class="portal-hero">
      <div class="portal-hero__text">
        <p class="eyebrow">养老服务平台</p>
        <h1>找养老院 · 上老年大学 · 买养老保健品</h1>
        <p class="intro">面向普通用户的养老服务入口：浏览机构与课程、选购适老用品、机构申请入驻、提交养老咨询都可以直接在这里完成。</p>
        <div class="portal-hero__actions">
          <el-button type="primary" @click="router.push('/portal/institutions')">找养老院</el-button>
          <el-button @click="router.push('/portal/apply')">机构入驻</el-button>
          <el-button @click="router.push('/portal/consult')">养老咨询</el-button>
        </div>
      </div>
      <ArtImage :webp="heroWebp" :png="heroPng" alt="社区养老服务场景插画：护理员搀扶社区老人" :width="720" :height="636" :size="220" eager />
    </section>

    <section class="grid-12">
      <div class="col-3" v-for="entry in entries" :key="entry.path">
        <button type="button" class="portal-entry" @click="router.push(entry.path)">
          <span class="portal-entry__icon" :style="{ background: entry.soft, color: entry.color }">
            <AppIcon :name="entry.icon" :size="22" />
          </span>
          <span class="portal-entry__name">{{ entry.name }}</span>
          <span class="portal-entry__desc">{{ entry.desc }}</span>
        </button>
      </div>
    </section>

    <section class="grid-12">
      <div class="col-12">
        <PanelBox title="平台概览" sub="已审核上线的养老服务资源">
          <div class="portal-stats">
            <div v-for="item in stats" :key="item.label" class="portal-stat">
              <span class="portal-stat__value">{{ item.value }}</span>
              <span class="portal-stat__label">{{ item.label }}</span>
            </div>
          </div>
        </PanelBox>
      </div>
    </section>

    <section class="grid-12">
      <div class="col-6">
        <PanelBox title="热门养老院" sub="按月费从低到高">
          <template #extra>
            <el-button link type="primary" @click="router.push('/portal/institutions')">查看全部</el-button>
          </template>
          <ul class="portal-list">
            <li v-for="row in institutions" :key="row.id" class="portal-list__item">
              <div>
                <strong>{{ row.name }}</strong>
                <span class="muted">{{ row.city }} · {{ row.district }} · {{ row.category }} · {{ row.beds }} 床位</span>
              </div>
              <span class="portal-list__price">{{ row.priceMonth }} 元/月</span>
            </li>
            <li v-if="!institutions.length" class="muted">暂无机构数据</li>
          </ul>
        </PanelBox>
      </div>
      <div class="col-6">
        <PanelBox title="老年大学新课" sub="社区就近可学">
          <template #extra>
            <el-button link type="primary" @click="router.push('/portal/courses')">查看全部</el-button>
          </template>
          <ul class="portal-list">
            <li v-for="row in courses" :key="row.id" class="portal-list__item">
              <div>
                <strong>{{ row.name }}</strong>
                <span class="muted">{{ row.category }} · {{ row.teacher }} · {{ row.schedule }}</span>
              </div>
              <span class="portal-list__price">{{ row.enrolled }}/{{ row.capacity }} 人</span>
            </li>
            <li v-if="!courses.length" class="muted">暂无课程数据</li>
          </ul>
        </PanelBox>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import PanelBox from '@/components/PanelBox.vue'
import ArtImage from '@/components/ArtImage.vue'
import AppIcon from '@/components/AppIcon.vue'
import { getPortalSummary, getInstitutions, getCourses } from '@/api/modules/portal'
import heroWebp from '@/assets/illustrations/hero-login.webp'
import heroPng from '@/assets/illustrations/hero-login.png'

const router = useRouter()
const summary = ref({})
const institutions = ref([])
const courses = ref([])

const entries = [
  { name: '找养老院', desc: '按城市、价格与特色筛选机构', icon: 'building', color: '#3a6ff0', soft: 'rgba(58,111,240,.1)', path: '/portal/institutions' },
  { name: '老年大学', desc: '社区课程就近报名', icon: 'service', color: '#12b0a4', soft: 'rgba(18,176,164,.12)', path: '/portal/courses' },
  { name: '养老保健品', desc: '适老用品选购下单', icon: 'health', color: '#f2a63b', soft: 'rgba(242,166,59,.14)', path: '/portal/products' },
  { name: '机构入驻', desc: '提交申请，审核后开通账号', icon: 'file', color: '#7a5bf0', soft: 'rgba(122,91,240,.12)', path: '/portal/apply' },
  { name: '养老咨询', desc: '政策、照护与选机构答疑', icon: 'bell', color: '#e5544b', soft: 'rgba(229,84,75,.12)', path: '/portal/consult' }
]

const stats = computed(() => [
  { label: '在册养老机构', value: summary.value.institutions ?? 0 },
  { label: '老年大学课程', value: summary.value.courses ?? 0 },
  { label: '在售养老保健品', value: summary.value.products ?? 0 },
  { label: '待审核入驻申请', value: summary.value.pendingApplications ?? '—' }
])

onMounted(async () => {
  try {
    const [s, i, c] = await Promise.all([getPortalSummary(), getInstitutions({ size: 5 }), getCourses({ size: 5 })])
    summary.value = s || {}
    institutions.value = i?.list || []
    courses.value = c?.list || []
  } catch {
    summary.value = {}
  }
})
</script>

<style lang="scss" scoped>
.portal-hero {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 14px;
  padding: 20px 24px;
  border: 1px solid $border;
  border-radius: $radius;
  background: linear-gradient(120deg, rgba(58, 111, 240, .07), rgba(18, 176, 164, .07)), $panel;
}

.portal-hero__text { min-width: 0; }
.eyebrow { margin: 0 0 6px; color: $text-3; font-size: 11px; letter-spacing: .12em; font-weight: 700; }
.portal-hero h1 { margin: 0; font-size: 21px; color: $text-1; }
.intro { margin: 10px 0 16px; max-width: 58ch; font-size: 13px; line-height: 1.7; color: $text-2; }
.portal-hero__actions { display: flex; flex-wrap: wrap; gap: 10px; }

.portal-entry {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 8px;
  width: 100%;
  padding: 16px;
  border: 1px solid $border;
  border-radius: $radius;
  background: $panel;
  cursor: pointer;
  text-align: left;
  transition: transform .18s ease, box-shadow .18s ease;

  &:hover { transform: translateY(-2px); box-shadow: $shadow-md; }
  &:focus-visible { outline: 2px solid $primary; outline-offset: 2px; }
}

.portal-entry__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 42px;
  height: 42px;
  border-radius: 12px;
}

.portal-entry__name { font-size: 14px; font-weight: 600; color: $text-1; }
.portal-entry__desc { font-size: 12px; color: $text-3; }

.portal-stats { display: grid; grid-template-columns: repeat(4, 1fr); gap: 12px; }
.portal-stat { display: flex; flex-direction: column; gap: 4px; padding: 12px 14px; border-radius: 10px; background: $panel-sub; }
.portal-stat__value { font-size: 22px; font-weight: 700; color: $text-1; }
.portal-stat__label { font-size: 12px; color: $text-3; }

.portal-list { margin: 0; padding: 0; list-style: none; display: grid; gap: 10px; }
.portal-list__item { display: flex; align-items: center; justify-content: space-between; gap: 12px; padding: 10px 12px; border-radius: 8px; background: $panel-sub; }
.portal-list__item strong { display: block; font-size: 13px; color: $text-1; }
.portal-list__item .muted { font-size: 11.5px; }
.portal-list__price { flex: none; font-size: 13px; font-weight: 600; color: $primary; }
.muted { color: $text-3; font-size: 12px; }

@media (max-width: 900px) {
  .portal-hero { flex-direction: column; align-items: flex-start; }
  .portal-stats { grid-template-columns: repeat(2, 1fr); }
}
</style>
