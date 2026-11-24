<template>
  <div class="page">
    <PanelBox title="老年大学" :sub="`共 ${total} 门课程`">
      <div class="filters">
        <el-input v-model="keyword" size="small" placeholder="课程或讲师" clearable style="width: 200px" @keyup.enter="load" />
        <el-select v-model="category" size="small" placeholder="分类" clearable style="width: 140px" @change="load">
          <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
        </el-select>
        <el-button size="small" type="primary" @click="load">查询</el-button>
      </div>

      <div class="course-grid">
        <router-link v-for="row in list" :key="row.id" :to="`/portal/courses/${row.id}`" class="course-card">
          <span class="course-card__art">
            <img :src="artOf(row.category)" :alt="`${row.category}课程示意插画`" width="460" height="369" loading="lazy" decoding="async" />
          </span>
          <h3 class="course-card__name">{{ row.name }}</h3>
          <p class="course-card__meta">{{ row.category }} · {{ row.teacher }} · {{ row.schedule }}</p>
          <p class="course-card__meta">{{ row.place }}</p>
          <p class="course-card__intro">{{ row.intro }}</p>
          <div class="course-card__foot">
            <span class="course-card__price">{{ row.price ? `${row.price} 元/课时` : '公益课程' }}</span>
            <span class="course-card__seat">已报 {{ row.enrolled }}/{{ row.capacity }} 人</span>
          </div>
        </router-link>
        <EmptyArt v-if="!list.length" :webp="elderArchiveWebp" :png="elderArchivePng" description="暂无课程，试试其他分类" />
      </div>
    </PanelBox>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import PanelBox from '@/components/PanelBox.vue'
import EmptyArt from '@/components/EmptyArt.vue'
import { getCourses } from '@/api/modules/portal'
import elderArchiveWebp from '@/assets/illustrations/elder-archive.webp'
import universityWebp from '@/assets/illustrations/university.webp'
import staffRosterWebp from '@/assets/illustrations/staff-roster.webp'
import courseHealthWebp from '@/assets/illustrations/course-health.webp'
import courseActivityWebp from '@/assets/illustrations/course-activity.webp'
import elderArchivePng from '@/assets/illustrations/elder-archive.png'

const list = ref([])
const total = ref(0)
const categories = ref(['文化课程', '健康课程', '科技课程', '艺术课程', '体育课程'])
const category = ref('')
const keyword = ref('')

/** 按课程分类给出主题插画 */
const CATEGORY_ART = {
  文化课程: universityWebp,
  科技课程: universityWebp,
  健康课程: courseHealthWebp,
  艺术课程: courseActivityWebp,
  体育课程: courseHealthWebp
}

function artOf(category) {
  return CATEGORY_ART[category] || universityWebp
}

async function load() {
  const data = await getCourses({ category: category.value || undefined, keyword: keyword.value || undefined, size: 60 })
  list.value = data?.list || []
  total.value = data?.total || 0
  const found = [...new Set(list.value.map((row) => row.category).filter(Boolean))]
  if (found.length) categories.value = [...new Set([...categories.value, ...found])]
}

onMounted(load)
</script>

<style lang="scss" scoped>
.filters { display: flex; flex-wrap: wrap; align-items: center; gap: 10px; margin-bottom: 14px; }

.course-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(260px, 1fr)); gap: 14px; }

.course-card {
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

  &:hover { transform: translateY(-2px); box-shadow: $shadow-md; border-color: rgba(18, 176, 164, .4); }
  &:focus-visible { outline: 2px solid $primary; outline-offset: 2px; }
}

.course-card__art {
  display: block;
  margin: -14px -16px 10px;
  height: 96px;
  background: linear-gradient(180deg, rgba(18, 176, 164, .1), rgba(58, 111, 240, .08));
  overflow: hidden;
}

.course-card__art img { width: 100%; height: 100%; object-fit: contain; padding: 4px 10px; }

.course-card__name { margin: 0; font-size: 14.5px; color: $text-1; }
.course-card__meta { margin: 0; font-size: 12px; color: $text-3; }
.course-card__intro { margin: 4px 0 0; font-size: 12.5px; line-height: 1.6; color: $text-2; }
.course-card__foot { display: flex; align-items: center; justify-content: space-between; gap: 8px; margin-top: 6px; }
.course-card__price { font-size: 13px; font-weight: 600; color: $primary; }
.course-card__seat { font-size: 12px; color: $text-3; }
</style>
