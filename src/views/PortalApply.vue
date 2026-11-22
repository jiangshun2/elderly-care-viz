<template>
  <div class="page">
    <div class="apply-layout">
      <PanelBox title="养老机构入驻申请" sub="提交后由社区管理员审核，审核通过将向你的个人账号发放养老机构账号">
        <el-alert
          v-if="!isLoggedIn"
          title="提交入驻申请需要先登录个人账号"
          type="warning"
          :closable="false"
          show-icon
        >
          <el-button link type="primary" @click="router.push('/login')">去登录</el-button>
        </el-alert>

        <el-form label-position="top" class="apply-form" :disabled="!isLoggedIn">
          <div class="grid-2">
            <el-form-item label="机构名称" required>
              <el-input v-model="form.name" placeholder="例如：阳光社区颐养中心" maxlength="40" />
            </el-form-item>
            <el-form-item label="机构性质">
              <el-select v-model="form.type" style="width:100%">
                <el-option v-for="t in TYPES" :key="t" :label="t" :value="t" />
              </el-select>
            </el-form-item>
            <el-form-item label="机构类别">
              <el-select v-model="form.category" style="width:100%">
                <el-option v-for="c in CATEGORIES" :key="c" :label="c" :value="c" />
              </el-select>
            </el-form-item>
            <el-form-item label="所在城市" required>
              <el-input v-model="form.city" placeholder="例如：杭州市" maxlength="20" />
            </el-form-item>
            <el-form-item label="所在区县" required>
              <el-input v-model="form.district" placeholder="例如：西湖区" maxlength="20" />
            </el-form-item>
            <el-form-item label="详细地址" required>
              <el-input v-model="form.address" placeholder="街道、门牌号" maxlength="60" />
            </el-form-item>
            <el-form-item label="床位数">
              <el-input-number v-model="form.beds" :min="0" :max="2000" style="width:100%" />
            </el-form-item>
            <el-form-item label="月费（元）">
              <el-input-number v-model="form.priceMonth" :min="0" :max="100000" :step="100" style="width:100%" />
            </el-form-item>
            <el-form-item label="联系人" required>
              <el-input v-model="form.contactName" maxlength="20" />
            </el-form-item>
            <el-form-item label="联系电话" required>
              <el-input v-model="form.contactPhone" maxlength="20" />
            </el-form-item>
          </div>

          <el-form-item label="特色标签">
            <el-select v-model="form.tags" multiple filterable allow-create default-first-option placeholder="如：医养结合、连锁品牌" style="width:100%">
              <el-option v-for="t in TAG_OPTIONS" :key="t" :label="t" :value="t" />
            </el-select>
          </el-form-item>
          <el-form-item label="设施与服务">
            <el-input v-model="form.facilities" placeholder="如：护理床位、康复训练室、营养餐" maxlength="120" />
          </el-form-item>
          <el-form-item label="机构简介">
            <el-input v-model="form.intro" type="textarea" :rows="4" maxlength="300" show-word-limit placeholder="介绍服务理念、护理团队与照护能力" />
          </el-form-item>

          <el-button type="primary" :loading="submitting" :disabled="!isLoggedIn" @click="submit">提交入驻申请</el-button>
        </el-form>
      </PanelBox>

      <PanelBox title="入驻流程" sub="提交 → 审核 → 开通账号">
        <ol class="steps">
          <li v-for="(step, index) in steps" :key="step.title" class="steps__item">
            <span class="steps__index">{{ index + 1 }}</span>
            <div>
              <strong>{{ step.title }}</strong>
              <p>{{ step.desc }}</p>
            </div>
          </li>
        </ol>
        <EmptyArt :webp="adminAuditWebp" :png="adminAuditPng" description="机构主页的资料维护在审核通过后开放" :size="120" />
      </PanelBox>
    </div>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import PanelBox from '@/components/PanelBox.vue'
import EmptyArt from '@/components/EmptyArt.vue'
import { applyInstitution } from '@/api/modules/portal'
import { useAppStore } from '@/stores/app'
import adminAuditWebp from '@/assets/illustrations/admin-audit.webp'
import adminAuditPng from '@/assets/illustrations/admin-audit.png'

const router = useRouter()
const store = useAppStore()
const isLoggedIn = computed(() => !!store.authorization?.role)
const submitting = ref(false)

const TYPES = ['民办', '民办非', '公办民营']
const CATEGORIES = ['老年公寓', '社区照料中心', '综合性养老机构', '护理院']
const TAG_OPTIONS = ['高端养老院', '医养结合', '失能老人护理', '医保定点', '连锁品牌', '可试住体验', '候鸟旅居']

const steps = [
  { title: '提交入驻申请', desc: '填写机构基本信息、规模、床位与联系人，由个人账号提交。' },
  { title: '社区管理员审核', desc: '社区管理员在「社区管理 · 入驻审核」中核验资料，可通过或驳回并说明原因。' },
  { title: '发放养老机构账号', desc: '审核通过后，系统自动向你的个人账号发放养老机构身份，可维护机构主页资料。' }
]

const form = reactive({
  name: '', type: '民办', category: '综合性养老机构', city: '', district: '', address: '',
  beds: 50, priceMonth: 3000, tags: [], facilities: '', intro: '', contactName: '', contactPhone: ''
})

async function submit() {
  if (!form.name || !form.city || !form.district || !form.address || !form.contactName || !form.contactPhone) {
    ElMessage.warning('请先填写机构名称、城市区县、详细地址与联系方式')
    return
  }
  submitting.value = true
  try {
    const result = await applyInstitution({ ...form, tags: (form.tags || []).join(',') })
    ElMessage.success(result.message || '申请已提交')
    form.name = ''; form.address = ''; form.intro = ''
  } catch (error) {
    if (!error?.response) ElMessage.error('提交失败，请重试')
  } finally {
    submitting.value = false
  }
}
</script>

<style lang="scss" scoped>
.apply-layout { display: grid; grid-template-columns: minmax(0, 1.6fr) minmax(0, 1fr); gap: 14px; align-items: start; }
.grid-2 { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 0 14px; }
.apply-form { margin-top: 14px; }

.steps { margin: 0; padding: 0; list-style: none; display: grid; gap: 14px; }
.steps__item { display: flex; gap: 10px; }
.steps__index { flex: none; width: 22px; height: 22px; border-radius: 50%; background: $primary; color: #fff; font-size: 12px; line-height: 22px; text-align: center; }
.steps__item strong { font-size: 13px; color: $text-1; }
.steps__item p { margin: 4px 0 0; font-size: 12px; line-height: 1.6; color: $text-3; }

@media (max-width: 980px) {
  .apply-layout { grid-template-columns: minmax(0, 1fr); }
  .grid-2 { grid-template-columns: minmax(0, 1fr); }
}
</style>
