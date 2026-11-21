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
      <el-form ref="formRef" :model="form" :rules="rules" @keyup.enter="submit">
        <el-form-item prop="username">
          <el-input v-model="form.username" autocomplete="username" placeholder="账号" size="large" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="form.password" autocomplete="current-password" placeholder="密码" type="password" show-password size="large" />
        </el-form-item>
        <p v-if="error" class="login-error" role="alert">{{ error }}</p>
        <el-button type="primary" size="large" class="submit" :loading="loading" @click="submit">登录</el-button>
      </el-form>
      <p class="privacy-note">访问记录会按系统规定留痕。请勿使用共享账号。</p>
    </section>
    </div>
  </main>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { login } from '@/api/modules/auth'
import { useAppStore } from '@/stores/app'
import ArtImage from '@/components/ArtImage.vue'
import heroWebp from '@/assets/illustrations/hero-login.webp'
import heroPng from '@/assets/illustrations/hero-login.png'

const router = useRouter()
const store = useAppStore()
const formRef = ref()
const loading = ref(false)
const error = ref('')
const form = reactive({ username: '', password: '' })
const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function submit() {
  if (loading.value || !(await formRef.value?.validate().catch(() => false))) return
  loading.value = true
  error.value = ''
  try {
    const result = await login(form)
    sessionStorage.setItem('ACCESS_TOKEN', result.accessToken)
    sessionStorage.setItem('AUTH_PROFILE', JSON.stringify(result.user))
    store.setAuthorization(result.user)
    const home = { frontline_service: '/service', health_followup: '/health', service_dispatcher: '/service', emergency_duty: '/emergency' }[result.user.role] || '/dashboard'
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
.submit { width: 100%; margin-top: 4px; }
.login-error { color: #c84242; font-size: 12px; }
.privacy-note { margin: 22px 0 0; color: #8793a8; font-size: 11px; text-align: center; }
@media (max-width: 900px) { .login-layout { grid-template-columns: minmax(0, 430px); } .login-hero { display: none; } }
@media (max-width: 480px) { .login-card { padding: 30px 24px; } }
</style>
