<template>
  <div class="page">
    <PanelBox title="社区管理" sub="入驻审核、账号治理与审计留痕">
      <el-tabs v-model="tab">
        <!-- 入驻审核 -->
        <el-tab-pane label="入驻审核" name="applications">
          <template #extra>
            <el-radio-group v-model="appFilter" size="small" @change="loadApplications">
              <el-radio-button label="">全部</el-radio-button>
              <el-radio-button label="pending">待审核</el-radio-button>
              <el-radio-button label="approved">已通过</el-radio-button>
              <el-radio-button label="rejected">已驳回</el-radio-button>
            </el-radio-group>
          </template>
          <el-table :data="applications" size="small" height="420" v-loading="appLoading">
            <el-table-column prop="name" label="机构名称" min-width="160" />
            <el-table-column prop="applicantName" label="申请人" width="120" />
            <el-table-column label="城市/区县" width="140">
              <template #default="{ row }">{{ row.city }} · {{ row.district }}</template>
            </el-table-column>
            <el-table-column prop="beds" label="床位" width="70" />
            <el-table-column prop="priceMonth" label="月费" width="90" />
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <span class="status-tag" :class="`status-tag--${row.status}`">{{ appStatus(row.status) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="createdAt" label="提交时间" width="150" />
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="{ row }">
                <template v-if="row.status === 'pending'">
                  <el-button link type="primary" @click="openReview(row, 'approved')">通过</el-button>
                  <el-button link type="danger" @click="openReview(row, 'rejected')">驳回</el-button>
                </template>
                <span v-else class="muted">{{ row.reviewNote || '已处理' }}</span>
              </template>
            </el-table-column>
          </el-table>
          <EmptyArt v-if="!applications.length" :webp="adminAuditWebp" :png="adminAuditPng" description="暂无入驻申请" />
        </el-tab-pane>

        <!-- 账号与权限 -->
        <el-tab-pane label="账号与权限" name="accounts">
          <el-table :data="accounts" size="small" height="420" v-loading="accountLoading">
            <el-table-column prop="username" label="账号" width="130" />
            <el-table-column prop="displayName" label="名称" width="120" />
            <el-table-column label="类型" width="130">
              <template #default="{ row }">{{ roleLabel(row) }}</template>
            </el-table-column>
            <el-table-column label="授权模块" min-width="260">
              <template #default="{ row }">
                <el-select
                  v-if="row.role === 'personal'"
                  :model-value="row.modules || []"
                  multiple
                  collapse-tags
                  collapse-tags-tooltip
                  placeholder="分配社区工作台模块"
                  style="width:100%"
                  @change="(value) => grant(row, value)"
                >
                  <el-option v-for="item in assignable" :key="item.value" :label="item.label" :value="item.value" />
                </el-select>
                <span v-else class="muted">—</span>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="90">
              <template #default="{ row }">
                <el-switch :model-value="row.enabled" :disabled="row.username === currentUser" @change="(v) => toggle(row, v)" />
              </template>
            </el-table-column>
            <el-table-column label="操作" width="120" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="resetPassword(row)">重置口令</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <!-- 导出审批 -->
        <el-tab-pane label="导出审批" name="exports">
          <template #extra>
            <el-radio-group v-model="exportFilter" size="small" @change="loadExportRequests">
              <el-radio-button label="">全部</el-radio-button>
              <el-radio-button label="pending">待审批</el-radio-button>
              <el-radio-button label="approved">已通过</el-radio-button>
              <el-radio-button label="rejected">已驳回</el-radio-button>
            </el-radio-group>
          </template>
          <el-table :data="exportRequests" size="small" height="420" v-loading="exportLoading">
            <el-table-column prop="requesterName" label="申请人" width="130" />
            <el-table-column label="类型" width="130">
              <template #default="{ row }">{{ exportTypeLabel(row.type) }}</template>
            </el-table-column>
            <el-table-column prop="reason" label="申请理由" min-width="200" show-overflow-tooltip />
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <span class="status-tag" :class="`status-tag--${row.status}`">{{ exportStatus(row.status) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="rowsCount" label="行数" width="80" />
            <el-table-column prop="createdAt" label="提交时间" width="150" />
            <el-table-column label="操作" width="140" fixed="right">
              <template #default="{ row }">
                <template v-if="row.status === 'pending'">
                  <el-button link type="primary" @click="openExportReview(row, 'approved')">通过</el-button>
                  <el-button link type="danger" @click="openExportReview(row, 'rejected')">驳回</el-button>
                </template>
                <span v-else class="muted">{{ row.reviewNote || '已处理' }}</span>
              </template>
            </el-table-column>
          </el-table>
          <EmptyArt v-if="!exportRequests.length" :webp="adminAuditWebp" :png="adminAuditPng" description="暂无导出申请" />
        </el-tab-pane>

        <!-- 字段级权限 -->
        <el-tab-pane label="字段策略" name="policies">
          <p class="hint">按角色配置每个资源下可见的字段；接口返回前统一裁剪，未列出的字段不会下发到前端。</p>
          <div v-for="row in policyRows" :key="row.role + row.resource" class="policy-block">
            <div class="policy-block__head">
              <strong>{{ row.roleLabel }} · {{ row.resourceLabel }}</strong>
              <el-button size="small" type="primary" plain @click="savePolicy(row)">保存</el-button>
            </div>
            <el-checkbox-group v-model="row.allowed" class="policy-block__fields">
              <el-checkbox v-for="field in row.fields" :key="field.key" :value="field.key" :label="field.label" />
            </el-checkbox-group>
          </div>
        </el-tab-pane>

        <!-- 审计日志 -->
        <el-tab-pane label="审计日志" name="audit">
          <div class="filters">
            <el-select v-model="auditFilters.action" size="small" placeholder="全部动作" clearable style="width: 150px" @change="loadAudit">
              <el-option v-for="item in ACTIONS" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
            <el-input v-model="auditFilters.keyword" size="small" placeholder="账号或说明" clearable style="width: 180px" @keyup.enter="loadAudit" />
            <el-select v-model="auditFilters.days" size="small" style="width: 120px" @change="loadAudit">
              <el-option label="近 1 天" :value="1" />
              <el-option label="近 7 天" :value="7" />
              <el-option label="近 30 天" :value="30" />
            </el-select>
            <el-button size="small" type="primary" @click="loadAudit">查询</el-button>
          </div>
          <el-table :data="auditRows" size="small" height="420" v-loading="auditLoading">
            <el-table-column prop="time" label="时间" width="164" />
            <el-table-column prop="username" label="账号" width="110" />
            <el-table-column label="岗位" width="120">
              <template #default="{ row }">{{ ROLE_LABELS[row.roleKey] || row.roleKey || '—' }}</template>
            </el-table-column>
            <el-table-column label="动作" width="120">
              <template #default="{ row }">
                <span class="action-tag" :class="`action-tag--${row.action.toLowerCase()}`">{{ actionLabel(row.action) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="detail" label="说明" min-width="300" show-overflow-tooltip />
            <el-table-column prop="ip" label="来源 IP" width="130" />
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </PanelBox>

    <el-dialog v-model="reviewVisible" :title="reviewAction === 'approved' ? '通过入驻申请' : '驳回入驻申请'" width="min(480px, 94vw)">
      <p class="review-target">{{ reviewTarget?.name }} · 申请人 {{ reviewTarget?.applicantName || '—' }}</p>
      <el-form label-position="top">
        <el-form-item label="审核意见">
          <el-input v-model="reviewNote" type="textarea" :rows="3" maxlength="200" show-word-limit
            :placeholder="reviewAction === 'approved' ? '可填写审核备注' : '请说明驳回原因（会同步给申请人）'" />
        </el-form-item>
      </el-form>
      <el-alert v-if="reviewAction === 'approved'" title="通过后会自动向申请人的个人账号发放养老机构账号。" type="info" :closable="false" show-icon />
      <template #footer>
        <el-button @click="reviewVisible = false">取消</el-button>
        <el-button :type="reviewAction === 'approved' ? 'primary' : 'danger'" :loading="reviewing" @click="submitReview">确认</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="exportReviewVisible" :title="exportReviewAction === 'approved' ? '通过导出申请' : '驳回导出申请'" width="min(480px, 94vw)">
      <p class="review-target">{{ exportReviewTarget?.requesterName }} · {{ exportTypeLabel(exportReviewTarget?.type) }}</p>
      <el-form label-position="top">
        <el-form-item label="审核意见">
          <el-input v-model="exportReviewNote" type="textarea" :rows="3" maxlength="200" show-word-limit
            :placeholder="exportReviewAction === 'approved' ? '可填写审核备注' : '请说明驳回原因（会同步给申请人）'" />
        </el-form-item>
      </el-form>
      <el-alert v-if="exportReviewAction === 'approved'" title="通过后会生成 CSV 并给申请人一个 24 小时内有效的一次性下载链接。" type="info" :closable="false" show-icon />
      <template #footer>
        <el-button @click="exportReviewVisible = false">取消</el-button>
        <el-button :type="exportReviewAction === 'approved' ? 'primary' : 'danger'" @click="submitExportReview">确认</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="exportReviewVisible" :title="exportReviewAction === 'approved' ? '通过导出申请' : '驳回导出申请'" width="min(480px, 94vw)">
      <p class="review-target">{{ exportReviewTarget?.requesterName }} · {{ exportTypeLabel(exportReviewTarget?.type) }}</p>
      <el-form label-position="top">
        <el-form-item label="审核意见">
          <el-input v-model="exportReviewNote" type="textarea" :rows="3" maxlength="200" show-word-limit
            :placeholder="exportReviewAction === 'approved' ? '可填写审核备注' : '请说明驳回原因（会同步给申请人）'" />
        </el-form-item>
      </el-form>
      <el-alert v-if="exportReviewAction === 'approved'" title="通过后会生成 CSV 并给申请人一个 24 小时内有效的一次性下载链接。" type="info" :closable="false" show-icon />
      <template #footer>
        <el-button @click="exportReviewVisible = false">取消</el-button>
        <el-button :type="exportReviewAction === 'approved' ? 'primary' : 'danger'" @click="submitExportReview">确认</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="resetVisible" title="重置口令" width="min(460px, 94vw)">
      <p class="reset-hint">口令只显示这一次，请通过安全渠道转交并提醒对方首次登录后修改。</p>
      <div class="reset-box"><span>账号</span><strong>{{ resetResult.username }}</strong></div>
      <div class="reset-box"><span>新口令</span><code>{{ resetResult.password }}</code></div>
      <template #footer>
        <el-button type="primary" @click="resetVisible = false">我已记录</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import PanelBox from '@/components/PanelBox.vue'
import EmptyArt from '@/components/EmptyArt.vue'
import { getAuditList } from '@/api/modules/audit'
import { getAccounts, setAccountEnabled, resetAccountPassword, grantAccountModules, getApplications, reviewApplication, getFieldPolicies, updateFieldPolicy } from '@/api/modules/admin'
import { getExportRequests, reviewExportRequest } from '@/api/modules/exportApi'
import adminAuditWebp from '@/assets/illustrations/admin-audit.webp'
import adminAuditPng from '@/assets/illustrations/admin-audit.png'

const ACTIONS = [
  { value: 'LOGIN', label: '登录' },
  { value: 'LOGIN_FAIL', label: '登录失败' },
  { value: 'LOGOUT', label: '退出' },
  { value: 'EXPORT', label: '导出' },
  { value: 'VIEW_DETAIL', label: '查看明细' },
  { value: 'ESCALATE', label: '升级' },
  { value: 'ADMIN', label: '账号操作' }
]
const ROLE_LABELS = { community_admin: '社区管理员', personal: '个人账号' }

const tab = ref('applications')
const accounts = ref([])
const assignable = ref([])
const applications = ref([])
const appFilter = ref('')
const appLoading = ref(false)
const accountLoading = ref(false)
const auditRows = ref([])
const auditLoading = ref(false)
const auditFilters = reactive({ action: '', keyword: '', days: 7 })

const exportRequests = ref([])
const exportFilter = ref('')
const exportLoading = ref(false)
const policyRows = ref([])
const exportReviewVisible = ref(false)
const exportReviewTarget = ref(null)
const exportReviewAction = ref('approved')
const exportReviewNote = ref('')


const reviewVisible = ref(false)
const reviewTarget = ref(null)
const reviewAction = ref('approved')
const reviewNote = ref('')
const reviewing = ref(false)

const resetVisible = ref(false)
const resetResult = ref({ username: '', password: '' })

const profile = (() => {
  try { return JSON.parse(sessionStorage.getItem('AUTH_PROFILE') || 'null') } catch { return null }
})()
const currentUser = computed(() => profile?.username || '')

const appStatus = (status) => ({ pending: '待审核', approved: '已通过', rejected: '已驳回' }[status] || status)
const actionLabel = (value) => (ACTIONS.find((item) => item.value === value) || {}).label || value
const roleLabel = (row) => (row.role === 'community_admin' ? '社区管理员' : row.institutionId ? '养老机构账号' : '个人账号')

async function loadAccounts() {
  accountLoading.value = true
  try {
    const data = await getAccounts()
    accounts.value = data?.list || []
    assignable.value = data?.assignable || []
  } finally {
    accountLoading.value = false
  }
}

async function loadApplications() {
  appLoading.value = true
  try {
    const data = await getApplications({ status: appFilter.value || undefined })
    applications.value = data?.list || []
  } finally {
    appLoading.value = false
  }
}

async function loadAudit() {
  auditLoading.value = true
  try {
    const data = await getAuditList({ action: auditFilters.action, keyword: auditFilters.keyword, days: auditFilters.days, size: 200 })
    auditRows.value = data?.list || []
  } finally {
    auditLoading.value = false
  }
}

const exportTypeLabel = (type) => ({ elders: '老人健康档案', orders: '服务工单', events: '紧急事件' }[type] || type)
const exportStatus = (status) => ({ pending: '待审批', approved: '已通过', rejected: '已驳回', expired: '已过期' }[status] || status)

async function loadExportRequests() {
  exportLoading.value = true
  try {
    const data = await getExportRequests({ status: exportFilter.value || undefined })
    exportRequests.value = data?.list || []
  } finally {
    exportLoading.value = false
  }
}

function openExportReview(row, action) {
  exportReviewTarget.value = row
  exportReviewAction.value = action
  exportReviewNote.value = ''
  exportReviewVisible.value = true
}

async function submitExportReview() {
  if (exportReviewAction.value === 'rejected' && exportReviewNote.value.trim().length < 4) {
    ElMessage.warning('驳回时请填写原因（至少 4 个字）')
    return
  }
  try {
    const result = await reviewExportRequest(exportReviewTarget.value.id, exportReviewAction.value, exportReviewNote.value)
    ElMessage.success(result.message || '已处理')
    exportReviewVisible.value = false
    loadExportRequests()
    loadAudit()
  } catch (error) {
    if (!error?.response) ElMessage.error('操作失败，请重试')
  }
}

async function loadPolicies() {
  try {
    const data = await getFieldPolicies()
    policyRows.value = (data?.rows || []).map((row) => ({ ...row, allowed: [...(row.allowed || [])] }))
  } catch {
    policyRows.value = []
  }
}

async function savePolicy(row) {
  try {
    await updateFieldPolicy(row.role, row.resource, row.allowed)
    ElMessage.success('字段策略已保存')
    loadAudit()
  } catch (error) {
    if (!error?.response) ElMessage.error('保存失败，请重试')
  }
}


async function toggle(row, value) {
  try {
    await setAccountEnabled(row.id, value)
    row.enabled = value
    ElMessage.success(value ? '账号已启用' : '账号已停用')
    loadAudit()
  } catch {
    /* 拦截器已提示 */
  }
}

async function grant(row, modules) {
  try {
    await grantAccountModules(row.id, modules)
    row.modules = modules
    ElMessage.success('权限已更新')
    loadAudit()
  } catch {
    loadAccounts()
  }
}

async function resetPassword(row) {
  try {
    const data = await resetAccountPassword(row.id)
    resetResult.value = { username: data.username, password: data.password }
    resetVisible.value = true
    loadAudit()
  } catch {
    /* 拦截器已提示 */
  }
}

function openReview(row, action) {
  reviewTarget.value = row
  reviewAction.value = action
  reviewNote.value = ''
  reviewVisible.value = true
}

async function submitReview() {
  if (reviewAction.value === 'rejected' && reviewNote.value.trim().length < 4) {
    ElMessage.warning('驳回时请填写原因（至少 4 个字）')
    return
  }
  reviewing.value = true
  try {
    const result = await reviewApplication(reviewTarget.value.id, reviewAction.value, reviewNote.value)
    ElMessage.success(result.message || '已处理')
    reviewVisible.value = false
    loadApplications()
    loadAudit()
  } catch (error) {
    if (!error?.response) ElMessage.error('操作失败，请重试')
  } finally {
    reviewing.value = false
  }
}

onMounted(() => {
  loadApplications()
  loadAccounts()
  loadAudit()
  loadExportRequests()
  loadPolicies()
})
</script>

<style lang="scss" scoped>
.filters { display: flex; flex-wrap: wrap; align-items: center; gap: 10px; margin-bottom: 10px; }

.status-tag { display: inline-block; padding: 1px 8px; border-radius: 4px; font-size: 11.5px; background: rgba(242, 166, 59, .14); color: #b7791f; }
.status-tag--approved { background: rgba(40, 168, 107, .12); color: #1d8b55; }
.status-tag--rejected { background: rgba(229, 84, 75, .12); color: #d1402f; }

.action-tag { display: inline-block; padding: 1px 7px; border-radius: 4px; font-size: 11.5px; background: rgba(58, 111, 240, .1); color: $primary; }
.action-tag--login_fail, .action-tag--export { background: rgba(229, 84, 75, .1); color: $red; }
.action-tag--view_detail, .action-tag--escalate { background: rgba(242, 166, 59, .14); color: #b7791f; }

.muted { color: $text-3; font-size: 12px; }
.hint { margin: 0 0 12px; font-size: 12.5px; color: $text-3; }

.policy-block {
  margin-bottom: 14px;
  padding: 12px 14px;
  border: 1px solid $border;
  border-radius: 10px;
  background: $panel-sub;
}

.policy-block__head { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-bottom: 8px; font-size: 13px; color: $text-1; }
.policy-block__fields { display: flex; flex-wrap: wrap; gap: 6px 18px; }
.hint { margin: 0 0 12px; font-size: 12.5px; color: $text-3; }

.policy-block {
  margin-bottom: 14px;
  padding: 12px 14px;
  border: 1px solid $border;
  border-radius: 10px;
  background: $panel-sub;
}

.policy-block__head { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-bottom: 8px; font-size: 13px; color: $text-1; }
.policy-block__fields { display: flex; flex-wrap: wrap; gap: 6px 18px; }
.review-target { margin: 0 0 12px; font-size: 13px; color: $text-1; }
.reset-hint { margin: 0 0 12px; font-size: 12.5px; color: $text-3; }
.reset-box { display: flex; align-items: center; gap: 12px; padding: 10px 12px; margin-bottom: 8px; border: 1px solid $border; border-radius: 8px; background: $panel-sub; font-size: 13px; color: $text-2; }
.reset-box code { font-family: ui-monospace, SFMono-Regular, Menlo, monospace; font-size: 14px; color: $text-1; }
</style>
