<template>
  <main class="role-login">
    <div class="role-login__shell">
      <section class="role-login__intro">
        <router-link class="role-login__brand" to="/demo"><span class="role-login__mark"><AppIcon name="heart" :size="20" /></span><span><strong>社区养老服务</strong><small>WEB EXPERIENCE</small></span></router-link>
        <p class="role-login__eyebrow">COMMUNITY ELDERCARE / ROLE LOGIN</p>
        <h1>登录你的照护工作台</h1>
        <p>同一个系统入口，根据你的身份进入对应端。数据访问范围由角色和授权关系共同决定。</p>
        <div class="role-login__flow"><span><b>01</b>选择角色</span><i></i><span><b>02</b>完成登录</span><i></i><span><b>03</b>进入工作台</span></div>
      </section>

      <section class="role-login__card" aria-labelledby="role-login-title">
        <div class="role-login__card-head"><span class="role-login__kicker">统一身份入口</span><h2 id="role-login-title">请选择登录角色</h2><p>演示环境可直接使用预填账号体验。</p></div>
        <div class="role-options" role="radiogroup" aria-label="选择登录角色">
          <button v-for="role in roles" :key="role.key" type="button" class="role-option" :class="{ 'is-active': selectedRole === role.key }" :aria-pressed="selectedRole === role.key" @click="selectRole(role.key)"><span class="role-option__icon"><AppIcon :name="role.icon" :size="17" /></span><span><strong>{{ role.label }}</strong><small>{{ role.detail }}</small></span><i v-if="selectedRole === role.key">✓</i></button>
        </div>
        <form class="role-form" @submit.prevent="submit">
          <label><span>账号</span><input v-model="form.username" autocomplete="username" placeholder="请输入账号" /></label>
          <label><span>密码</span><input v-model="form.password" type="password" autocomplete="current-password" placeholder="请输入密码" /></label>
          <p v-if="error" class="role-form__error" role="alert">{{ error }}</p>
          <button class="role-form__submit" type="submit" :disabled="loading">{{ loading ? '正在进入…' : '登录并进入' + currentRole.label }} <span>↗</span></button>
        </form>
        <p class="role-login__note">登录后仅展示当前角色有权限访问的页面和数据。</p>
      </section>
    </div>
  </main>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '@/components/AppIcon.vue'
import { login } from '@/api/modules/auth'
import { USE_MOCK } from '@/api/request'
import { useAppStore } from '@/stores/app'
import { COMMUNITIES } from '@/api/mock/communities'
import { setSessionAuth } from '@/utils/authStorage'

const router = useRouter()
const route = useRoute()
const store = useAppStore()
const homeByRole = { family: '/family', elder: '/elder', staff: '/staff-workbench', community: '/community', system: '/system-admin' }
const roles = [{ key: 'family', label: '子女端', detail: '家庭照护协同', icon: 'heart', username: 'daughter@demo.local' }, { key: 'elder', label: '老人端', detail: '个人健康与服务', icon: 'user', username: 'elder@demo.local' }, { key: 'staff', label: '工作人员端', detail: '任务与工单处理', icon: 'staff', username: 'staff@demo.local' }, { key: 'community', label: '社区端', detail: '运营驾驶舱与统计', icon: 'dashboard', username: 'community@demo.local' }, { key: 'system', label: '系统管理端', detail: '平台配置与权限', icon: 'shield', username: 'admin@demo.local' }]
const selectedRole = ref(roles.some(item => item.key === route.query.role) ? String(route.query.role) : 'family')
const loading = ref(false)
const error = ref('')
const form = reactive({ username: '', password: 'ElderCare@2026' })
const currentRole = computed(() => roles.find(item => item.key === selectedRole.value) || roles[0])

function selectRole(key) {
  selectedRole.value = key
  form.username = roles.find(item => item.key === key)?.username || ''
  error.value = ''
}

selectRole(selectedRole.value)

function consoleRole(user) {
  if (!user) return ''
  if (user.role === 'elder') return 'elder'
  if (user.role === 'family') return 'family'
  if (user.role === 'community_admin') return 'community'
  if (user.staffId) return 'staff'
  return ''
}
function homeLabel(role) {
  return { elder: '老人端', family: '子女端', staff: '工作人员端', community: '社区端', system: '系统管理端' }[role] || '对应端'
}

async function submit() {
  if (!form.username || !form.password || loading.value) {
    error.value = '请输入账号和密码'
    return
  }
  loading.value = true
  error.value = ''
  try {
    if (USE_MOCK) {
      const isFamily = selectedRole.value === 'family'
      const profile = isFamily
        ? { id: 'family-demo', username: form.username, displayName: '林女士', role: 'family_user', roleLabel: '子女账号', allCommunities: false, communities: [{ id: 'C01', name: '西湖社区' }], modules: ['family'] }
        : { id: selectedRole.value + '-demo', username: form.username, displayName: currentRole.value.label, role: selectedRole.value === 'community' ? 'community_admin' : selectedRole.value + '_user', roleLabel: currentRole.value.label, allCommunities: selectedRole.value === 'community' || selectedRole.value === 'system', communities: COMMUNITIES.map(({ id, name }) => ({ id, name })), modules: ['overview', 'health', 'service', 'emergency', 'staff', 'elder', 'admin', 'my'] }
      setSessionAuth('mock-' + selectedRole.value + '-token', profile)
      // 路由守卫只认这个标记，避免刷新后被 main.js 的演示管理员资料覆盖掉入口。
      sessionStorage.setItem('ROLE_DEMO_ROLE', selectedRole.value)
      sessionStorage.setItem('FAMILY_DEMO_AUTH', isFamily ? '1' : '0')
      store.setAuthorization(profile)
      await router.replace(homeByRole[selectedRole.value])
      return
    }
    const result = await login({ username: form.username, password: form.password, remember: false })
    const actual = consoleRole(result.user)
    if (!actual) {
      error.value = '这个账号还不是五端身份。请注册老人或子女账号，或使用已绑定岗位的工作人员。'
      return
    }
    if (actual !== selectedRole.value && !(result.user.role === 'community_admin' && (selectedRole.value === 'community' || selectedRole.value === 'system'))) {
      error.value = `该账号会进入${homeLabel(actual)}，请改选对应角色后再登录。`
      return
    }
    const entry = result.user.role === 'community_admin' ? selectedRole.value : actual
    setSessionAuth(result.accessToken, result.user)
    sessionStorage.setItem('ROLE_DEMO_ROLE', entry)
    sessionStorage.setItem('FAMILY_DEMO_AUTH', entry === 'family' ? '1' : '0')
    store.setAuthorization(result.user)
    await router.replace(homeByRole[entry] || '/dashboard')
  } catch (cause) {
    error.value = cause?.response?.data?.message || cause?.message || '登录失败，请检查账号和密码。'
  } finally {
    loading.value = false
  }
}
</script>

