<template>
  <div class="landing">
    <!-- ===== 首屏 ===== -->
    <section class="hero">
      <div class="hero__copy">
        <p class="eyebrow">社区养老服务平台</p>
        <h1>找养老院 · 上老年大学 · 选适老好物</h1>
        <p class="hero__desc">
          一个平台搞定养老服务：按城市、价格与特色筛选养老机构，报名社区老年大学课程，
          下单适老保健品；养老机构可在线提交入驻申请，审核通过后即可运营自己的机构主页。
        </p>
        <div class="hero__actions">
          <el-button type="primary" size="large" @click="go('/portal/institutions')">找养老院</el-button>
          <el-button size="large" @click="go('/portal/apply')">机构入驻</el-button>
          <el-button size="large" text @click="go('/portal/consult')">养老咨询 →</el-button>
        </div>
        <ul class="hero__stats">
          <li v-for="item in heroStats" :key="item.label">
            <strong>{{ item.value }}</strong>
            <span>{{ item.label }}</span>
          </li>
        </ul>
      </div>
      <figure class="hero__figure">
        <picture>
          <source :srcset="heroWebp" type="image/webp" />
          <img :src="heroJpg" alt="社区养老园区插画：住宅楼、社区活动中心与散步聊天的老人们" width="1200" height="800" fetchpriority="high" />
        </picture>
      </figure>
    </section>

    <!-- ===== 五大服务 ===== -->
    <section class="section">
      <div class="section__head">
        <h2>养老服务一站可达</h2>
        <p>覆盖长辈日常照护、继续学习、健康消费与机构合作</p>
      </div>
      <div class="service-grid">
        <router-link v-for="entry in entries" :key="entry.path" :to="entry.path" class="service-card">
          <span class="service-card__art">
            <img :src="entry.image" :alt="entry.alt" width="460" height="360" loading="lazy" decoding="async" />
          </span>
          <span class="service-card__body">
            <span class="service-card__name">{{ entry.name }}</span>
            <span class="service-card__desc">{{ entry.desc }}</span>
            <span class="service-card__more">立即查看 <AppIcon name="dashboard" :size="14" /></span>
          </span>
        </router-link>
      </div>
    </section>

    <!-- ===== 热门养老院 ===== -->
    <section class="section">
      <div class="section__head">
        <h2>热门养老院</h2>
        <router-link to="/portal/institutions" class="section__more">查看全部机构 →</router-link>
      </div>
      <div class="inst-row">
        <router-link v-for="row in institutions" :key="row.id" :to="`/portal/institutions/${row.id}`" class="inst-card">
          <span class="inst-card__name">{{ row.name }}</span>
          <span class="inst-card__meta">{{ row.city }} · {{ row.district }} · {{ row.category }}</span>
          <span class="inst-card__foot">
            <strong>{{ row.priceMonth }}<small> 元/月</small></strong>
            <em>{{ row.beds }} 床位</em>
          </span>
          <span class="inst-card__tags">
            <i v-for="tag in (row.tags || '').split(',').filter(Boolean).slice(0, 3)" :key="tag">{{ tag }}</i>
          </span>
        </router-link>
        <p v-if="!institutions.length" class="muted">暂无机构数据</p>
      </div>
    </section>

    <!-- ===== 老年大学 ===== -->
    <section class="section">
      <div class="section__head">
        <h2>老年大学 · 社区就近可学</h2>
        <router-link to="/portal/courses" class="section__more">查看全部课程 →</router-link>
      </div>
      <div class="course-row">
        <router-link v-for="row in courses" :key="row.id" :to="`/portal/courses/${row.id}`" class="course-card">
          <span class="course-card__cat">{{ row.category }}</span>
          <span class="course-card__name">{{ row.name }}</span>
          <span class="course-card__meta">{{ row.teacher }} · {{ row.schedule }}</span>
          <span class="course-card__meta">{{ row.place }}</span>
          <span class="course-card__foot">已报 {{ row.enrolled }}/{{ row.capacity }} 人 · {{ row.price ? `${row.price} 元/课时` : '公益课程' }}</span>
        </router-link>
        <p v-if="!courses.length" class="muted">暂无课程数据</p>
      </div>
    </section>

    <!-- ===== 适老好物 ===== -->
    <section class="section">
      <div class="section__head">
        <h2>适老好物精选</h2>
        <router-link to="/portal/products" class="section__more">查看全部商品 →</router-link>
      </div>
      <div class="goods-row">
        <router-link v-for="row in products" :key="row.id" :to="`/portal/products/${row.id}`" class="goods-card">
          <span class="goods-card__cat">{{ row.category }}</span>
          <span class="goods-card__name">{{ row.name }}</span>
          <span class="goods-card__meta">{{ row.brand }} · 已售 {{ row.sales }}</span>
          <span class="goods-card__price">{{ row.price }}<small> 元/{{ row.unit }}</small></span>
        </router-link>
        <p v-if="!products.length" class="muted">暂无商品数据</p>
      </div>
    </section>

    <!-- ===== 工作台入口 ===== -->
    <section class="section">
      <div class="section__head">
        <h2>机构与从业者入口</h2>
        <p>社区管理员与个人账号登录后可使用社区工作台</p>
      </div>
      <div class="work-row">
        <router-link to="/login" class="work-card">
          <AppIcon name="shield" :size="20" />
          <span>
            <strong>社区工作台</strong>
            <em>健康监测、服务工单、紧急事件、人员与档案的运营与处置</em>
          </span>
        </router-link>
        <router-link to="/login" class="work-card">
          <AppIcon name="user" :size="20" />
          <span>
            <strong>个人中心</strong>
            <em>入驻申请、订单、咨询与导出申请进度</em>
          </span>
        </router-link>
      </div>
    </section>

    <!-- ===== 入驻合作 ===== -->
    <section class="cta">
      <figure class="cta__figure">
        <img :src="partnershipWebp" alt="机构入驻合作插画：工作人员在办公桌前握手确认合作" width="460" height="325" loading="lazy" decoding="async" />
      </figure>
      <div class="cta__copy">
        <h2>是养老机构？申请入驻</h2>
        <p>提交机构名称、地址、床位与月费等信息，社区管理员审核通过后，会自动为你的个人账号发放养老机构账号，可自主维护机构主页资料。</p>
        <el-button type="primary" @click="go('/portal/apply')">立即申请入驻</el-button>
      </div>
    </section>

    <footer class="landing__footer">
      <div class="landing__footer-brand">
        <strong>社区养老服务平台</strong>
        <span>居家照护 · 健康监测 · 应急响应 · 上门服务</span>
      </div>
      <nav class="landing__footer-nav">
        <router-link to="/portal/institutions">找养老院</router-link>
        <router-link to="/portal/courses">老年大学</router-link>
        <router-link to="/portal/products">养老保健品</router-link>
        <router-link to="/portal/apply">机构入驻</router-link>
        <router-link to="/portal/consult">养老咨询</router-link>
      </nav>
      <p class="landing__footer-note">平台数据为演示环境仿真数据，不用于真实服务决策。</p>
    </footer>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '@/components/AppIcon.vue'
