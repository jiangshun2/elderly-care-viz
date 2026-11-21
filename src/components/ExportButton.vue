<template>
  <span class="export-wrap">
    <el-button v-if="visible" size="small" :loading="loading" @click="dialogVisible = true">导出 CSV</el-button>
    <el-dialog v-model="dialogVisible" title="确认导出范围" width="min(520px, 94vw)">
      <p class="tip">{{ capabilities.note || '导出会带上当前社区与时间范围；字段已按隐私规则收敛。' }}</p>
      <div class="row"><span>数据类型</span><strong>{{ typeLabel }}</strong></div>
      <div class="row"><span>数据范围</span><strong>{{ scopeLabel }}</strong></div>
      <div class="row"><span>时间范围</span><strong>{{ days }} 天</strong></div>
      <div class="row"><span>导出字段</span><strong>{{ fields }}</strong></div>
      <div class="row"><span>上限</span><strong>{{ capabilities.maxRows || 5000 }} 行</strong></div>
      <p class="tip tip--warn">此次导出会记录操作人、时间与范围，用于事后核对。</p>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="loading" @click="confirm">确认导出</el-button>
      </template>
    </el-dialog>
  </span>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { downloadExport, getExportCapabilities } from '@/api/modules/exportApi'
import { useAppStore } from '@/stores/app'

const props = defineProps({
  type: { type: String, required: true },
  fields: { type: String, default: '' }
})

const store = useAppStore()
const dialogVisible = ref(false)
const loading = ref(false)
const scopeLabel = computed(() => (store.community === 'all' ? '全部社区' : store.communityName))
const days = computed(() => store.days)

// 当前岗位能导哪些类型由后端决定，前端不写死
const capabilities = ref({ types: [], maxRows: 5000, note: '' })
const allowed = computed(() => capabilities.value.types || [])
const allowedLabel = computed(() => {
  const hit = allowed.value.find((item) => item.type === props.type)
  return hit ? hit.label : ''
})
const typeLabel = computed(() => allowedLabel.value || props.type)
const visible = computed(() => allowed.value.some((item) => item.type === props.type))

onMounted(async () => {
  try {
    capabilities.value = await getExportCapabilities()
  } catch {
    capabilities.value = { types: [] }
  }
})

async function confirm() {
  loading.value = true
  try {
    const result = await downloadExport(props.type, { days: days.value })
    ElMessage.success(`已导出 ${result.rows} 条（${result.filename}）`)
    dialogVisible.value = false
  } catch (error) {
    if (!error?.response) ElMessage.error('导出失败，请重试')
  } finally {
    loading.value = false
  }
}
</script>

<style lang="scss" scoped>
.export-wrap { display: inline-flex; }

.tip {
  margin: 0 0 10px;
  font-size: 12.5px;
  line-height: 1.6;
  color: $text-3;
}

.tip--warn { color: #b7791f; }

.row {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding: 8px 12px;
  margin-bottom: 6px;
  border-radius: 6px;
  background: $panel-sub;
  font-size: 12.5px;
  color: $text-2;
}

.row strong {
  font-weight: 600;
  color: $text-1;
  text-align: right;
}
</style>
