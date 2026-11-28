<template>
  <span class="export-wrap">
    <el-button v-if="visible" size="small" :loading="loading" :title="USE_MOCK ? '静态演示模式：CSV 导出需要连接后端服务' : ''" @click="onClick">
      {{ isAdmin ? '导出 CSV' : '申请导出' }}
    </el-button>

    <!-- 个人账号：提交导出申请，等待社区管理员审批 -->
    <el-dialog v-model="dialogVisible" title="申请导出" width="min(480px, 94vw)">
      <p class="hint">导出属于受控操作，个人账号需要提交申请并由社区管理员审批；审批通过后会给你一个 24 小时内有效的一次性下载链接。</p>
      <el-form label-position="top">
        <el-form-item label="数据类型" required>
          <el-select v-model="form.type" style="width:100%">
            <el-option label="老人健康档案" value="elders" />
            <el-option label="服务工单" value="orders" />
            <el-option label="紧急事件" value="events" />
          </el-select>
        </el-form-item>
        <el-form-item label="导出范围">
          <el-select v-model="form.community" clearable placeholder="默认当前授权社区" style="width:100%">
            <el-option v-for="c in store.communityOptions" :key="c.value" :label="c.label" :value="c.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="时间范围">
          <el-select v-model="form.days" style="width:100%">
            <el-option label="近 7 天" :value="7" />
            <el-option label="近 30 天" :value="30" />
            <el-option label="近 90 天" :value="90" />
          </el-select>
        </el-form-item>
        <el-form-item label="申请理由" required>
          <el-input v-model="form.reason" type="textarea" :rows="3" maxlength="200" show-word-limit placeholder="说明用途，例如：向社区报送季度健康档案统计" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">提交申请</el-button>
      </template>
    </el-dialog>
  </span>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { downloadExport, submitExportRequest, getExportCapabilities } from '@/api/modules/exportApi'
import { USE_MOCK } from '@/api/request'
import { useAppStore } from '@/stores/app'

const props = defineProps({
  type: { type: String, required: true },
  fields: { type: String, default: '' }
})

const store = useAppStore()
const dialogVisible = ref(false)
const loading = ref(false)
const submitting = ref(false)
const visible = ref(false)
const capabilities = ref({ types: [], maxRows: 5000, note: '' })
const form = reactive({ type: props.type, community: '', days: 30, reason: '' })

const typeLabel = computed(() => (capabilities.value.types || []).find((item) => item.type === props.type)?.label || props.type)
const scopeLabel = computed(() => (store.community === 'all' ? '全部社区' : store.communityName))
const days = computed(() => store.days)

/** 社区管理员可直接导出；个人账号走申请审批 */
const isAdmin = computed(() => store.authorization?.role === 'community_admin')

onMounted(async () => {
  // 静态演示没有后端，直接展示入口，点击时给出明确提示
  if (USE_MOCK) {
    visible.value = true
    return
  }
  try {
    capabilities.value = await getExportCapabilities()
  } catch (error) {
    capabilities.value = { types: [] }
    // 有响应说明是权限/令牌问题，静默隐藏即可；无响应说明后端未就绪，明确提示一次
    if (!error?.response) ElMessage.warning('导出服务暂不可用，请确认后端已启动后刷新页面')
  }
  // 无可用导出类型时不展示入口（静态演示或角色无导出权限）
  visible.value = (capabilities.value.types || []).length > 0
})

function onClick() {
  if (USE_MOCK) {
    ElMessage.info('静态演示模式：CSV 导出需要社区后端与数据库，当前仅展示界面')
    return
  }
  if (isAdmin.value) {
    doDownload()
    return
  }
  form.type = props.type
  form.community = ''
  form.reason = ''
  dialogVisible.value = true
}

async function doDownload() {
  loading.value = true
  try {
    const result = await downloadExport(props.type, { days: store.days })
    ElMessage.success(`已导出（${result.filename}）`)
  } catch (error) {
    // 有响应时拦截器已给出后端原因（权限不足 / 不支持的导出类型等），这里只兜底网络异常
    if (!error?.response) ElMessage.error('导出失败：无法连接后端服务，请稍后重试')
  } finally {
    loading.value = false
  }
}

async function submit() {
  if (form.reason.trim().length < 4) {
    ElMessage.warning('请填写申请理由（至少 4 个字）')
    return
  }
  submitting.value = true
  try {
    const result = await submitExportRequest({ ...form })
    ElMessage.success(result.message || '申请已提交')
    dialogVisible.value = false
  } catch (error) {
    if (!error?.response) ElMessage.error('提交失败：无法连接后端服务，请稍后重试')
  } finally {
    submitting.value = false
  }
}
</script>

<style lang="scss" scoped>
.export-wrap { display: inline-flex; }
.hint { margin: 0 0 12px; font-size: 12.5px; line-height: 1.7; color: $text-3; }
</style>
