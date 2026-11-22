<template>
  <div class="page">
    <div class="consult-layout">
      <PanelBox title="养老咨询" sub="政策、照护、选机构与适老化改造都可以在这里提问">
        <el-form label-position="top" class="consult-form">
          <div class="grid-2">
            <el-form-item label="称呼" required>
              <el-input v-model="form.contactName" placeholder="怎么称呼您" maxlength="20" />
            </el-form-item>
            <el-form-item label="联系电话" required>
              <el-input v-model="form.contactPhone" placeholder="便于回访" maxlength="20" />
            </el-form-item>
          </div>
          <el-form-item label="咨询主题">
            <el-select v-model="form.topic" style="width:100%">
              <el-option v-for="t in TOPICS" :key="t" :label="t" :value="t" />
            </el-select>
          </el-form-item>
          <el-form-item label="咨询内容" required>
            <el-input v-model="form.content" type="textarea" :rows="5" maxlength="300" show-word-limit placeholder="描述您的情况或问题（至少 5 个字）" />
          </el-form-item>
          <el-button type="primary" :loading="submitting" @click="submit">提交咨询</el-button>
          <span class="consult-hint">{{ isLoggedIn ? '提交后可在「个人中心 · 我的咨询」查看进度' : '未登录也可以提交，我们通过电话回访' }}</span>
        </el-form>
      </PanelBox>

      <PanelBox title="常见问题" sub="先看看这些能不能解决">
        <ul class="faq">
          <li v-for="item in faq" :key="item.q">
            <strong>{{ item.q }}</strong>
            <p>{{ item.a }}</p>
          </li>
        </ul>
      </PanelBox>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import PanelBox from '@/components/PanelBox.vue'
import { submitConsultation } from '@/api/modules/portal'
import { useAppStore } from '@/stores/app'

const route = useRoute()
const store = useAppStore()
const isLoggedIn = computed(() => !!store.authorization?.role)
const submitting = ref(false)
const TOPICS = ['养老咨询', '机构选择', '照护服务', '适老化改造', '补贴政策']

const faq = [
  { q: '怎么挑选养老院？', a: '优先看护理类型（失能、失智、医养结合）、与家的距离和月费区间，平台列表支持按城市、价格与特色标签筛选。' },
  { q: '机构入驻需要什么材料？', a: '机构名称、性质类别、地址、床位与月费、联系人与特色服务说明；提交后由社区管理员审核并开通机构账号。' },
  { q: '咨询后多久回复？', a: '提交咨询后由社区工作人员按顺序回访，登录用户可在个人中心查看处理进度。' }
]

const form = reactive({ contactName: '', contactPhone: '', topic: '养老咨询', content: '' })

// 从机构/课程详情页带过来的咨询主题自动预填
onMounted(() => {
  const topic = route.query.topic
  if (topic) {
    form.topic = '养老咨询'
    form.content = `我想了解：${topic}`
  }
})

async function submit() {
  if (!form.contactName || !form.contactPhone || form.content.trim().length < 5) {
    ElMessage.warning('请填写称呼、联系电话和不少于 5 个字的咨询内容')
    return
  }
  submitting.value = true
  try {
    const result = await submitConsultation({ ...form })
    ElMessage.success(result.message || '咨询已提交')
    form.content = ''
  } catch (error) {
    if (!error?.response) ElMessage.error('提交失败，请重试')
  } finally {
    submitting.value = false
  }
}
</script>

<style lang="scss" scoped>
.consult-layout { display: grid; grid-template-columns: minmax(0, 1.5fr) minmax(0, 1fr); gap: 14px; align-items: start; }
.grid-2 { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 0 14px; }
.consult-form { margin-top: 12px; }
.consult-hint { margin-left: 12px; font-size: 12px; color: $text-3; }

.faq { margin: 0; padding: 0; list-style: none; display: grid; gap: 12px; }
.faq strong { font-size: 13px; color: $text-1; }
.faq p { margin: 4px 0 0; font-size: 12.5px; line-height: 1.65; color: $text-2; }

@media (max-width: 980px) {
  .consult-layout { grid-template-columns: minmax(0, 1fr); }
  .grid-2 { grid-template-columns: minmax(0, 1fr); }
}
</style>
