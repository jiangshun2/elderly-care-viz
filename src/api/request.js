/**
 * ============================================================
 *  axios 实例封装
 *  后端接口基地址通过 .env 中的 VITE_API_BASE_URL 配置；
 *  当前阶段默认开启 Mock（VITE_USE_MOCK=true），切换到真实后端只需改环境变量。
 * ============================================================
 */
import axios from 'axios'
import { ElMessage } from 'element-plus'
import { mockAdapter } from './mock'
import { clearAuth, getToken } from '@/utils/authStorage'

export const USE_MOCK = String(import.meta.env.VITE_USE_MOCK ?? 'true') === 'true'

let lastToastAt = 0
let lastToastText = ''

const request = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api/v1',
  timeout: Number(import.meta.env.VITE_API_TIMEOUT || 15000),
  headers: { 'Content-Type': 'application/json' }
})

// 开启 Mock：用本地适配器拦截请求，不发起真实网络请求
if (USE_MOCK) {
  request.defaults.adapter = mockAdapter
}

// —— 请求拦截：注入 token / 租户等公共头 ——
request.interceptors.request.use(
  (config) => {
    const token = getToken()
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    // 预留：多租户 / 机构标识
    const orgId = localStorage.getItem('ORG_ID')
    if (orgId) {
      config.headers['X-Org-Id'] = orgId
    }
    return config
  },
  (error) => Promise.reject(error)
)

// —— 响应拦截：统一解包与错误提示 ——
request.interceptors.response.use(
  (response) => {
    // 文件下载（blob）需要保留完整响应，交给调用方读取 headers
    if (response.config?.responseType === 'blob') return response
    const res = response.data
    // 约定后端返回 { code, data, message }；兼容直接返回裸数据
    if (res && typeof res === 'object' && 'code' in res) {
      if (res.code === 0 || res.code === 200) {
        return res.data
      }
      if (res.code === 401 && response.config?.url !== '/auth/login') {
        clearAuth()
        window.location.hash = '#/login'
      }
      ElMessage.error(res.message || '请求失败')
      return Promise.reject(new Error(res.message || '请求失败'))
    }
    return res
  },
  async (error) => {
    const status = error?.response?.status
    // blob 请求失败时 response.data 是二进制，不能用它取 message
    const isBlob = error?.config?.responseType === 'blob'
    if (isBlob && status) {
      // 后端出错时仍返回 JSON 错误体，读出来才能给出「为什么不能导出」而不是只报 HTTP 码
      let detail = ''
      try {
        const text = await error.response.data?.text?.()
        detail = JSON.parse(text)?.message || ''
      } catch {
        /* 非 JSON 错误体时退回状态码提示 */
      }
      ElMessage.error(detail ? `导出失败：${detail}` : `导出失败：接口返回 HTTP ${status}`)
      return Promise.reject(error)
    }
    const msg = status === 403
      ? '当前岗位没有查看该数据的权限'
      : (error?.response?.data?.message || error.message || '网络异常')
    if (status === 401) {
      clearAuth()
      window.location.hash = '#/login'
    }
    // 一个页面可能同时有多个面板失败，同一提示 3 秒内只弹一次，避免刷屏
    const now = Date.now()
    if (now - lastToastAt > 3000 || lastToastText !== msg) {
      lastToastAt = now
      lastToastText = msg
      ElMessage.error(`接口请求失败：${msg}`)
    }
    return Promise.reject(error)
  }
)

export default request
