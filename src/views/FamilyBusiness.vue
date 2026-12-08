<template>
  <div class="family-business-shell">
    <header class="family-business-header">
      <router-link class="business-brand" to="/family" aria-label="返回子女端工作台">
        <span class="business-brand__mark"><AppIcon name="heart" :size="17" /></span>
        <span><strong>家庭照护</strong><small>FAMILY CARE</small></span>
      </router-link>

      <nav class="business-nav" aria-label="子女端业务导航">
        <router-link to="/family/courses" :class="{ 'is-active': kind === 'courses' }">课程</router-link>
        <router-link to="/family/products" :class="{ 'is-active': kind === 'products' }">商品</router-link>
        <router-link to="/family/profile" :class="{ 'is-active': kind === 'profile' }">个人中心</router-link>
      </nav>

      <div class="business-user"><span>林</span> 林女士</div>
    </header>

    <main class="family-business-main">
      <div class="business-breadcrumb"><router-link to="/family">子女端工作台</router-link><span>/</span><strong>{{ pageTitle }}</strong></div>

      <section class="business-hero" :class="`business-hero--${kind}`">
        <div>
          <span class="business-kicker">{{ pageMeta.kicker }}</span>
          <h1>{{ pageTitle }}</h1>
          <p>{{ pageMeta.description }}</p>
        </div>
        <div class="business-hero__stats">
          <span><strong>{{ pageMeta.primaryStat }}</strong><small>{{ pageMeta.primaryLabel }}</small></span>
          <span><strong>{{ pageMeta.secondaryStat }}</strong><small>{{ pageMeta.secondaryLabel }}</small></span>
        </div>
      </section>

      <template v-if="kind === 'courses'">
        <div class="business-layout">
          <section class="business-panel">
            <div class="business-panel__head">
              <div><span class="business-kicker">COURSE CATALOG</span><h2>适合张阿姨的课程</h2></div>
              <span class="result-count">{{ filteredCourses.length }} 门</span>
            </div>
            <div class="business-toolbar">
              <label class="business-search">搜索课程<input v-model="courseKeyword" type="search" placeholder="课程或讲师" /></label>
              <label>课程分类<select v-model="courseCategory"><option v-for="item in courseCategories" :key="item">{{ item }}</option></select></label>
            </div>
            <div class="course-business-grid">
              <article v-for="course in filteredCourses" :key="course.id" class="business-card">
                <div class="business-card__icon business-card__icon--teal"><AppIcon name="service" :size="21" /></div>
                <div class="business-card__tag">{{ course.category }}</div>
                <h3>{{ course.name }}</h3>
                <p>{{ course.intro }}</p>
                <dl class="business-card__meta"><div><dt>讲师</dt><dd>{{ course.teacher }}</dd></div><div><dt>时间</dt><dd>{{ course.schedule }}</dd></div><div><dt>地点</dt><dd>{{ course.place }}</dd></div></dl>
                <div class="business-card__foot"><strong>{{ course.price ? `${course.price} 元/课时` : '公益课程' }}</strong><span>已报 {{ course.enrolled }}/{{ course.capacity }}</span></div>
                <button class="business-button business-button--primary" type="button" :class="{ 'is-registered': isCourseRegistered(course.id) }" @click="enrollCourse(course)">{{ isCourseRegistered(course.id) ? '已报名' : '立即报名' }}</button>
              </article>
            </div>
          </section>

          <aside class="business-side">
            <section class="business-panel record-panel">
              <div class="business-panel__head"><div><span class="business-kicker">MY COURSES</span><h2>我的报名记录</h2></div><AppIcon name="calendar" :size="18" /></div>
              <div class="record-list">
                <div v-for="record in enrollmentRecords" :key="record.id" class="record-row"><span class="record-row__icon"><AppIcon name="check" :size="14" /></span><span><strong>{{ record.name }}</strong><small>{{ record.schedule }}</small></span><em>{{ record.status }}</em></div>
              </div>
              <p v-if="!enrollmentRecords.length" class="empty-hint">还没有报名记录，可以从左侧选择课程。</p>
            </section>
            <section class="business-panel business-tip"><AppIcon name="info" :size="17" /><p>报名后社区工作人员会确认名额，课程安排变更会同步到通知消息。</p></section>
          </aside>
        </div>
      </template>

      <template v-else-if="kind === 'products'">
        <div class="business-layout">
          <section class="business-panel">
            <div class="business-panel__head">
              <div><span class="business-kicker">ADAPTIVE GOODS</span><h2>适老商品</h2></div>
              <span class="result-count">{{ filteredProducts.length }} 件</span>
            </div>
            <div class="business-toolbar">
              <label class="business-search">搜索商品<input v-model="productKeyword" type="search" placeholder="商品名称或品牌" /></label>
              <label>商品分类<select v-model="productCategory"><option v-for="item in productCategories" :key="item">{{ item }}</option></select></label>
            </div>
            <div class="product-business-grid">
              <article v-for="product in filteredProducts" :key="product.id" class="business-card">
                <div class="business-card__icon business-card__icon--amber"><AppIcon name="health" :size="21" /></div>
                <div class="business-card__tag">{{ product.category }}</div>
                <h3>{{ product.name }}</h3>
                <p>{{ product.intro }}</p>
                <div class="product-brand">{{ product.brand }} <span>库存 {{ product.stock }}</span></div>
                <div class="business-card__foot"><strong>{{ product.price }} 元/{{ product.unit }}</strong><span>适老推荐</span></div>
                <button class="business-button business-button--primary" type="button" @click="registerPurchase(product)">{{ purchaseRegistered(product.id) ? '已登记购买' : '登记购买' }}</button>
              </article>
            </div>
          </section>

          <aside class="business-side">
            <section class="business-panel record-panel">
              <div class="business-panel__head"><div><span class="business-kicker">MY ORDERS</span><h2>我的购买记录</h2></div><AppIcon name="file" :size="18" /></div>
              <div class="record-list">
                <div v-for="record in purchaseRecords" :key="record.id" class="record-row"><span class="record-row__icon record-row__icon--amber"><AppIcon name="check" :size="14" /></span><span><strong>{{ record.name }}</strong><small>{{ record.date }} · {{ record.quantity }} 件</small></span><em>{{ record.status }}</em></div>
              </div>
              <p v-if="!purchaseRecords.length" class="empty-hint">还没有购买记录，可以从左侧登记适老商品。</p>
            </section>
            <section class="business-panel business-tip business-tip--amber"><AppIcon name="info" :size="17" /><p>当前为毕业设计演示，购买采用需求登记，不涉及真实支付和库存结算。</p></section>
          </aside>
        </div>
      </template>

      <template v-else>
        <div class="profile-layout">
          <section class="business-panel profile-main-panel">
            <div class="business-panel__head"><div><span class="business-kicker">ACCOUNT PROFILE</span><h2>账号资料</h2></div><AppIcon name="user" :size="18" /></div>
            <div class="profile-identity"><span class="profile-identity__avatar">林</span><div><h3>林女士</h3><p>子女账号 · 西湖社区</p></div><span class="profile-status"><i></i>账号正常</span></div>
            <div class="profile-fields"><div><span>登录账号</span><strong>daughter@demo.local</strong></div><div><span>绑定老人</span><strong>张阿姨 · 母女关系</strong></div><div><span>授权范围</span><strong>健康摘要、服务协同</strong></div><div><span>最近登录</span><strong>今天 09:12</strong></div></div>
            <div class="profile-actions"><button type="button" @click="showToast('演示模式暂不开放资料修改')">编辑个人资料</button><button type="button" @click="showToast('绑定管理：当前已绑定 1 位老人，授权有效')">管理老人绑定</button></div>
          </section>

          <aside class="business-side">
            <section class="business-panel permission-panel"><div class="business-panel__head"><div><span class="business-kicker">DATA SCOPE</span><h2>授权范围</h2></div><AppIcon name="shield" :size="18" /></div><p>当前账号只能查看已绑定并获得授权的老人信息。</p><div class="permission-list"><span><AppIcon name="check" :size="13" />健康摘要</span><span><AppIcon name="check" :size="13" />服务申请与进度</span><span><AppIcon name="check" :size="13" />异常通知与随访安排</span></div></section>
          </aside>
        </div>

        <section class="business-panel profile-records-panel">
          <div class="business-panel__head"><div><span class="business-kicker">MY RECORDS</span><h2>我的业务记录</h2></div><span class="result-count">持续更新</span></div>
          <div class="profile-record-grid"><router-link to="/family/courses" class="profile-record-card"><span class="business-card__icon business-card__icon--teal"><AppIcon name="service" :size="20" /></span><span><strong>{{ enrollmentRecords.length }} 条报名记录</strong><small>查看已报名课程和社区安排</small></span><span>↗</span></router-link><router-link to="/family/products" class="profile-record-card"><span class="business-card__icon business-card__icon--amber"><AppIcon name="health" :size="20" /></span><span><strong>{{ purchaseRecords.length }} 条购买记录</strong><small>查看商品登记和处理状态</small></span><span>↗</span></router-link><button class="profile-record-card" type="button" @click="showToast('咨询记录：暂无未读回复')"><span class="business-card__icon business-card__icon--blue"><AppIcon name="info" :size="20" /></span><span><strong>养老咨询记录</strong><small>查看咨询内容和工作人员回复</small></span><span>↗</span></button></div>
        </section>
      </template>
    </main>

    <div v-if="toast" class="business-toast" role="status" aria-live="polite">{{ toast }}</div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRoute } from 'vue-router'
