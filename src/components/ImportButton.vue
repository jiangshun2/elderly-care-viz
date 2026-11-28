<template>
  <span class="import-wrap">
    <el-button v-if="visible" size="small" :loading="submitting" :title="USE_MOCK ? '静态演示模式：CSV 导入需要连接后端服务' : ''" @click="openDialog">导入 CSV</el-button>

    <el-dialog v-model="dialogVisible" title="导入 CSV" width="min(640px, 94vw)" @closed="reset">
      <el-form label-position="top">
        <el-form-item label="导入类型" required>
          <el-select v-model="form.type" style="width:100%" @change="onTypeChange">
            <el-option v-for="item in availableTypes" :key="item.type" :label="item.label" :value="item.type" />
          </el-select>
        </el-form-item>

        <el-form-item label="模板">
          <el-button link type="primary" :loading="downloading" @click="downloadTemplate">下载当前类型模板</el-button>
          <span class="hint">表头需与模板一致；文件编码建议 UTF-8。</span>
        </el-form-item>

        <el-form-item label="CSV 文件" required>
          <el-upload
            drag
            action="#"
            :auto-upload="false"
            :show-file-list="false"
            accept=".csv,text/csv"
            :on-change="onFileChange"
          >
            <div class="upload-inner">
              <div class="upload-title">{{ fileName || '点击或拖拽 CSV 到此处' }}</div>
              <div class="hint">仅支持 .csv，建议先用模板填写</div>
            </div>
          </el-upload>
        </el-form-item>
      </el-form>

      <el-alert
        v-if="result"
        :type="result.failed ? (result.success ? 'warning' : 'error') : 'success'"
        :closable="false"
        show-icon
      >
        <template #title>
          共 {{ result.total }} 行：成功 {{ result.success }}，跳过 {{ result.skipped }}，失败 {{ result.failed }}
        </template>
      </el-alert>

      <el-table
        v-if="result && result.errors && result.errors.length"
        :data="result.errors"
        size="small"
        max-height="240"
        class="error-table"
      >
        <el-table-column prop="line" label="行号" width="80" />
        <el-table-column prop="reason" label="失败原因" />
      </el-table>

      <template #footer>
        <el-button @click="dialogVisible = false">关闭</el-button>
        <el-button type="primary" :loading="submitting" :disabled="!content" @click="submit">开始导入</el-button>
      </template>
    </el-dialog>
  </span>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getImportCapabilities, submitImport, downloadImportTemplate } from '@/api/modules/importApi'
import { USE_MOCK } from '@/api/request'
import { useAppStore } from '@/stores/app'

const props = defineProps({
  types: { type: Array, default: () => [] }
})
const emit = defineEmits(['imported'])

const store = useAppStore()
const capabilities = ref({ types: [] })
const dialogVisible = ref(false)
const downloading = ref(false)
const submitting = ref(false)
const fileName = ref('')
const content = ref('')
const result = ref(null)
const form = reactive({ type: '' })

/** 只展示当前看板允许、且后端声明的导入类型 */
const availableTypes = computed(() => {
  const map = new Map((capabilities.value.types || []).map((item) => [item.type, item]))
  return props.types.map((type) => map.get(type)).filter(Boolean)
})

/** 与导出保持一致：仅社区管理员且存在可用类型时露出入口；静态演示保留入口并提示不可用 */
const visible = computed(() => store.authorization?.role === 'community_admin'
  && (USE_MOCK ? props.types.length > 0 : availableTypes.value.length > 0))

onMounted(async () => {
  if (USE_MOCK) return
  try {
    capabilities.value = await getImportCapabilities()
  } catch (error) {
    capabilities.value = { types: [] }
    if (!error?.response) ElMessage.warning('导入服务暂不可用，请确认后端已启动后刷新页面')
  }
})

function openDialog() {
  if (USE_MOCK) {
    ElMessage.info('静态演示模式：CSV 导入需要社区后端与数据库，当前仅展示界面')
    return
  }
  form.type = availableTypes.value[0]?.type || ''
  result.value = null
  fileName.value = ''
  content.value = ''
  dialogVisible.value = true
}

function onTypeChange() {
  result.value = null
  fileName.value = ''
  content.value = ''
}

function onFileChange(uploadFile) {
  const file = uploadFile?.raw
  if (!file) return
  if (!file.name.toLowerCase().endsWith('.csv')) {
    ElMessage.warning('请选择 .csv 文件')
    return
  }
  fileName.value = file.name
  const reader = new FileReader()
  reader.onload = () => {
    content.value = String(reader.result || '')
  }
  reader.onerror = () => ElMessage.error('读取文件失败，请重试')
  reader.readAsText(file, 'UTF-8')
}

async function downloadTemplate() {
  if (!form.type) return
  downloading.value = true
  try {
    await downloadImportTemplate(form.type)
    ElMessage.success('模板已下载')
  } catch (error) {
    if (!error?.response) ElMessage.error('模板下载失败：无法连接后端服务')
  } finally {
    downloading.value = false
  }
}

async function submit() {
  if (!form.type) {
    ElMessage.warning('请选择导入类型')
    return
  }
  if (!content.value) {
    ElMessage.warning('请选择 CSV 文件')
    return
  }
  submitting.value = true
  result.value = null
  try {
    const data = await submitImport(form.type, { filename: fileName.value, content: content.value })
    result.value = data
    if (data.success > 0) emit('imported')
    if (data.failed === 0) {
      ElMessage.success(`导入完成：成功 ${data.success} 行`)
    } else {
      ElMessage.warning(`导入完成：成功 ${data.success} 行，失败 ${data.failed} 行`)
    }
  } catch (error) {
    if (!error?.response) ElMessage.error('导入失败：无法连接后端服务，请稍后重试')
  } finally {
    submitting.value = false
  }
}

function reset() {
  result.value = null
  fileName.value = ''
  content.value = ''
}
</script>

<style lang="scss" scoped>
.import-wrap { display: inline-flex; }
.hint { margin: 0 0 0 8px; font-size: 12.5px; line-height: 1.7; color: $text-3; }
.upload-inner { padding: 8px 12px; text-align: center; }
.upload-title { font-size: 13px; color: $text-2; }
.error-table { margin-top: 8px; }
</style>