import { getPortalSummary, getInstitutions, getCourses, getProducts } from '@/api/modules/portal'
import heroWebp from '@/assets/illustrations/hero-landing.webp'
import heroJpg from '@/assets/illustrations/hero-landing.jpg'
import institutionWebp from '@/assets/illustrations/institution.webp'
import universityWebp from '@/assets/illustrations/university.webp'
import wellnessWebp from '@/assets/illustrations/wellness.webp'
import partnershipWebp from '@/assets/illustrations/partnership.webp'
import elderArchiveWebp from '@/assets/illustrations/elder-archive.webp'

const router = useRouter()
const summary = ref({})
const institutions = ref([])
const courses = ref([])
const products = ref([])

const entries = [
  {
    name: '找养老院',
    desc: '按城市、价格区间、机构类型与特色标签筛选，支持失能护理、医养结合、候鸟旅居等方向',
    path: '/portal/institutions',
    image: institutionWebp,
    alt: '养老院插画：护理员在门口迎接使用拐杖的住户'
  },
  {
    name: '老年大学',
    desc: '书法、健康、科技、艺术与体育课程，社区就近开班，名额与课时费一目了然',
    path: '/portal/courses',
    image: universityWebp,
    alt: '老年大学插画：老人们在教室上课，老师在讲台前指导'
  },
  {
    name: '养老保健品',
    desc: '血压计、钙片、助行器等适老用品，下单即生成订单，可在个人中心查看',
    path: '/portal/products',
    image: wellnessWebp,
    alt: '养老保健品插画：血压计、营养品、拐杖与防滑垫等适老用品'
  },
  {
    name: '机构入驻',
    desc: '提交机构资料，社区管理员审核通过后自动发放养老机构账号，可自行维护机构主页',
    path: '/portal/apply',
    image: partnershipWebp,
    alt: '机构入驻合作插画：工作人员握手确认合作并核对机构资料'
  },
  {
    name: '养老咨询',
    desc: '选机构、照护安排、适老化改造与补贴政策答疑，可留下联系方式由社区回访',
    path: '/portal/consult',
    image: elderArchiveWebp,
    alt: '养老咨询插画：家属与老人交接健康档案'
  }
]