import AppIcon from '@/components/AppIcon.vue'

const route = useRoute()
const kind = computed(() => route.meta.familyBusiness || 'courses')
const toast = ref('')
const courseKeyword = ref('')
const courseCategory = ref('全部')
const productKeyword = ref('')
const productCategory = ref('全部')

const courseCategories = ['全部', '文化课程', '健康课程', '科技课程']
const productCategories = ['全部', '营养保健', '康复器械', '护理用品']
const courses = [
  { id: 'EC1001', name: '老年书法入门', category: '文化课程', teacher: '沈墨', schedule: '每周二 09:00-10:30', place: '社区文化活动中心', capacity: 30, enrolled: 21, price: 0, intro: '从永字八法开始，适合零基础学员。' },
  { id: 'EC1002', name: '八段锦与养生', category: '健康课程', teacher: '周医', schedule: '每周一、三 07:30-08:30', place: '社区健康步道', capacity: 40, enrolled: 33, price: 0, intro: '动作舒缓安全，适合慢病老人跟练。' },
  { id: 'EC1003', name: '智能手机应用', category: '科技课程', teacher: '吴晓', schedule: '每周四 14:00-15:30', place: '社区数字化教室', capacity: 25, enrolled: 12, price: 0, intro: '微信、视频挂号与生活缴费实操。' }
]
const products = [
  { id: 'HP1001', name: '高钙维生素D片', category: '营养保健', brand: '颐康', price: 128, unit: '瓶', stock: 320, intro: '每片含钙 600mg 与维生素D，60片装。' },
  { id: 'HP1002', name: '血压计（电子臂式）', category: '康复器械', brand: '康泰', price: 268, unit: '台', stock: 80, intro: '大屏显示、一键测量，含收纳袖带。' },
  { id: 'HP1003', name: '老人防滑洗澡垫', category: '护理用品', brand: '安行', price: 59, unit: '张', stock: 260, intro: '加厚防漏，吸盘强，不易移位。' }
]
const enrollmentRecords = ref([{ id: 'EC1002', name: '八段锦与养生', schedule: '周一、三 07:30', status: '已报名' }])
const purchaseRecords = ref([{ id: 'ORDER001', name: '血压计（电子臂式）', date: '12 月 06 日', quantity: 1, status: '已登记' }])

