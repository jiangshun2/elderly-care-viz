import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import 'element-plus/dist/index.css'

import App from './App.vue'
import router from './router'
import './styles/main.scss'
import { USE_MOCK } from './api/request'
import { useAppStore } from './stores/app'
import { initTheme } from './composables/useTheme'
import { COMMUNITIES } from './api/mock/communities'

const app = createApp(App)
app.use(createPinia())

// 首屏主题已由 index.html 内联脚本写入，这里再对齐一次作为兜底
initTheme()

// 静态演示模式没有后端登录，注入演示管理员，保证工作台与个人中心可用
if (USE_MOCK) {
  const demoProfile = {
    id: 0,
    username: 'demo',
    displayName: '演示管理员',
    role: 'community_admin',
    allCommunities: true,
    communities: COMMUNITIES.map(({ id, name }) => ({ id, name }))
  }
  sessionStorage.setItem('ACCESS_TOKEN', 'mock-demo-token')
  sessionStorage.setItem('AUTH_PROFILE', JSON.stringify(demoProfile))
  useAppStore().setAuthorization(demoProfile)
}
app.use(router)
app.use(ElementPlus, { locale: zhCn })
app.mount('#app')