<style lang="scss" scoped>
.role-login { min-height: 100dvh; display: grid; place-items: center; padding: 32px; color: $text-1; background: radial-gradient(700px 420px at 10% 0%, color-mix(in srgb,$teal 10%,transparent),transparent 70%), radial-gradient(700px 420px at 90% 100%, color-mix(in srgb,$primary 12%,transparent),transparent 70%), $bg; }.role-login__shell { display: grid; grid-template-columns: minmax(0,1fr) 460px; gap: 76px; align-items: center; width: min(1060px,100%); }.role-login__brand { display: inline-flex; align-items: center; gap: 10px; color: $text-1; }.role-login__mark { display: grid; place-items: center; width: 40px; height: 40px; border-radius: 12px; color: $panel; background: linear-gradient(135deg,$primary,$teal); }.role-login__brand strong,.role-login__brand small { display: block; }.role-login__brand strong { font-size: 14px; }.role-login__brand small { margin-top: 2px; color: $text-3; font-size: 8px; letter-spacing: .15em; }.role-login__eyebrow,.role-login__kicker { color: $primary; font-size: 10px; font-weight: 700; letter-spacing: .16em; }.role-login__eyebrow { margin-top: 76px; }.role-login__intro h1 { margin: 12px 0 14px; font-size: clamp(30px,4vw,50px); letter-spacing: -.04em; }.role-login__intro > p:not(.role-login__eyebrow) { max-width: 480px; color: $text-2; font-size: 14px; line-height: 1.8; }.role-login__flow { display: flex; align-items: center; gap: 13px; margin-top: 34px; color: $text-3; font-size: 11px; }.role-login__flow span { display: inline-flex; align-items: center; gap: 6px; }.role-login__flow b { display: grid; place-items: center; width: 25px; height: 25px; border-radius: 50%; color: $panel; background: $primary; font-size: 9px; }.role-login__flow i { width: 28px; height: 1px; background: $border; }.role-login__card { padding: 28px; border: 1px solid $border; border-radius: 16px; background: color-mix(in srgb,$panel 94%,transparent); box-shadow: $shadow-xl; }.role-login__card-head h2 { margin: 8px 0 6px; font-size: 24px; }.role-login__card-head p { color: $text-3; font-size: 11px; }.role-options { display: grid; gap: 7px; margin: 20px 0; }.role-option { display: flex; align-items: center; gap: 10px; width: 100%; min-height: 48px; padding: 8px 10px; border: 1px solid $border; border-radius: 9px; color: $text-1; background: $panel; cursor: pointer; text-align: left; }.role-option:hover,.role-option.is-active { border-color: $primary; background: $primary-soft; }.role-option__icon { display: grid; place-items: center; width: 30px; height: 30px; border-radius: 8px; color: $primary; background: color-mix(in srgb,$primary 12%,transparent); }.role-option > span:nth-child(2) { flex: 1; }.role-option strong,.role-option small { display: block; }.role-option strong { font-size: 12px; }.role-option small { margin-top: 3px; color: $text-3; font-size: 9px; }.role-option i { color: $primary; font-style: normal; }.role-form { display: grid; gap: 12px; }.role-form label { display: grid; gap: 6px; color: $text-2; font-size: 11px; }.role-form input { width: 100%; min-height: 41px; padding: 0 11px; border: 1px solid $border; border-radius: 8px; outline: 0; color: $text-1; background: $panel-sub; font: inherit; }.role-form input:focus { border-color: $primary; box-shadow: 0 0 0 3px color-mix(in srgb,$primary 13%,transparent); }.role-form__error { color: var(--c-red-ink); font-size: 11px; }.role-form__submit { min-height: 44px; margin-top: 2px; border: 0; border-radius: 9px; color: $panel; background: $primary; cursor: pointer; font: inherit; font-size: 13px; font-weight: 600; }.role-form__submit:disabled { cursor: wait; opacity: .65; }.role-login__note { margin: 17px 0 0; color: $text-3; font-size: 10px; text-align: center; }
@media (max-width: 820px) { .role-login { padding: 22px 16px; }.role-login__shell { grid-template-columns: 1fr; gap: 28px; }.role-login__intro { text-align: center; }.role-login__brand { justify-content: center; }.role-login__eyebrow { margin-top: 30px; }.role-login__intro > p:not(.role-login__eyebrow) { margin: auto; }.role-login__flow { justify-content: center; flex-wrap: wrap; }.role-login__card { width: min(100%, 460px); margin: auto; } }
</style>
