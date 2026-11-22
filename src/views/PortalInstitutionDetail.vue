<template>
  <div class="page">
    <el-breadcrumb separator="/" class="crumb">
      <el-breadcrumb-item :to="{ path: '/portal' }">养老服务</el-breadcrumb-item>
      <el-breadcrumb-item :to="{ path: '/portal/institutions' }">找养老院</el-breadcrumb-item>
      <el-breadcrumb-item>{{ detail.name || '机构详情' }}</el-breadcrumb-item>
    </el-breadcrumb>

    <div v-if="detail.id" class="detail">
      <section class="detail__hero">
        <div class="detail__title">
          <h1>{{ detail.name }}</h1>
          <p class="detail__meta">{{ detail.city }} · {{ detail.district }} · {{ detail.type }} / {{ detail.category }}</p>
          <div class="detail__tags">
            <span v-for="tag in tags" :key="tag">{{ tag }}</span>
          </div>
        </div>
        <div class="detail__price">
          <strong>{{ detail.priceMonth }}<small> 元/月</small></strong>
          <em>{{ detail.beds }} 床位</em>
        </div>
      </section>

      <section class="grid-12">
        <div class="col-7">
          <PanelBox title="机构介绍" sub="服务理念与照护能力">
            <p class="detail__intro">{{ detail.intro }}</p>
            <dl class="detail__facts">
              <div><dt>机构性质</dt><dd>{{ detail.type }}</dd></div>
              <div><dt>机构类别</dt><dd>{{ detail.category }}</dd></div>
              <div><dt>所在地址</dt><dd>{{ detail.city }}{{ detail.district }}{{ detail.address }}</dd></div>
              <div><dt>床位规模</dt><dd>{{ detail.beds }} 床</dd></div>
            </dl>
          </PanelBox>
        </div>
        <div class="col-5">
          <PanelBox title="设施与服务" sub="入住前可向机构确认">
            <ul class="detail__list">
              <li v-for="item in facilities" :key="item">{{ item }}</li>
              <li v-if="!facilities.length" class="muted">暂未登记设施信息</li>
            </ul>
            <div class="detail__contact">
              <span>咨询电话</span>
              <strong>{{ detail.contactPhone || '—' }}</strong>
              <small>{{ detail.contactName }}</small>
            </div>
            <el-button type="primary" style="width:100%" @click="goConsult">在线咨询该机构</el-button>
          </PanelBox>
        </div>
      </section>
    </div>

    <EmptyArt v-else-if="!loading" :webp="institutionWebp" :png="institutionPng" description="机构不存在或已下架" />
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import PanelBox from '@/components/PanelBox.vue'
import EmptyArt from '@/components/EmptyArt.vue'
import { getInstitution } from '@/api/modules/portal'
import institutionWebp from '@/assets/illustrations/institution.webp'
import institutionPng from '@/assets/illustrations/institution.png'

const route = useRoute()
const router = useRouter()
const detail = ref({})
const loading = ref(true)

const tags = computed(() => (detail.value.tags || '').split(',').filter(Boolean))
const facilities = computed(() => (detail.value.facilities || '').split(/[,，]/).filter(Boolean))

function goConsult() {
  router.push({ path: '/portal/consult', query: { topic: `咨询入住：${detail.value.name}` } })
}

onMounted(async () => {
  try {
    detail.value = await getInstitution(route.params.id)
  } catch {
    detail.value = {}
  } finally {
    loading.value = false
  }
})
</script>

<style lang="scss" scoped>
.crumb { margin-bottom: 12px; }

.detail__hero {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  margin-bottom: 14px;
  padding: 20px 24px;
  border: 1px solid $border;
  border-radius: 16px;
  background: linear-gradient(120deg, rgba(58, 111, 240, .08), rgba(18, 176, 164, .08)), $panel;
}

.detail__title h1 { margin: 0; font-size: 22px; color: $text-1; }
.detail__meta { margin: 8px 0 10px; font-size: 13px; color: $text-2; }
.detail__tags { display: flex; flex-wrap: wrap; gap: 6px; }
.detail__tags span { padding: 2px 9px; border-radius: 4px; background: rgba(58, 111, 240, .1); color: $primary; font-size: 11.5px; }

.detail__price { flex: none; text-align: right; }
.detail__price strong { display: block; font-size: 26px; color: $primary; }
.detail__price small { font-size: 12px; font-weight: 500; color: $text-3; }
.detail__price em { display: block; margin-top: 4px; font-style: normal; font-size: 12px; color: $text-3; }

.detail__intro { margin: 0 0 14px; font-size: 13.5px; line-height: 1.85; color: $text-2; }
.detail__facts { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px 16px; margin: 0; }
.detail__facts div { display: flex; gap: 8px; font-size: 12.5px; }
.detail__facts dt { flex: none; width: 68px; color: $text-3; }
.detail__facts dd { margin: 0; color: $text-1; }

.detail__list { margin: 0 0 14px; padding-left: 18px; font-size: 13px; line-height: 1.9; color: $text-2; }
.detail__contact { display: flex; align-items: baseline; gap: 10px; margin-bottom: 14px; padding: 10px 12px; border-radius: 8px; background: $panel-sub; font-size: 12.5px; }
.detail__contact span { color: $text-3; }
.detail__contact strong { font-size: 15px; color: $text-1; }
.detail__contact small { color: $text-3; }
.muted { font-size: 12.5px; color: $text-3; }

@media (max-width: 900px) {
  .detail__hero { flex-direction: column; align-items: flex-start; }
  .detail__price { text-align: left; }
  .detail__facts { grid-template-columns: minmax(0, 1fr); }
}
</style>
