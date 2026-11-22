<template>
  <div class="page">
    <el-breadcrumb separator="/" class="crumb">
      <el-breadcrumb-item :to="{ path: '/portal' }">养老服务</el-breadcrumb-item>
      <el-breadcrumb-item :to="{ path: '/portal/products' }">养老保健品</el-breadcrumb-item>
      <el-breadcrumb-item>{{ detail.name || '商品详情' }}</el-breadcrumb-item>
    </el-breadcrumb>

    <div v-if="detail.id" class="goods-detail">
      <section class="goods-detail__hero">
        <figure class="goods-detail__art">
          <img :src="wellnessWebp" alt="适老用品插画：血压计、营养品与助行器具" width="460" height="393" />
        </figure>
        <div class="goods-detail__info">
          <span class="goods-detail__cat">{{ detail.category }}</span>
          <h1>{{ detail.name }}</h1>
          <p class="goods-detail__intro">{{ detail.intro }}</p>
          <dl class="goods-detail__facts">
            <div><dt>品牌</dt><dd>{{ detail.brand }}</dd></div>
            <div><dt>计价单位</dt><dd>{{ detail.unit }}</dd></div>
            <div><dt>库存</dt><dd>{{ detail.stock }}</dd></div>
            <div><dt>已售</dt><dd>{{ detail.sales }}</dd></div>
          </dl>
          <div class="goods-detail__buy">
            <strong>{{ detail.price }}<small> 元/{{ detail.unit }}</small></strong>
            <el-button type="primary" :disabled="detail.stock <= 0" @click="buy">立即购买</el-button>
          </div>
        </div>
      </section>
    </div>

    <EmptyArt v-else-if="!loading" :webp="wellnessWebp" :png="wellnessPng" description="商品不存在" />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import EmptyArt from '@/components/EmptyArt.vue'
import { getProduct, purchaseProduct } from '@/api/modules/portal'
import { useAppStore } from '@/stores/app'
import wellnessWebp from '@/assets/illustrations/wellness.webp'
import wellnessPng from '@/assets/illustrations/wellness.png'

const route = useRoute()
const router = useRouter()
const store = useAppStore()
const detail = ref({})
const loading = ref(true)

async function buy() {
  if (!store.authorization?.role) {
    ElMessage.warning('下单需要登录个人账号')
    router.push('/login')
    return
  }
  try {
    const result = await purchaseProduct({ productId: detail.value.id, quantity: 1, price: detail.value.price })
    ElMessage.success(result.message || '下单成功')
    router.push('/my')
  } catch (error) {
    if (!error?.response) ElMessage.error('下单失败，请重试')
  }
}

onMounted(async () => {
  try {
    detail.value = await getProduct(route.params.id)
  } catch {
    detail.value = {}
  } finally {
    loading.value = false
  }
})
</script>

<style lang="scss" scoped>
.crumb { margin-bottom: 12px; }

.goods-detail__hero {
  display: grid;
  grid-template-columns: 380px minmax(0, 1fr);
  gap: 24px;
  align-items: center;
  padding: 22px 26px;
  border: 1px solid $border;
  border-radius: 16px;
  background: linear-gradient(120deg, rgba(242, 166, 59, .08), rgba(58, 111, 240, .07)), $panel;
}

.goods-detail__art { margin: 0; }
.goods-detail__art img { width: 100%; height: auto; }

.goods-detail__cat { display: inline-block; padding: 1px 9px; border-radius: 4px; background: rgba(18, 176, 164, .14); color: $teal; font-size: 11.5px; }
.goods-detail__info h1 { margin: 10px 0 8px; font-size: 22px; color: $text-1; }
.goods-detail__intro { margin: 0 0 14px; font-size: 13px; line-height: 1.8; color: $text-2; }

.goods-detail__facts { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px 16px; margin: 0 0 16px; }
.goods-detail__facts div { display: flex; gap: 10px; font-size: 13px; }
.goods-detail__facts dt { flex: none; width: 68px; color: $text-3; }
.goods-detail__facts dd { margin: 0; color: $text-1; }

.goods-detail__buy { display: flex; align-items: center; gap: 16px; }
.goods-detail__buy strong { font-size: 26px; color: $primary; }
.goods-detail__buy small { font-size: 12px; font-weight: 500; color: $text-3; }

@media (max-width: 900px) {
  .goods-detail__hero { grid-template-columns: minmax(0, 1fr); }
  .goods-detail__facts { grid-template-columns: minmax(0, 1fr); }
}
</style>
