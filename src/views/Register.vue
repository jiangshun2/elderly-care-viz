<template>
  <main class="login-page">
    <section class="login-card" aria-labelledby="register-title">
      <div class="login-mark" aria-hidden="true">康</div>
      <p class="eyebrow">COMMUNITY CARE PLATFORM</p>
      <h1 id="register-title">注册个人账号</h1>
      <p class="intro">注册后只能成为老人或子女账号。工作人员、社区管理员和系统管理员不能在这里自行开通。</p>
      <div class="account-type" role="radiogroup" aria-label="注册身份">
        <label><input v-model="form.accountType" type="radio" value="elder" /> 老人账号</label>
        <label><input v-model="form.accountType" type="radio" value="family" /> 子女账号</label>
      </div>
      <p v-if="USE_MOCK" class="mock-note" role="status">
        当前为静态演示模式（VITE_USE_MOCK=true），注册与邮件验证码不可用。关闭 Mock 并配置 SMTP 后即可使用。
      </p>
      <el-form ref="formRef" :model="form" :rules="rules" :disabled="USE_MOCK" @keyup.enter="submit">
        <el-form-item prop="email">
          <el-input v-model="form.email" autocomplete="email" placeholder="邮箱地址" size="large" />
        </el-form-item>
        <el-form-item prop="code">
          <div class="code-row">
            <el-input
              v-model="form.code"
              autocomplete="one-time-code"
              placeholder="6 位邮箱验证码"
              size="large"
              maxlength="6"
            />
            <el-button size="large" :disabled="USE_MOCK || countdown > 0 || sending" :loading="sending" @click="sendCode">
              {{ countdown > 0 ? `${countdown} 秒后重发` : '获取验证码' }}
            </el-button>
          </div>
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="form.password" autocomplete="new-password" placeholder="密码（8-64 位）" type="password" show-password size="large" />
        </el-form-item>
        <el-form-item prop="confirmPassword">
          <el-input v-model="form.confirmPassword" autocomplete="new-password" placeholder="确认密码" type="password" show-password size="large" />
        </el-form-item>
        <p v-if="error" class="login-error" role="alert">{{ error }}</p>
        <el-button type="primary" size="large" class="submit" :loading="loading" :disabled="USE_MOCK" @click="submit">注册</el-button>
      </el-form>
      <p class="switch-note">已有账号？<RouterLink to="/login">返回登录</RouterLink></p>
    </section>
  </main>
</template>

<script setup>
import { onBeforeUnmount, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { register, sendRegisterCode } from '@/api/modules/auth'
import { USE_MOCK } from '@/api/request'

const router = useRouter()
const formRef = ref()
const loading = ref(false)
const sending = ref(false)
const countdown = ref(0)
const error = ref('')
let timer = null

const form = reactive({ email: '', code: '', password: '', confirmPassword: '', accountType: 'family' })

const validateConfirm = (rule, value, callback) => {
  if (!value) callback(new Error('请再次输入密码'))
  else if (value !== form.password) callback(new Error('两次输入的密码不一致'))
  else callback()
}

const rules = {
  email: [
    { required: true, message: '请输入邮箱地址', trigger: 'blur' },
    { type: 'email', message: '请输入有效的邮箱地址', trigger: 'blur' }
  ],
  code: [
    { required: true, message: '请输入邮箱验证码', trigger: 'blur' },
    { pattern: /^\d{6}$/, message: '验证码为 6 位数字', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 8, max: 64, message: '密码长度为 8-64 位', trigger: 'blur' }
  ],
  confirmPassword: [{ validator: validateConfirm, trigger: 'blur' }]
}

function startCountdown(seconds) {
  countdown.value = Math.max(1, Number(seconds) || 60)
  clearInterval(timer)
  timer = setInterval(() => {
    countdown.value -= 1
    if (countdown.value <= 0) {
      countdown.value = 0
      clearInterval(timer)
      timer = null
    }
  }, 1000)
}

async function sendCode() {
  if (USE_MOCK || sending.value || countdown.value > 0) return
  const valid = await formRef.value?.validateField('email').then(() => true).catch(() => false)
  if (!valid) return
  sending.value = true
  error.value = ''
  try {
    const result = await sendRegisterCode(form.email.trim())
    startCountdown(result?.resendAfterSeconds)
    ElMessage.success('验证码已发送，请查收邮箱')
  } catch (cause) {
    error.value = cause?.message || '验证码发送失败，请稍后重试。'
  } finally {
    sending.value = false
  }
}

async function submit() {
  if (USE_MOCK || loading.value) return
  if (!(await formRef.value?.validate().catch(() => false))) return
  loading.value = true
  error.value = ''
  try {
    // 页面先记下身份。当前注册接口只接收邮箱和口令，多出来的 accountType 会被忽略，
    // 服务端仍写成 personal，不能在这里升成管理员。
    sessionStorage.setItem('REGISTER_ACCOUNT_TYPE', form.accountType)
    await register({
      email: form.email.trim(),
      code: form.code.trim(),
      password: form.password,
      confirmPassword: form.confirmPassword,
      accountType: form.accountType
    })
    ElMessage.success('注册成功，请使用邮箱和密码登录')
    await router.replace('/login')
  } catch (cause) {
    error.value = cause?.message || '注册失败，请稍后重试。'
  } finally {
    loading.value = false
  }
}

onBeforeUnmount(() => clearInterval(timer))
</script>

<style lang="scss" scoped>
.login-page { min-height: 100vh; display: grid; place-items: center; padding: 24px; background: radial-gradient(ellipse at 20% 20%, rgba(18,176,164,.16), transparent 45%), radial-gradient(ellipse at 85% 85%, rgba(58,111,240,.16), transparent 45%), #f3f6fb; }
.login-card { width: min(100%, 460px); padding: 42px; border: 1px solid rgba(213,222,237,.85); border-radius: 20px; background: rgba(255,255,255,.92); box-shadow: 0 24px 70px rgba(33,58,103,.12); }
.login-mark { width: 48px; height: 48px; display: grid; place-items: center; border-radius: 15px; background: linear-gradient(135deg,#3a6ff0,#12b0a4); color: white; font-size: 21px; font-weight: 700; }
.eyebrow { margin: 26px 0 8px; color: #71819c; letter-spacing: .12em; font-size: 10px; font-weight: 700; }
h1 { margin: 0; color: #1e2c44; font-size: 23px; }
.intro { margin: 12px 0 16px; color: #75839a; font-size: 13px; line-height: 1.7; }
.account-type { display: flex; gap: 16px; margin: 0 0 18px; color: $text-1; font-size: 14px; }
.account-type label { display: inline-flex; align-items: center; gap: 6px; }
.mock-note { margin: 0 0 18px; padding: 10px 12px; border-radius: 10px; background: rgba(242,166,59,.12); color: #a86a12; font-size: 12px; line-height: 1.6; }
.code-row { display: flex; gap: 10px; width: 100%; }
.code-row .el-input { flex: 1; }
.code-row .el-button { flex: none; }
.submit { width: 100%; margin-top: 4px; }
.login-error { color: #c84242; font-size: 12px; }
.switch-note { margin: 16px 0 0; color: #75839a; font-size: 12px; text-align: center; }
.switch-note a { color: #3a6ff0; font-weight: 600; text-decoration: none; }
@media (max-width: 480px) { .login-card { padding: 30px 24px; } .code-row { flex-direction: column; } }
</style>
