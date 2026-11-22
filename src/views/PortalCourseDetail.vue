<template>
  <div class="page">
    <el-breadcrumb separator="/" class="crumb">
      <el-breadcrumb-item :to="{ path: '/portal' }">养老服务</el-breadcrumb-item>
      <el-breadcrumb-item :to="{ path: '/portal/courses' }">老年大学</el-breadcrumb-item>
      <el-breadcrumb-item>{{ detail.name || '课程详情' }}</el-breadcrumb-item>
    </el-breadcrumb>

    <div v-if="detail.id" class="course-detail">
      <section class="course-detail__hero">
        <div>
          <span class="course-detail__cat">{{ detail.category }}</span>
          <h1>{{ detail.name }}</h1>
          <p class="course-detail__intro">{{ detail.intro }}</p>
        </div>
        <figure class="course-detail__art">
          <img :src="universityWebp" alt="老年大学课堂插画" width="460" height="369" />
        </figure>
      </section>

      <section class="grid-12">
        <div class="col-7">
          <PanelBox title="课程安排" sub="社区就近开班">
            <dl class="facts">
              <div><dt>授课老师</dt><dd>{{ detail.teacher }}</dd></div>
              <div><dt>上课时间</dt><dd>{{ detail.schedule }}</dd></div>
              <div><dt>上课地点</dt><dd>{{ detail.place }}</dd></div>
              <div><dt>班级容量</dt><dd>{{ detail.enrolled }} / {{ detail.capacity }} 人</dd></div>
              <div><dt>课时费用</dt><dd>{{ detail.price ? `${detail.price} 元/课时` : '公益课程' }}</dd></div>
              <div><dt>课程分类</dt><dd>{{ detail.category }}</dd></div>
            </dl>
          </PanelBox>
        </div>
        <div class="col-5">
          <PanelBox title="报名咨询" sub="留联系方式由社区回访">
            <p class="tip">老年大学课程由社区统一排课，报名请先留下联系方式，社区工作人员会与你确认班次与名额。</p>
            <el-button type="primary" style="width:100%" @click="goConsult">咨询报名</el-button>
            <el-button style="width:100%;margin-top:10px" @click="router.push('/portal/courses')">返回课程列表</el-button>
          </PanelBox>
        </div>
      </section>
    </div>

    <EmptyArt v-else-if="!loading" :webp="universityWebp" :png="universityPng" description="课程不存在" />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import PanelBox from '@/components/PanelBox.vue'
import EmptyArt from '@/components/EmptyArt.vue'
import { getCourse } from '@/api/modules/portal'
import universityWebp from '@/assets/illustrations/university.webp'
import universityPng from '@/assets/illustrations/university.png'

const route = useRoute()
const router = useRouter()
const detail = ref({})
const loading = ref(true)

function goConsult() {
  router.push({ path: '/portal/consult', query: { topic: `咨询报名：${detail.value.name}` } })
}

onMounted(async () => {
  try {
    detail.value = await getCourse(route.params.id)
  } catch {
    detail.value = {}
  } finally {
    loading.value = false
  }
})
</script>

<style lang="scss" scoped>
.crumb { margin-bottom: 12px; }

.course-detail__hero {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 300px;
  align-items: center;
  gap: 20px;
  margin-bottom: 14px;
  padding: 20px 24px;
  border: 1px solid $border;
  border-radius: 16px;
  background: linear-gradient(120deg, rgba(18, 176, 164, .09), rgba(58, 111, 240, .07)), $panel;
}

.course-detail__cat { display: inline-block; padding: 1px 9px; border-radius: 4px; background: rgba(18, 176, 164, .14); color: $teal; font-size: 11.5px; }
.course-detail__hero h1 { margin: 10px 0 8px; font-size: 22px; color: $text-1; }
.course-detail__intro { margin: 0; max-width: 52ch; font-size: 13px; line-height: 1.8; color: $text-2; }
.course-detail__art { margin: 0; }
.course-detail__art img { width: 100%; height: auto; }

.facts { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px 16px; margin: 0; }
.facts div { display: flex; gap: 10px; font-size: 13px; }
.facts dt { flex: none; width: 72px; color: $text-3; }
.facts dd { margin: 0; color: $text-1; }

.tip { margin: 0 0 14px; font-size: 13px; line-height: 1.8; color: $text-2; }

@media (max-width: 900px) {
  .course-detail__hero { grid-template-columns: minmax(0, 1fr); }
  .facts { grid-template-columns: minmax(0, 1fr); }
}
</style>
