<template>
  <div class="page">
    <section class="my-hero">
      <div>
        <h1 class="my-hero__title">{{ profile?.displayName || '我的个人中心' }}</h1>
        <p class="my-hero__desc">
          账号类型：{{ profile?.roleLabel || '个人账号' }}
          <span v-if="profile?.institutionId"> · 已绑定养老机构</span>
        </p>
      </div>
      <div class="my-hero__stats">
        <div class="my-stat"><span>{{ applications.length }}</span><small>入驻申请</small></div>
        <div class="my-stat"><span>{{ purchases.total || 0 }}</span><small>我的订单</small></div>
        <div class="my-stat"><span>{{ consultations.length }}</span><small>我的咨询</small></div>
        <div class="my-stat"><span>{{ grantedModules.length }}</span><small>已授权模块</small></div>
      </div>
    </section>

    <PanelBox title="个人中心" sub="申请、订单、咨询与授权">
      <el-tabs v-model="tab">
        <el-tab-pane label="我的入驻申请" name="applications">
          <el-table :data="applications" size="small" height="360">
            <el-table-column prop="name" label="机构名称" min-width="180" />
            <el-table-column prop="city" label="城市" width="100" />
            <el-table-column prop="district" label="区县" width="100" />
            <el-table-column label="状态" width="120">
              <template #default="{ row }">
                <span class="status-tag" :class="`status-tag--${row.status}`">{{ statusLabel(row.status) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="reviewNote" label="审核意见" min-width="220" show-overflow-tooltip />
            <el-table-column prop="createdAt" label="提交时间" width="160" />
          </el-table>
          <EmptyArt v-if="!applications.length" :webp="adminAuditWebp" :png="adminAuditPng" description="还没有提交过入驻申请" />
        </el-tab-pane>

        <el-tab-pane label="我的订单" name="purchases">
          <el-table :data="purchases.list" size="small" height="360">
            <el-table-column prop="productName" label="商品" min-width="200" />
            <el-table-column prop="quantity" label="数量" width="80" />
            <el-table-column prop="amount" label="金额(元)" width="110" />
            <el-table-column prop="status" label="状态" width="100" />
            <el-table-column prop="createdAt" label="下单时间" width="160" />
          </el-table>
          <EmptyArt v-if="!purchases.list.length" :webp="homeServiceWebp" :png="homeServicePng" description="还没有订单，去看看养老保健品" />
        </el-tab-pane>

        <el-tab-pane label="我的咨询" name="consultations">
          <el-table :data="consultations" size="small" height="360">
            <el-table-column prop="topic" label="主题" width="120" />
            <el-table-column prop="content" label="咨询内容" min-width="260" show-overflow-tooltip />
            <el-table-column label="状态" width="110">
              <template #default="{ row }">
                <span class="status-tag" :class="`status-tag--${row.status}`">{{ row.status === 'answered' ? '已回复' : '待回复' }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="reply" label="回复" min-width="200" show-overflow-tooltip />
            <el-table-column prop="createdAt" label="提交时间" width="160" />
          </el-table>
          <EmptyArt v-if="!consultations.length" :webp="emergencyResponseWebp" :png="emergencyResponsePng" description="还没有提交过咨询" />
        </el-tab-pane>

        <el-tab-pane label="我的导出申请" name="exports">
          <el-table :data="exportRequests" size="small" height="340">
            <el-table-column label="类型" width="130">
              <template #default="{ row }">{{ exportTypeLabel(row.type) }}</template>
            </el-table-column>
            <el-table-column prop="reason" label="申请理由" min-width="200" show-overflow-tooltip />
            <el-table-column label="状态" width="110">
              <template #default="{ row }">
                <span class="status-tag" :class="`status-tag--${row.status}`">{{ exportStatus(row.status) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="reviewNote" label="审核意见" min-width="180" show-overflow-tooltip />
            <el-table-column prop="createdAt" label="提交时间" width="160" />
            <el-table-column label="操作" width="110" fixed="right">
              <template #default="{ row }">
                <el-button v-if="row.downloadable" link type="primary" @click="downloadApproved(row)">下载</el-button>
                <span v-else class="muted">—</span>
              </template>
            </el-table-column>
          </el-table>
          <EmptyArt v-if="!exportRequests.length" :webp="adminAuditWebp" :png="adminAuditPng" description="还没有导出申请" />
        </el-tab-pane>

        <el-tab-pane label="我的权限" name="permissions">
          <p class="hint">社区管理员为你开放的社区工作台模块，未授权的模块不会出现在导航与接口中。</p>
          <div class="perm-grid">
            <div v-for="item in moduleOptions" :key="item.value" class="perm-item" :class="{ 'is-on': grantedModules.includes(item.value) }">
              <AppIcon :name="item.icon" :size="18" />
              <span>{{ item.label }}</span>
            </div>
          </div>
        </el-tab-pane>

        <el-tab-pane v-if="profile?.institutionId" label="机构资料" name="institution">
          <el-form label-position="top" class="inst-form">
            <div class="grid-2">
              <el-form-item label="机构名称"><el-input v-model="instForm.name" /></el-form-item>
              <el-form-item label="月费（元）"><el-input-number v-model="instForm.priceMonth" :min="0" style="width:100%" /></el-form-item>
              <el-form-item label="床位数"><el-input-number v-model="instForm.beds" :min="0" style="width:100%" /></el-form-item>
              <el-form-item label="联系电话"><el-input v-model="instForm.contactPhone" /></el-form-item>
            </div>
            <el-form-item label="特色标签"><el-input v-model="instForm.tags" /></el-form-item>
            <el-form-item label="设施与服务"><el-input v-model="instForm.facilities" /></el-form-item>
            <el-form-item label="机构简介"><el-input v-model="instForm.intro" type="textarea" :rows="3" /></el-form-item>
            <el-button type="primary" :loading="saving" @click="saveInstitution">保存机构资料</el-button>
          </el-form>
        </el-tab-pane>
      </el-tabs>
    </PanelBox>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import PanelBox from '@/components/PanelBox.vue'
import EmptyArt from '@/components/EmptyArt.vue'
import AppIcon from '@/components/AppIcon.vue'
import { getMyInstitutions, getMyPurchases, getMyConsultations, getInstitutionProfile, updateInstitutionProfile } from '@/api/modules/my'
import { getExportRequests, downloadApprovedExport } from '@/api/modules/exportApi'
import { useAppStore } from '@/stores/app'
import adminAuditWebp from '@/assets/illustrations/admin-audit.webp'
import adminAuditPng from '@/assets/illustrations/admin-audit.png'
import homeServiceWebp from '@/assets/illustrations/home-service.webp'
import homeServicePng from '@/assets/illustrations/home-service.png'
import emergencyResponseWebp from '@/assets/illustrations/emergency-response.webp'
import emergencyResponsePng from '@/assets/illustrations/emergency-response.png'

const store = useAppStore()
const tab = ref('applications')
const profile = computed(() => store.authorization)
const grantedModules = computed(() => profile.value?.modules || [])

const moduleOptions = [
  { value: 'overview', label: '数据驾驶舱', icon: 'dashboard' },
  { value: 'health', label: '健康指标分析', icon: 'health' },
  { value: 'service', label: '服务需求分析', icon: 'service' },
  { value: 'emergency', label: '紧急事件监测', icon: 'emergency' },
  { value: 'staff', label: '人员分布与响应', icon: 'staff' },
  { value: 'elder', label: '老人健康档案', icon: 'archive' }
]

const applications = ref([])
const exportRequests = ref([])
const purchases = ref({ total: 0, list: [] })
const consultations = ref([])
const instForm = reactive({ name: '', beds: 0, priceMonth: 0, tags: '', facilities: '', intro: '', contactPhone: '' })
const saving = ref(false)

const statusLabel = (status) => ({ pending: '待审核', approved: '已通过', rejected: '已驳回' }[status] || status)
const exportStatus = (status) => ({ pending: '待审批', approved: '已通过', rejected: '已驳回', expired: '已过期' }[status] || status)
const exportTypeLabel = (type) => ({ elders: '老人健康档案', orders: '服务工单', events: '紧急事件' }[type] || type)

async function downloadApproved(row) {
  try {
    const result = await downloadApprovedExport(row.token)
    ElMessage.success(`已下载（${result.filename}）`)
    loadAll()
  } catch (error) {
    if (!error?.response) ElMessage.error('下载失败，请重新申请')
  }
}

async function loadAll() {
  try {
    const [inst, pur, cons, exp] = await Promise.all([getMyInstitutions(), getMyPurchases(), getMyConsultations(), getExportRequests()])
    applications.value = inst?.list || []
    purchases.value = pur || { total: 0, list: [] }
    consultations.value = cons?.list || []
    exportRequests.value = exp?.list || []
  } catch {
    applications.value = []
  }
}

async function loadInstitution() {
  if (!profile.value?.institutionId) return
  try {
    const data = await getInstitutionProfile()
    Object.assign(instForm, {
      name: data.name, beds: data.beds, priceMonth: data.priceMonth, tags: data.tags,
      facilities: data.facilities, intro: data.intro, contactPhone: data.contactPhone
    })
  } catch {
    /* 未开通机构身份时忽略 */
  }
}

async function saveInstitution() {
  saving.value = true
  try {
    await updateInstitutionProfile({ ...instForm })
    ElMessage.success('机构资料已保存')
  } catch (error) {
    if (!error?.response) ElMessage.error('保存失败，请重试')
  } finally {
    saving.value = false
  }
}

onMounted(() => {
  loadAll()
  loadInstitution()
})
</script>

<style lang="scss" scoped>
.my-hero {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  margin-bottom: 14px;
  padding: 18px 22px;
  border: 1px solid $border;
  border-radius: $radius;
  background: linear-gradient(120deg, rgba(58, 111, 240, .07), rgba(18, 176, 164, .07)), $panel;
}

.my-hero__title { margin: 0; font-size: 20px; color: $text-1; }
.my-hero__desc { margin: 6px 0 0; font-size: 12.5px; color: $text-3; }
.my-hero__stats { display: flex; gap: 12px; }
.my-stat { display: flex; flex-direction: column; align-items: center; gap: 2px; padding: 8px 14px; border-radius: 10px; background: $panel-sub; }
.my-stat span { font-size: 18px; font-weight: 700; color: $text-1; }
.my-stat small { font-size: 11px; color: $text-3; }

.hint { margin: 0 0 12px; font-size: 12.5px; color: $text-3; }

.perm-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(160px, 1fr)); gap: 10px; }
.perm-item { display: flex; align-items: center; gap: 8px; padding: 10px 12px; border: 1px solid $border; border-radius: 8px; color: $text-3; font-size: 12.5px; background: $panel-sub; }
.perm-item.is-on { border-color: rgba(18, 176, 164, .4); color: $teal; background: rgba(18, 176, 164, .08); }

.status-tag { display: inline-block; padding: 1px 8px; border-radius: 4px; font-size: 11.5px; background: rgba(242, 166, 59, .14); color: #b7791f; }
.status-tag--approved { background: rgba(40, 168, 107, .12); color: #1d8b55; }
.status-tag--rejected { background: rgba(229, 84, 75, .12); color: #d1402f; }

.grid-2 { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 0 14px; }
.inst-form { max-width: 780px; }

@media (max-width: 860px) {
  .my-hero { flex-direction: column; align-items: flex-start; }
  .grid-2 { grid-template-columns: minmax(0, 1fr); }
}
</style>