const pageMeta = computed(() => {
  if (kind.value === 'products') return { kicker: 'FAMILY SHOPPING', description: '为张阿姨选择适合的护理用品和健康辅助商品，购买需求由社区工作人员协助确认。', primaryStat: filteredProducts.value.length, primaryLabel: '可选商品', secondaryStat: purchaseRecords.value.length, secondaryLabel: '条购买记录' }
  if (kind.value === 'profile') return { kicker: 'FAMILY ACCOUNT', description: '管理子女账号资料、老人绑定授权，以及课程、商品和咨询的个人记录。', primaryStat: '1 位', primaryLabel: '已绑定老人', secondaryStat: enrollmentRecords.value.length + purchaseRecords.value.length, secondaryLabel: '条业务记录' }
  return { kicker: 'FAMILY LEARNING', description: '从老人兴趣和健康需要出发选择课程，报名后可以在这里查看社区安排。', primaryStat: filteredCourses.value.length, primaryLabel: '可选课程', secondaryStat: enrollmentRecords.value.length, secondaryLabel: '条报名记录' }
})
const pageTitle = computed(() => ({ courses: '老年大学课程', products: '养老商品', profile: '个人中心' }[kind.value] || '子女端业务'))
const filteredCourses = computed(() => courses.filter((item) => (courseCategory.value === '全部' || item.category === courseCategory.value) && `${item.name}${item.teacher}`.includes(courseKeyword.value.trim())))
const filteredProducts = computed(() => products.filter((item) => (productCategory.value === '全部' || item.category === productCategory.value) && `${item.name}${item.brand}`.includes(productKeyword.value.trim())))

