import { reactive } from 'vue'

/** Track independent panel requests so a single endpoint failure cannot blank a page. */
export function usePanelLoads() {
  const panels = reactive({})
  const generations = new Map()

  async function run(key, request, apply) {
    const generation = (generations.get(key) || 0) + 1
    generations.set(key, generation)
    // 必须先写入再取回：新建时直接拿到的是原始对象，改它不会触发响应式更新
    if (!panels[key]) panels[key] = { loading: false, error: '', lastSuccess: '' }
    const state = panels[key]
    state.loading = true
    state.error = ''
    try {
      const value = await request()
      if (generations.get(key) !== generation) return false
      apply(value)
      state.lastSuccess = new Intl.DateTimeFormat('zh-CN', {
        hour: '2-digit', minute: '2-digit', second: '2-digit', hour12: false
      }).format(new Date())
      return true
    } catch (error) {
      if (generations.get(key) === generation) {
        state.error = friendlyMessage(error)
      }
      return false
    } finally {
      if (generations.get(key) === generation) state.loading = false
    }
  }

  return { panels, run }
}

/** 把技术性错误翻译成业务人员看得懂的提示 */
function friendlyMessage(error) {
  const status = error?.response?.status
  const serverMsg = error?.response?.data?.message
  if (status === 403) return '当前岗位没有查看该数据的权限'
  if (status === 401) return '登录已过期，请重新登录'
  if (serverMsg) return serverMsg
  if (status) return `服务返回异常（HTTP ${status}）`
  if (String(error?.message || '').includes('timeout')) return '请求超时，请稍后重试'
  return '网络异常，请检查连接后重试'
}
