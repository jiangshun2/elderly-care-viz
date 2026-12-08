<template>
  <main class="login-page">
    <div class="login-layout">
      <figure class="login-hero">
        <ArtImage
          :webp="heroWebp"
          :png="heroPng"
          alt="社区养老服务场景插画：护理员搀扶社区老人，身后是社区住宅楼与心电监测曲线"
          :width="720"
          :height="636"
          :size="360"
          eager
        />
        <figcaption class="login-hero__caption">居家照护 · 健康监测 · 应急响应 · 上门服务</figcaption>
      </figure>
    <section class="login-card" aria-labelledby="login-title">
      <div class="login-mark" aria-hidden="true">康</div>
      <p class="eyebrow">COMMUNITY CARE PLATFORM</p>
      <h1 id="login-title">社区养老服务工作台</h1>
      <p class="intro">请使用机构分配的账号登录，数据访问范围由岗位授权决定。</p>
      <p v-if="USE_MOCK" class="mock-note">当前为体验模式，账号与密码已预填。登录后可进入对应的演示页面。</p>
      <el-form ref="formRef" :model="form" :rules="rules" @keyup.enter="submit">
        <el-form-item prop="username">
          <el-input v-model="form.username" autocomplete="username" placeholder="账号" size="large" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="form.password" autocomplete="current-password" placeholder="密码" type="password" show-password size="large" />
        </el-form-item>
        <div v-if="!USE_MOCK" class="login-options">
          <el-checkbox v-model="remember">记住我（30 天内免登录）</el-checkbox>
        </div>
        <p v-if="error" class="login-error" role="alert">{{ error }}</p>
        <el-button type="primary" size="large" class="submit" :loading="loading" @click="submit">登录</el-button>
      </el-form>
      <p class="privacy-note">访问记录会按系统规定留痕。请勿使用共享账号。</p>
      <p class="switch-note">还没有账号？<RouterLink to="/register">使用邮箱注册</RouterLink></p>
    </section>
    </div>
  </main>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { login } from '@/api/modules/auth'
import { USE_MOCK } from '@/api/request'
import { useAppStore } from '@/stores/app'
import { COMMUNITIES } from '@/api/mock/communities'
import {
  disableRemember, enableRemember, getLastUsername, rememberLastUsername, setSessionAuth
} from '@/utils/authStorage'
import ArtImage from '@/components/ArtImage.vue'
import heroWebp from '@/assets/illustrations/hero-login.webp'
import heroPng from '@/assets/illustrations/hero-login.png'

const router = useRouter()
const route = useRoute()
const store = useAppStore()
const formRef = ref()
const loading = ref(false)
const error = ref('')
const remember = ref(false)
const familyLogin = String(route.query.role || '') === 'family' || String(route.query.redirect || '').startsWith('/family')
const form = reactive({ username: familyLogin ? 'daughter@demo.local' : getLastUsername(), password: USE_MOCK ? 'ElderCare@2026' : '' })
const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function submit() {
  if (loading.value || !(await formRef.value?.validate().catch(() => false))) return
  loading.value = true
  error.value = ''
  try {
    if (USE_MOCK) {
      const isFamily = familyLogin || String(route.query.redirect || '').startsWith('/family')
      const profile = isFamily
        ? {
            id: 'family-demo',
            username: 'daughter@demo.local',
            displayName: '林女士',
            role: 'family_user',
            roleLabel: '子女账号',
            allCommunities: false,
            communities: [{ id: 'C01', name: '西湖社区' }],
            modules: ['family']
          }
        : {
            id: 0,
            username: 'demo',
            displayName: '演示管理员',
            role: 'community_admin',
            roleLabel: '社区管理员',
            allCommunities: true,
            communities: COMMUNITIES.map(({ id, name }) => ({ id, name }))
          }
      setSessionAuth(isFamily ? 'mock-family-token' : 'mock-demo-token', profile)
      sessionStorage.setItem('FAMILY_DEMO_AUTH', isFamily ? '1' : '0')
      store.setAuthorization(profile)
      const redirect = String(route.query.redirect || '')
      await router.replace(redirect || (isFamily ? '/family' : '/dashboard'))
      return
    }
    const result = await login({
      username: form.username,
      password: form.password,
      remember: USE_MOCK ? false : remember.value
    })
    setSessionAuth(result.accessToken, result.user)
    // 勾选「记住我」才写 30 天 cookie；否则清除旧的持久令牌
    if (!USE_MOCK && remember.value) enableRemember(result.accessToken, result.user)
    else disableRemember()
    rememberLastUsername(form.username.trim())
    store.setAuthorization(result.user)
    // 社区管理员进工作台；个人账号进个人中心
    const home = result.user.role === 'community_admin' ? '/dashboard' : '/my'
    await router.replace(home)
  } catch (cause) {
    error.value = cause?.response?.data?.message || cause?.message || '登录失败，请稍后重试。'
  } finally {
    loading.value = false
  }
}
</script>

<style lang="scss" scoped>
.login-page { min-height: 100vh; display: grid; place-items: center; padding: 24px; background: radial-gradient(ellipse at 20% 20%, rgba(18,176,164,.16), transparent 45%), radial-gradient(ellipse at 85% 85%, rgba(58,111,240,.16), transparent 45%), #f3f6fb; }
.login-card { width: min(100%, 430px); padding: 42px; border: 1px solid rgba(213,222,237,.85); border-radius: 20px; background: rgba(255,255,255,.92); box-shadow: 0 24px 70px rgba(33,58,103,.12); }
.login-layout { display: grid; grid-template-columns: minmax(0, 420px) minmax(0, 430px); gap: 28px; align-items: center; }
.login-hero { margin: 0; display: flex; flex-direction: column; align-items: center; gap: 14px; }
.login-hero__caption { color: #71819c; font-size: 12px; letter-spacing: .06em; }
.login-mark { width: 48px; height: 48px; display: grid; place-items: center; border-radius: 15px; background: linear-gradient(135deg,#3a6ff0,#12b0a4); color: white; font-size: 21px; font-weight: 700; }
.eyebrow { margin: 26px 0 8px; color: #71819c; letter-spacing: .12em; font-size: 10px; font-weight: 700; }
h1 { margin: 0; color: #1e2c44; font-size: 23px; }
.intro { margin: 12px 0 26px; color: #75839a; font-size: 13px; line-height: 1.7; }
.mock-note { margin: -10px 0 18px; padding: 9px 11px; border-radius: 9px; background: rgba(242,166,59,.12); color: #9a6200; font-size: 12px; line-height: 1.55; }
.submit { width: 100%; margin-top: 4px; }
.login-options { margin: -4px 0 14px; display: flex; align-items: center; justify-content: space-between; }
.login-options :deep(.el-checkbox__label) { color: #5d6b83; font-size: 12.5px; }
.login-error { color: #c84242; font-size: 12px; }
.privacy-note { margin: 22px 0 0; color: #8793a8; font-size: 11px; text-align: center; }
.switch-note { margin: 10px 0 0; color: #75839a; font-size: 12px; text-align: center; }
.switch-note a { color: #3a6ff0; font-weight: 600; text-decoration: none; }
@media (max-width: 900px) { .login-layout { grid-template-columns: minmax(0, 430px); } .login-hero { display: none; } }
@media (max-width: 480px) { .login-card { padding: 30px 24px; } }
</style>
