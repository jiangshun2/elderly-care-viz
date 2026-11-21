<template>
  <div class="page">
    <PanelBox title="系统管理" sub="审计留痕与账号治理">
      <template #extra>
        <el-button size="small" @click="refreshAll">刷新</el-button>
      </template>
      <el-tabs v-model="tab">
        <el-tab-pane label="审计日志" name="audit">
          <div class="filters">
            <el-select v-model="filters.action" size="small" placeholder="全部动作" clearable style="width: 150px" @change="loadAudit">
              <el-option v-for="item in ACTIONS" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
            <el-input v-model="filters.keyword" size="small" placeholder="账号或说明" clearable style="width: 180px" @keyup.enter="loadAudit" />
            <el-select v-model="filters.days" size="small" style="width: 120px" @change="loadAudit">
              <el-option label="近 1 天" :value="1" />
              <el-option label="近 7 天" :value="7" />
              <el-option label="近 30 天" :value="30" />
            </el-select>
            <el-button size="small" type="primary" @click="loadAudit">查询</el-button>
            <span class="filters__hint">审计日志只追加不修改，包含登录、敏感明细查看、导出、升级与账号操作。</span>
          </div>
          <el-table :data="auditRows" size="small" height="480" v-loading="auditLoading">
            <el-table-column prop="time" label="时间" width="164" />
            <el-table-column prop="username" label="账号" width="110" />
            <el-table-column label="岗位" width="120">
              <template #default="{ row }">{{ roleLabel(row.roleKey) }}</template>
            </el-table-column>
            <el-table-column label="动作" width="120">
              <template #default="{ row }">
                <span class="action-tag" :class="`action-tag--${row.action.toLowerCase()}`">{{ actionLabel(row.action) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="detail" label="说明" min-width="300" show-overflow-tooltip />
            <el-table-column prop="ip" label="来源 IP" width="130" />
          </el-table>
          <p class="foot">共 {{ auditRows.length }} 条（近 {{ filters.days }} 天）</p>
        </el-tab-pane>

        <el-tab-pane v-if="isPlatformAdmin" label="账号管理" name="users">
          <el-table :data="users" size="small" height="480" v-loading="userLoading">
            <el-table-column prop="username" label="账号" width="130" />
            <el-table-column prop="displayName" label="姓名" width="130" />
            <el-table-column label="岗位" width="150">
              <template #default="{ row }">{{ roleLabel(row.role) }}</template>
            </el-table-column>
            <el-table-column prop="communityScope" label="数据范围" width="130" />
            <el-table-column prop="createTime" label="创建时间" width="150" />
            <el-table-column label="状态" width="110">
              <template #default="{ row }">
                <el-switch :model-value="row.enabled" :disabled="row.username === currentUser" @change="(v) => toggleUser(row, v)" />
              </template>
            </el-table-column>
            <el-table-column label="操作" min-width="150">
              <template #default="{ row }">
                <el-button link type="primary" @click="openReset(row)">重置口令</el-button>
              </template>
            </el-table-column>
          </el-table>
          <p class="foot">停用会立即阻止该账号后续请求；重置口令只显示一次。</p>
        </el-tab-pane>
      </el-tabs>
    </PanelBox>

    <el-dialog v-model="resetVisible" title="重置口令" width="min(460px, 94vw)">
      <p class="reset-hint">请通过安全渠道转交，并提醒对方首次登录后修改。</p>
      <div class="reset-box">
        <span class="reset-box__label">账号</span>
        <strong>{{ resetResult.username }}</strong>
      </div>
      <div class="reset-box">
        <span class="reset-box__label">新口令</span>
        <code>{{ resetResult.password }}</code>
      </div>
      <template #footer>
        <el-button type="primary" @click="resetVisible = false">我已记录</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import PanelBox from '@/components/PanelBox.vue'
import { getAuditList } from '@/api/modules/audit'
import { getUsers, setUserEnabled, resetUserPassword } from '@/api/modules/admin'
import { ElMessage } from 'element-plus'

const ACTIONS = [
  { value: 'LOGIN', label: '登录' },
  { value: 'LOGIN_FAIL', label: '登录失败' },
  { value: 'LOGOUT', label: '退出' },
  { value: 'EXPORT', label: '导出' },
  { value: 'VIEW_DETAIL', label: '查看明细' },
  { value: 'ESCALATE', label: '升级' },
  { value: 'ADMIN', label: '账号操作' }
]
const ROLE_LABELS = {
  platform_admin: '平台运维管理员',
  institution_manager: '机构负责人',
  community_social_worker: '社区社工',
  health_followup: '健康随访',
  service_dispatcher: '服务调度',
  frontline_service: '一线服务',
  emergency_duty: '应急值班',
  data_analyst: '数据分析'
}

const tab = ref('audit')
const filters = reactive({ action: '', keyword: '', days: 7 })
const auditRows = ref([])
const auditLoading = ref(false)
const users = ref([])
const userLoading = ref(false)
const resetVisible = ref(false)
const resetResult = ref({ username: '', password: '' })

const profile = (() => {
  try { return JSON.parse(sessionStorage.getItem('AUTH_PROFILE') || 'null') } catch { return null }
})()
const currentUser = computed(() => profile?.username || '')
const isPlatformAdmin = computed(() => profile?.role === 'platform_admin')

const actionLabel = (value) => (ACTIONS.find((item) => item.value === value) || {}).label || value
const roleLabel = (value) => ROLE_LABELS[value] || value || '—'

async function loadAudit() {
  auditLoading.value = true
  try {
    const data = await getAuditList({ action: filters.action, keyword: filters.keyword, days: filters.days, size: 200 })
    auditRows.value = data.list || []
  } catch {
    auditRows.value = []
  } finally {
    auditLoading.value = false
  }
}

async function loadUsers() {
  if (!isPlatformAdmin.value) return
  userLoading.value = true
  try {
    const data = await getUsers()
    users.value = data.list || []
  } catch {
    users.value = []
  } finally {
    userLoading.value = false
  }
}

async function toggleUser(row, value) {
  try {
    await setUserEnabled(row.id, value)
    row.enabled = value
    ElMessage.success(value ? '账号已启用' : '账号已停用')
    loadAudit()
  } catch {
    /* 拦截器已提示 */
  }
}

async function openReset(row) {
  try {
    const data = await resetUserPassword(row.id)
    resetResult.value = { username: data.username, password: data.password }
    resetVisible.value = true
    loadAudit()
  } catch {
    /* 拦截器已提示 */
  }
}

function refreshAll() {
  loadAudit()
  loadUsers()
}

onMounted(() => {
  loadAudit()
  loadUsers()
})
</script>

<style lang="scss" scoped>
.filters {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}

.filters__hint {
  font-size: 12px;
  color: $text-3;
}

.foot {
  margin: 8px 0 0;
  font-size: 12px;
  color: $text-3;
}

.action-tag {
  display: inline-block;
  padding: 1px 7px;
  border-radius: 4px;
  font-size: 11.5px;
  background: rgba(58, 111, 240, .1);
  color: $primary;
}

.action-tag--login_fail,
.action-tag--export {
  background: rgba(229, 84, 75, .1);
  color: $red;
}

.action-tag--view_detail,
.action-tag--escalate {
  background: rgba(242, 166, 59, .14);
  color: #b7791f;
}

.reset-hint {
  margin: 0 0 12px;
  font-size: 12.5px;
  color: $text-3;
}

.reset-box {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 12px;
  margin-bottom: 8px;
  border: 1px solid $border;
  border-radius: 8px;
  background: $panel-sub;
  font-size: 13px;
}

.reset-box__label {
  flex: none;
  width: 48px;
  color: $text-3;
}

.reset-box code {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 14px;
  letter-spacing: .5px;
  color: $text-1;
}
</style>