const heroStats = computed(() => [
  { label: '已审核养老机构', value: summary.value.institutions ?? 0 },
  { label: '老年大学课程', value: summary.value.courses ?? 0 },
  { label: '在售适老好物', value: summary.value.products ?? 0 },
  { label: '覆盖社区', value: 12 }
])

function go(path) {
  router.push(path)
}

onMounted(async () => {
  try {
    const [s, i, c, p] = await Promise.all([
      getPortalSummary(),
      getInstitutions({ size: 4 }),
      getCourses({ size: 4 }),
      getProducts({ size: 4 })
    ])
    summary.value = s || {}
    institutions.value = i?.list || []
    courses.value = c?.list || []
    products.value = p?.list || []
  } catch {
    summary.value = {}
  }
})
</script>

<style lang="scss" scoped>
.landing {
  max-width: 1180px;
  margin: 0 auto;
  padding: 8px 0 24px;
}

/* ===== 首屏 ===== */
.hero {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  align-items: center;
  gap: 28px;
  padding: 30px 34px;
  border: 1px solid $border;
  border-radius: 18px;
  background: linear-gradient(130deg, rgba(58, 111, 240, .08), rgba(18, 176, 164, .08)), $panel;
}

.eyebrow { margin: 0 0 8px; color: $text-3; font-size: 11px; font-weight: 700; letter-spacing: .16em; }
.hero h1 { margin: 0; font-size: 30px; line-height: 1.35; color: $text-1; }
.hero__desc { margin: 14px 0 20px; max-width: 52ch; font-size: 13.5px; line-height: 1.85; color: $text-2; }
.hero__actions { display: flex; flex-wrap: wrap; gap: 10px; margin-bottom: 22px; }

.hero__stats { display: flex; flex-wrap: wrap; gap: 26px; margin: 0; padding: 0; list-style: none; }
.hero__stats li { display: flex; flex-direction: column; gap: 2px; }
.hero__stats strong { font-size: 22px; color: $primary; }
.hero__stats span { font-size: 12px; color: $text-3; }

.hero__figure { margin: 0; }
.hero__figure img { width: 100%; height: auto; border-radius: 14px; display: block; }

/* ===== 通用区块 ===== */
.section { margin-top: 30px; }
.section__head { display: flex; align-items: baseline; justify-content: space-between; gap: 14px; margin-bottom: 14px; }
.section__head h2 { margin: 0; font-size: 18px; color: $text-1; }
.section__head p { margin: 0; font-size: 12.5px; color: $text-3; }
.section__more { font-size: 12.5px; color: $primary; text-decoration: none; }
.section__more:hover { text-decoration: underline; }

/* ===== 五大服务 ===== */
.service-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(210px, 1fr)); gap: 14px; }

.service-card {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  border: 1px solid $border;
  border-radius: 14px;
  background: $panel;
  color: inherit;
  text-decoration: none;
  transition: transform .18s ease, box-shadow .18s ease, border-color .18s ease;

  &:hover { transform: translateY(-3px); box-shadow: $shadow-md; border-color: rgba(58, 111, 240, .35); }
  &:focus-visible { outline: 2px solid $primary; outline-offset: 2px; }
}

.service-card__art { display: block; height: 132px; background: linear-gradient(180deg, rgba(58, 111, 240, .07), rgba(18, 176, 164, .07)); }
.service-card__art img { width: 100%; height: 100%; object-fit: contain; }
.service-card__body { display: flex; flex-direction: column; gap: 6px; padding: 12px 14px 16px; }
.service-card__name { font-size: 15px; font-weight: 600; color: $text-1; }
.service-card__desc { font-size: 12px; line-height: 1.65; color: $text-3; }
.service-card__more { display: inline-flex; align-items: center; gap: 4px; margin-top: 4px; font-size: 12.5px; font-weight: 600; color: $primary; }

