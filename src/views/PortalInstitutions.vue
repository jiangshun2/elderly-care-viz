<template>
  <div class="page">
    <PanelBox title="找养老院" :sub="`共 ${total} 家已审核机构`">
      <template #extra>
        <el-button link type="primary" @click="router.push('/portal/apply')">我要入驻</el-button>
      </template>
      <div class="filters">
        <el-input v-model="filters.keyword" size="small" placeholder="机构名称或特色" clearable style="width: 190px" @keyup.enter="load" />
        <el-select v-model="filters.city" size="small" placeholder="城市" clearable style="width: 120px" @change="load">
          <el-option v-for="c in cities" :key="c" :label="c" :value="c" />
        </el-select>
        <el-select v-model="filters.type" size="small" placeholder="性质" clearable style="width: 120px" @change="load">
          <el-option v-for="t in TYPES" :key="t" :label="t" :value="t" />
        </el-select>
        <el-select v-model="filters.category" size="small" placeholder="类别" clearable style="width: 150px" @change="load">
          <el-option v-for="c in CATEGORIES" :key="c" :label="c" :value="c" />
        </el-select>
        <el-select v-model="priceRange" size="small" placeholder="价格" clearable style="width: 150px" @change="load">
          <el-option v-for="r in PRICE_RANGES" :key="r.label" :label="r.label" :value="r.label" />
        </el-select>
        <el-button size="small" type="primary" @click="load">查询</el-button>
      </div>

      <div class="tag-row">
        <button v-for="tag in HOT_TAGS" :key="tag" type="button" class="tag-chip" :class="{ 'is-on': filters.tag === tag }" @click="pickTag(tag)">
          {{ tag }}
        </button>
      </div>

      <div class="inst-grid">
        <router-link v-for="row in list" :key="row.id" :to="`/portal/institutions/${row.id}`" class="inst-card">
          <span class="inst-card__art">
            <img :src="artOf(row.category)" :alt="`${row.category}机构示意插画`" width="460" height="346" loading="lazy" decoding="async" />
          </span>
          <header class="inst-card__head">
            <h3 class="inst-card__name">{{ row.name }}</h3>
            <span class="inst-card__price">{{ row.priceMonth }}<small> 元/月</small></span>
          </header>
          <p class="inst-card__meta">{{ row.city }} · {{ row.district }} · {{ row.type }} / {{ row.category }} · {{ row.beds }} 床位</p>
          <p class="inst-card__intro">{{ row.intro }}</p>
          <div class="inst-card__foot">
            <div class="inst-card__tags">
              <span v-for="tag in (row.tags || '').split(',').filter(Boolean)" :key="tag" class="inst-tag">{{ tag }}</span>
            </div>
            <span class="inst-card__more">查看详情 →</span>
          </div>
        </router-link>
        <EmptyArt v-if="!list.length" :webp="communitySafeWebp" :png="communitySafePng" description="没有符合条件的养老院，换个筛选条件试试" />
      </div>
    </PanelBox>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import PanelBox from '@/components/PanelBox.vue'
import EmptyArt from '@/components/EmptyArt.vue'
import { getInstitutions } from '@/api/modules/portal'
import communitySafeWebp from '@/assets/illustrations/community-safe.webp'
import communitySafePng from '@/assets/illustrations/community-safe.png'
import institutionWebp from '@/assets/illustrations/institution.webp'
import homeServiceWebp from '@/assets/illustrations/home-service.webp'
import elderArchiveWebp from '@/assets/illustrations/elder-archive.webp'
import institutionCareWebp from '@/assets/illustrations/institution-care.webp'

const router = useRouter()
const TYPES = ['民办', '民办非', '公办民营']
const CATEGORIES = ['老年公寓', '社区照料中心', '综合性养老机构', '护理院']
const PRICE_RANGES = [
  { label: '1000~2000 元', min: 1000, max: 2000 },
  { label: '2000~3000 元', min: 2000, max: 3000 },
  { label: '3000~5000 元', min: 3000, max: 5000 },
  { label: '5000 元以上', min: 5000, max: null }
]
const HOT_TAGS = ['高端养老院', '医养结合', '失能老人护理', '医保定点', '连锁品牌', '可试住体验', '候鸟旅居']

const list = ref([])
const cities = ref([])
const total = ref(0)
const filters = reactive({ keyword: '', city: '', type: '', category: '', tag: '' })
const priceRange = ref('')

/** 按机构类别给出主题插画，避免所有卡片长得一样 */
const CATEGORY_ART = {
  老年公寓: institutionWebp,
  综合性养老机构: institutionWebp,
  社区照料中心: institutionCareWebp,
  护理院: elderArchiveWebp
}

function artOf(category) {
  return CATEGORY_ART[category] || communitySafeWebp
}

async function load() {
  const range = PRICE_RANGES.find((r) => r.label === priceRange.value)
  const data = await getInstitutions({
    keyword: filters.keyword || undefined,
    city: filters.city || undefined,
    type: filters.type || undefined,
    category: filters.category || undefined,
    tag: filters.tag || undefined,
    minPrice: range?.min,
    maxPrice: range?.max,
    size: 60
  })
  list.value = data?.list || []
  total.value = data?.total || 0
  cities.value = data?.cities || []
}

function pickTag(tag) {
  filters.tag = filters.tag === tag ? '' : tag
  load()
}

onMounted(load)
</script>

<style lang="scss" scoped>
.filters { display: flex; flex-wrap: wrap; align-items: center; gap: 10px; margin-bottom: 10px; }

.tag-row { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 14px; }

.tag-chip {
  padding: 4px 10px;
  border: 1px solid $border;
  border-radius: 14px;
  background: $panel-sub;
  color: $text-2;
  font-size: 12px;
  cursor: pointer;

  &.is-on { border-color: $primary; background: $primary-soft; color: $primary; }
  &:focus-visible { outline: 2px solid $primary; outline-offset: 1px; }
}

.inst-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(280px, 1fr)); gap: 14px; }

.inst-card {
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

  &:hover { transform: translateY(-2px); box-shadow: $shadow-md; border-color: rgba(58, 111, 240, .35); }
  &:focus-visible { outline: 2px solid $primary; outline-offset: 2px; }
}

.inst-card__foot { display: flex; align-items: center; justify-content: space-between; gap: 8px; margin-top: 4px; }
.inst-card__more { flex: none; font-size: 12px; color: $primary; }

.inst-card__art {
  display: block;
  margin: -14px -16px 10px;
  height: 108px;
  background: linear-gradient(180deg, rgba(58, 111, 240, .08), rgba(18, 176, 164, .08));
  overflow: hidden;
}

.inst-card__art img { width: 100%; height: 100%; object-fit: contain; padding: 4px 10px; }

.inst-card__head { display: flex; align-items: baseline; justify-content: space-between; gap: 10px; }
.inst-card__name { margin: 0; font-size: 14.5px; color: $text-1; }
.inst-card__price { flex: none; font-size: 16px; font-weight: 700; color: $primary; }
.inst-card__price small { font-size: 11px; font-weight: 500; color: $text-3; }
.inst-card__meta { margin: 8px 0 6px; font-size: 12px; color: $text-3; }
.inst-card__intro { margin: 0 0 10px; font-size: 12.5px; line-height: 1.6; color: $text-2; }

.inst-card__tags { display: flex; flex-wrap: wrap; gap: 6px; }
.inst-tag { padding: 1px 8px; border-radius: 4px; background: rgba(58, 111, 240, .1); color: $primary; font-size: 11px; }
</style>
