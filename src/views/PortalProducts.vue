<template>
  <div class="page">
    <PanelBox title="养老保健品" :sub="`共 ${total} 件在售`">
      <div class="filters">
        <el-input v-model="keyword" size="small" placeholder="商品名称或品牌" clearable style="width: 200px" @keyup.enter="load" />
        <el-select v-model="category" size="small" placeholder="分类" clearable style="width: 150px" @change="load">
          <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
        </el-select>
        <el-button size="small" type="primary" @click="load">查询</el-button>
      </div>

      <div class="product-grid">
        <router-link v-for="row in list" :key="row.id" :to="`/portal/products/${row.id}`" class="product-card">
          <span class="product-card__art">
            <img :src="artOf(row.category)" :alt="`${row.category}商品示意插画`" width="460" height="393" loading="lazy" decoding="async" />
          </span>
          <h3 class="product-card__name">{{ row.name }}</h3>
          <p class="product-card__meta">{{ row.category }} · {{ row.brand }}</p>
          <p class="product-card__intro">{{ row.intro }}</p>
          <div class="product-card__foot">
            <span class="product-card__price">{{ row.price }}<small> 元/{{ row.unit }}</small></span>
            <span class="product-card__stock">库存 {{ row.stock }}</span>
            <el-button size="small" type="primary" :disabled="row.stock <= 0" @click="openBuy(row)">购买</el-button>
          </div>
        </router-link>
        <EmptyArt v-if="!list.length" :webp="homeServiceWebp" :png="homeServicePng" description="暂无商品" />
      </div>
    </PanelBox>

    <el-dialog v-model="buyVisible" title="确认下单" width="min(420px, 94vw)">
      <p class="buy-name">{{ buying?.name }}</p>
      <el-form label-position="top">
        <el-form-item label="数量">
          <el-input-number v-model="quantity" :min="1" :max="Math.max(1, buying?.stock || 1)" />
        </el-form-item>
      </el-form>
      <p class="buy-total">合计：{{ (buying?.price || 0) * quantity }} 元</p>
      <template #footer>
        <el-button @click="buyVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitBuy">提交订单</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import PanelBox from '@/components/PanelBox.vue'
import EmptyArt from '@/components/EmptyArt.vue'
import { getProducts, purchaseProduct } from '@/api/modules/portal'
import { useAppStore } from '@/stores/app'
import homeServiceWebp from '@/assets/illustrations/home-service.webp'
import wellnessWebp from '@/assets/illustrations/wellness.webp'
import elderArchiveWebp from '@/assets/illustrations/elder-archive.webp'
import institutionWebp from '@/assets/illustrations/institution.webp'
import productMedicalWebp from '@/assets/illustrations/product-medical.webp'
import productCareWebp from '@/assets/illustrations/product-care.webp'
import productNutritionWebp from '@/assets/illustrations/product-nutrition.webp'
import homeServicePng from '@/assets/illustrations/home-service.png'

const router = useRouter()
const store = useAppStore()
const list = ref([])
const total = ref(0)
const categories = ref(['营养保健', '护理用品', '康复器械', '老年食品'])
const category = ref('')
const keyword = ref('')
const buyVisible = ref(false)
const buying = ref(null)
const quantity = ref(1)
const submitting = ref(false)

/** 按商品分类给出主题插画 */
const CATEGORY_ART = {
  营养保健: productNutritionWebp,
  老年食品: productNutritionWebp,
  护理用品: productCareWebp,
  康复器械: productMedicalWebp
}

function artOf(category) {
  return CATEGORY_ART[category] || wellnessWebp
}

async function load() {
  const data = await getProducts({ category: category.value || undefined, keyword: keyword.value || undefined, size: 60 })
  list.value = data?.list || []
  total.value = data?.total || 0
  const found = [...new Set(list.value.map((row) => row.category).filter(Boolean))]
  if (found.length) categories.value = [...new Set([...categories.value, ...found])]
}

function openBuy(row) {
  if (!store.authorization?.role) {
    ElMessage.warning('下单需要登录个人账号')
    router.push('/login')
    return
  }
  buying.value = row
  quantity.value = 1
  buyVisible.value = true
}

async function submitBuy() {
  submitting.value = true
  try {
    const result = await purchaseProduct({ productId: buying.value.id, quantity: quantity.value, price: buying.value.price })
    ElMessage.success(result.message || '下单成功')
    buyVisible.value = false
    load()
  } catch (error) {
    if (!error?.response) ElMessage.error('下单失败，请重试')
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<style lang="scss" scoped>
.filters { display: flex; flex-wrap: wrap; align-items: center; gap: 10px; margin-bottom: 14px; }

.product-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(250px, 1fr)); gap: 14px; }

.product-card {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 14px 16px;
  border: 1px solid $border;
  border-radius: 10px;
  background: $panel-sub;
  color: inherit;
  text-decoration: none;
  transition: transform .18s ease, box-shadow .18s ease, border-color .18s ease;

  &:hover { transform: translateY(-2px); box-shadow: $shadow-md; border-color: rgba(242, 166, 59, .45); }
  &:focus-visible { outline: 2px solid $primary; outline-offset: 2px; }
}

.product-card__art {
  display: block;
  margin: -14px -16px 10px;
  height: 104px;
  background: linear-gradient(180deg, rgba(242, 166, 59, .1), rgba(58, 111, 240, .07));
  overflow: hidden;
}

.product-card__art img { width: 100%; height: 100%; object-fit: contain; padding: 4px 10px; }

.product-card__name { margin: 0; font-size: 14.5px; color: $text-1; }
.product-card__meta { margin: 0; font-size: 12px; color: $text-3; }
.product-card__intro { margin: 4px 0 0; font-size: 12.5px; line-height: 1.6; color: $text-2; }
.product-card__foot { display: flex; align-items: center; gap: 10px; margin-top: 8px; }
.product-card__price { font-size: 16px; font-weight: 700; color: $primary; }
.product-card__price small { font-size: 11px; font-weight: 500; color: $text-3; }
.product-card__stock { flex: 1; font-size: 12px; color: $text-3; }

.buy-name { margin: 0 0 12px; font-size: 14px; color: $text-1; }
.buy-total { margin: 0; font-size: 13px; color: $text-2; }
</style>