function isCourseRegistered(id) {
  return enrollmentRecords.value.some((item) => item.id === id)
}

function enrollCourse(course) {
  if (isCourseRegistered(course.id)) return showToast('你已经报名这门课程')
  enrollmentRecords.value.unshift({ id: course.id, name: course.name, schedule: course.schedule, status: '待确认' })
  showToast(`已提交“${course.name}”报名申请`)
}

function purchaseRegistered(id) {
  return purchaseRecords.value.some((item) => item.id === `ORDER-${id}`)
}

function registerPurchase(product) {
  if (purchaseRegistered(product.id)) return showToast('这件商品已经登记过购买需求')
  purchaseRecords.value.unshift({ id: `ORDER-${product.id}`, name: product.name, date: '今天', quantity: 1, status: '待确认' })
  showToast(`已登记“${product.name}”购买需求`)
}

function showToast(message) {
  toast.value = message
  window.setTimeout(() => { toast.value = '' }, 2600)
}
</script>

<style lang="scss" scoped>
.family-business-shell { min-height: 100dvh; color: $text-1; background: radial-gradient(800px 400px at 82% 0%, color-mix(in srgb, $teal 8%, transparent), transparent 70%), $bg; }
.family-business-header { position: sticky; top: 0; z-index: 20; min-height: 70px; display: flex; align-items: center; justify-content: space-between; gap: 24px; padding: 0 max(28px, calc((100vw - 1180px) / 2)); border-bottom: 1px solid $border; background: color-mix(in srgb, $panel 94%, transparent); backdrop-filter: blur(12px); }
.business-brand { display: inline-flex; align-items: center; gap: 10px; color: $text-1; }
.business-brand__mark { display: grid; place-items: center; width: 32px; height: 32px; border-radius: 10px; color: $panel; background: linear-gradient(135deg, $teal, $primary); }
.business-brand strong, .business-brand small { display: block; }
.business-brand strong { font-size: 13px; }
.business-brand small { margin-top: 2px; color: $text-3; font-size: 8px; letter-spacing: .14em; }
.business-nav { display: flex; align-items: center; gap: 28px; }
.business-nav a { padding: 25px 0 22px; color: $text-3; border-bottom: 3px solid transparent; font-size: 12px; white-space: nowrap; }
.business-nav a:hover, .business-nav a.is-active { color: $text-1; border-bottom-color: $teal; }
.business-user { display: flex; align-items: center; gap: 7px; color: $text-2; font-size: 11px; }
.business-user span { display: grid; place-items: center; width: 26px; height: 26px; border-radius: 50%; color: $panel; background: $teal; font-weight: 700; }
.family-business-main { width: min(1180px, calc(100% - 56px)); margin: 0 auto; padding: 25px 0 70px; }
.business-breadcrumb { display: flex; align-items: center; gap: 9px; color: $text-3; font-size: 11px; }
.business-breadcrumb a { color: $primary; }
.business-breadcrumb strong { color: $text-2; font-weight: 600; }
.business-hero { display: flex; align-items: flex-end; justify-content: space-between; gap: 25px; margin: 28px 0 18px; padding: 28px 30px; border: 1px solid $border; border-radius: 16px; background: $panel; box-shadow: $shadow-sm; }
.business-hero--courses { background: linear-gradient(120deg, color-mix(in srgb, $teal 12%, $panel), $panel 68%); }
.business-hero--products { background: linear-gradient(120deg, color-mix(in srgb, $amber 13%, $panel), $panel 68%); }
.business-hero--profile { background: linear-gradient(120deg, color-mix(in srgb, $primary 10%, $panel), $panel 68%); }
.business-kicker { color: $teal; font-size: 10px; font-weight: 700; letter-spacing: .16em; }
.business-hero h1 { margin: 10px 0 8px; color: $text-1; font-size: clamp(28px, 4vw, 38px); letter-spacing: -.04em; }
.business-hero p { max-width: 650px; margin: 0; color: $text-2; font-size: 13px; line-height: 1.75; }
.business-hero__stats { display: flex; gap: 24px; flex-shrink: 0; }
.business-hero__stats span { min-width: 86px; padding-left: 16px; border-left: 1px solid $border; }
.business-hero__stats strong, .business-hero__stats small { display: block; }
.business-hero__stats strong { color: $text-1; font-family: 'DIN Alternate', 'Bahnschrift', Arial, sans-serif; font-size: 24px; }
.business-hero__stats small { margin-top: 4px; color: $text-3; font-size: 10px; }
.business-layout { display: grid; grid-template-columns: minmax(0, 1fr) 330px; gap: 16px; align-items: start; }
.business-panel { padding: 20px; border: 1px solid $border; border-radius: $radius; background: $panel; box-shadow: $shadow-sm; }
.business-panel__head { display: flex; align-items: flex-start; justify-content: space-between; gap: 15px; padding-bottom: 14px; border-bottom: 1px solid $border-soft; }
.business-panel__head h2 { margin: 7px 0 0; color: $text-1; font-size: 18px; }
.result-count { color: $text-3; font-size: 11px; }
.business-toolbar { display: flex; flex-wrap: wrap; align-items: end; gap: 10px; margin: 16px 0; }
.business-toolbar label { display: grid; gap: 6px; color: $text-3; font-size: 10px; }
.business-toolbar input, .business-toolbar select { min-width: 150px; height: 36px; padding: 0 10px; border: 1px solid $border; border-radius: 8px; color: $text-1; background: $panel-sub; font: inherit; font-size: 12px; outline: none; }
.business-toolbar input:focus, .business-toolbar select:focus { border-color: $primary; box-shadow: 0 0 0 3px color-mix(in srgb, $amber 28%, transparent); }
.business-search input { min-width: 220px; }
.course-business-grid, .product-business-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px; }
.business-card { display: flex; flex-direction: column; min-width: 0; padding: 16px; border: 1px solid $border; border-radius: 11px; background: $panel-sub; transition: transform .18s ease, box-shadow .18s ease, border-color .18s ease; }
.business-card:hover { transform: translateY(-2px); border-color: color-mix(in srgb, $primary 32%, $border); box-shadow: $shadow-md; }
.business-card__icon { display: grid; place-items: center; width: 38px; height: 38px; margin-bottom: 13px; border-radius: 11px; }
.business-card__icon--teal { color: $teal; background: color-mix(in srgb, $teal 14%, transparent); }
.business-card__icon--amber { color: var(--c-amber-ink); background: color-mix(in srgb, $amber 16%, transparent); }
.business-card__icon--blue { color: $primary; background: $primary-soft; }
.business-card__tag { color: $teal; font-size: 10px; font-weight: 600; }
.business-card h3 { margin: 7px 0 6px; color: $text-1; font-size: 15px; }
.business-card p { min-height: 38px; margin: 0; color: $text-2; font-size: 11px; line-height: 1.65; }
.business-card__meta { display: grid; gap: 6px; margin: 13px 0; padding: 11px 0; border-top: 1px solid $border-soft; border-bottom: 1px solid $border-soft; }
.business-card__meta div { display: flex; justify-content: space-between; gap: 8px; }
.business-card__meta dt { color: $text-3; font-size: 10px; }
.business-card__meta dd { margin: 0; color: $text-2; font-size: 10px; text-align: right; }
.business-card__foot { display: flex; justify-content: space-between; gap: 10px; margin: auto 0 12px; }
.business-card__foot strong { color: $primary; font-size: 13px; }
.business-card__foot span, .product-brand { color: $text-3; font-size: 10px; }
.product-brand { display: flex; justify-content: space-between; margin: 13px 0; padding: 9px 0; border-top: 1px solid $border-soft; border-bottom: 1px solid $border-soft; }
.business-button { min-height: 36px; padding: 0 12px; border-radius: 8px; cursor: pointer; font: inherit; font-size: 11px; font-weight: 600; transition: transform .18s ease, background .18s ease; }
.business-button--primary { border: 1px solid $primary; color: $panel; background: $primary; }
.business-button--primary:hover { transform: translateY(-1px); background: $primary-dark; }
.business-button--primary.is-registered { border-color: color-mix(in srgb, $green 45%, $border); color: var(--c-green-ink); background: color-mix(in srgb, $green 12%, transparent); }
.business-side { display: grid; gap: 16px; }
.record-panel .business-panel__head { align-items: center; }
.record-list { display: grid; gap: 2px; padding: 8px 0; }
.record-row { display: grid; grid-template-columns: 28px minmax(0, 1fr) auto; align-items: center; gap: 8px; padding: 11px 0; border-bottom: 1px solid $border-soft; }
.record-row:last-child { border-bottom: 0; }
.record-row__icon { display: grid; place-items: center; width: 27px; height: 27px; border-radius: 8px; color: $teal; background: color-mix(in srgb, $teal 12%, transparent); }
.record-row__icon--amber { color: var(--c-amber-ink); background: color-mix(in srgb, $amber 15%, transparent); }
.record-row strong, .record-row small { display: block; }
.record-row strong { color: $text-1; font-size: 11px; }
.record-row small { margin-top: 4px; color: $text-3; font-size: 9px; }
.record-row em { color: var(--c-green-ink); font-size: 10px; font-style: normal; white-space: nowrap; }
.empty-hint { margin: 8px 0 2px; color: $text-3; font-size: 11px; line-height: 1.6; }
.business-tip { display: flex; align-items: flex-start; gap: 9px; color: $teal; background: color-mix(in srgb, $teal 7%, $panel); }
.business-tip p { margin: 0; color: $text-2; font-size: 10px; line-height: 1.7; }
.business-tip--amber { color: var(--c-amber-ink); background: color-mix(in srgb, $amber 8%, $panel); }
.profile-layout { display: grid; grid-template-columns: minmax(0, 1fr) 330px; gap: 16px; align-items: start; }
.profile-identity { display: flex; align-items: center; gap: 12px; padding: 24px 0; border-bottom: 1px solid $border-soft; }
.profile-identity__avatar { display: grid; place-items: center; width: 54px; height: 54px; border-radius: 50%; color: $panel; background: $teal; font-size: 20px; font-weight: 700; }
.profile-identity h3, .profile-identity p { margin: 0; }
.profile-identity h3 { color: $text-1; font-size: 17px; }
.profile-identity p { margin-top: 5px; color: $text-3; font-size: 11px; }
.profile-status { display: inline-flex; align-items: center; gap: 5px; margin-left: auto; color: var(--c-green-ink); font-size: 10px; }
.profile-status i { width: 6px; height: 6px; border-radius: 50%; background: $green; }
.profile-fields { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 16px; padding: 22px 0; }
.profile-fields span, .profile-fields strong { display: block; }
.profile-fields span { color: $text-3; font-size: 10px; }
.profile-fields strong { margin-top: 6px; color: $text-1; font-size: 12px; font-weight: 600; }
.profile-actions { display: flex; gap: 10px; padding-top: 16px; border-top: 1px solid $border-soft; }
.profile-actions button { min-height: 36px; padding: 0 13px; border: 1px solid $border; border-radius: 8px; color: $text-2; background: $panel-sub; cursor: pointer; font: inherit; font-size: 11px; }
.profile-actions button:hover { border-color: $primary; color: $primary; }
.permission-panel p { margin: 15px 0; color: $text-2; font-size: 11px; line-height: 1.7; }
.permission-list { display: grid; gap: 8px; }
.permission-list span { display: flex; align-items: center; gap: 6px; color: $text-2; font-size: 11px; }
.permission-list .icon { color: $green; }
.profile-records-panel { margin-top: 16px; }
.profile-record-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 10px; margin-top: 16px; }
.profile-record-card { display: flex; align-items: center; gap: 10px; min-width: 0; padding: 13px; border: 1px solid $border; border-radius: 10px; color: inherit; background: $panel-sub; cursor: pointer; text-align: left; }
.profile-record-card:hover { border-color: color-mix(in srgb, $primary 35%, $border); }
.profile-record-card > span:nth-child(2) { flex: 1; }
.profile-record-card strong, .profile-record-card small { display: block; }
.profile-record-card strong { color: $text-1; font-size: 11px; }
.profile-record-card small { margin-top: 4px; color: $text-3; font-size: 9px; line-height: 1.5; }
.profile-record-card > span:last-child { color: $text-3; }
.business-toast { position: fixed; right: 24px; bottom: 24px; z-index: 100; max-width: 360px; padding: 12px 15px; border: 1px solid color-mix(in srgb, $teal 30%, $border); border-radius: 10px; color: var(--c-green-ink); background: color-mix(in srgb, $panel 95%, transparent); box-shadow: $shadow-lg; font-size: 12px; }

@media (max-width: 900px) {
  .family-business-header { padding: 0 20px; }
  .business-nav { gap: 16px; }
  .business-layout, .profile-layout { grid-template-columns: 1fr; }
  .business-side { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}

@media (max-width: 640px) {
  .family-business-header { flex-wrap: wrap; gap: 8px; padding: 12px 16px; }
  .business-nav { order: 3; width: 100%; justify-content: space-between; }
  .business-nav a { padding: 8px 0 7px; }
  .family-business-main { width: min(100% - 28px, 560px); padding-top: 18px; }
  .business-hero { display: block; padding: 22px; }
  .business-hero__stats { margin-top: 22px; }
  .course-business-grid, .product-business-grid, .profile-record-grid, .profile-fields { grid-template-columns: 1fr; }
  .business-side { grid-template-columns: 1fr; }
  .business-search, .business-search input { width: 100%; }
  .business-toolbar label, .business-toolbar select { width: 100%; }
  .profile-actions { flex-wrap: wrap; }
  .business-toast { right: 14px; bottom: 14px; left: 14px; max-width: none; }
}

@media (prefers-reduced-motion: reduce) {
  .business-card, .business-button { transition: none; }
  .business-card:hover, .business-button--primary:hover { transform: none; }
}
</style>