/* ===== 机构 / 课程 / 商品 ===== */
.inst-row, .course-row, .goods-row { display: grid; grid-template-columns: repeat(auto-fit, minmax(230px, 1fr)); gap: 12px; }

.inst-card, .course-card, .goods-card {
  display: flex;
  flex-direction: column;
  gap: 5px;
  padding: 14px 16px;
  border: 1px solid $border;
  border-radius: 12px;
  background: $panel-sub;
  color: inherit;
  text-decoration: none;
  transition: transform .18s ease, box-shadow .18s ease;

  &:hover { transform: translateY(-2px); box-shadow: $shadow-sm; }
  &:focus-visible { outline: 2px solid $primary; outline-offset: 2px; }
}

.inst-card__name { font-size: 14px; font-weight: 600; color: $text-1; }
.inst-card__meta, .course-card__meta, .goods-card__meta { font-size: 12px; color: $text-3; }
.inst-card__foot { display: flex; align-items: baseline; justify-content: space-between; }
.inst-card__foot strong { font-size: 16px; color: $primary; }
.inst-card__foot small { font-size: 11px; font-weight: 500; color: $text-3; }
.inst-card__foot em { font-style: normal; font-size: 12px; color: $text-3; }
.inst-card__tags { display: flex; flex-wrap: wrap; gap: 5px; }
.inst-card__tags i { padding: 1px 7px; border-radius: 4px; background: rgba(58, 111, 240, .1); color: $primary; font-size: 11px; font-style: normal; }

.course-card__cat, .goods-card__cat { align-self: flex-start; padding: 1px 8px; border-radius: 4px; background: rgba(18, 176, 164, .12); color: $teal; font-size: 11px; }
.course-card__name, .goods-card__name { font-size: 14px; font-weight: 600; color: $text-1; }
.course-card__foot { margin-top: 4px; font-size: 12px; color: $text-2; }
.goods-card__price { margin-top: 4px; font-size: 16px; font-weight: 700; color: $primary; }
.goods-card__price small { font-size: 11px; font-weight: 500; color: $text-3; }

/* ===== 工作台入口 ===== */
.work-row { display: grid; grid-template-columns: repeat(auto-fit, minmax(280px, 1fr)); gap: 12px; }
.work-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  border: 1px solid $border;
  border-radius: 12px;
  background: $panel;
  color: $text-1;
  text-decoration: none;

  &:hover { border-color: rgba(58, 111, 240, .4); box-shadow: $shadow-sm; }
  &:focus-visible { outline: 2px solid $primary; outline-offset: 2px; }
}
.work-card span { display: flex; flex-direction: column; gap: 3px; }
.work-card strong { font-size: 13.5px; }
.work-card em { font-style: normal; font-size: 12px; color: $text-3; }

/* ===== 入驻 CTA ===== */
.cta {
  display: grid;
  grid-template-columns: minmax(0, 300px) minmax(0, 1fr);
  align-items: center;
  gap: 24px;
  margin-top: 30px;
  padding: 22px 26px;
  border: 1px solid $border;
  border-radius: 16px;
  background: linear-gradient(120deg, rgba(242, 166, 59, .1), rgba(58, 111, 240, .08)), $panel;
}
.cta__figure { margin: 0; }
.cta__figure img { width: 100%; height: auto; }
.cta__copy h2 { margin: 0 0 8px; font-size: 19px; color: $text-1; }
.cta__copy p { margin: 0 0 16px; max-width: 56ch; font-size: 13px; line-height: 1.8; color: $text-2; }

/* ===== 页脚 ===== */
.landing__footer {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  margin-top: 28px;
  padding-top: 16px;
  border-top: 1px solid $border-soft;
}
.landing__footer-brand { display: flex; flex-direction: column; gap: 2px; }
.landing__footer-brand strong { font-size: 14px; color: $text-1; }
.landing__footer-brand span { font-size: 12px; color: $text-3; }
.landing__footer-nav { display: flex; flex-wrap: wrap; gap: 16px; }
.landing__footer-nav a { font-size: 12.5px; color: $text-2; text-decoration: none; }
.landing__footer-nav a:hover { color: $primary; }
.landing__footer-note { width: 100%; margin: 0; font-size: 11.5px; color: $text-3; }
.muted { font-size: 12.5px; color: $text-3; }

@media (max-width: 980px) {
  .hero { grid-template-columns: minmax(0, 1fr); padding: 24px; }
  .hero h1 { font-size: 24px; }
  .cta { grid-template-columns: minmax(0, 1fr); }
}
</style>
