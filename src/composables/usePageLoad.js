import { ref } from 'vue'

export function usePageLoad() {
  const loading = ref(false)
  const error = ref('')

  async function run(loader) {
    loading.value = true
    error.value = ''
    try {
      await loader()
      return true
    } catch (cause) {
      error.value = cause?.response?.data?.message || cause?.message || '数据加载失败，请检查网络后重试。'
      return false
    } finally {
      loading.value = false
    }
  }

  return { loading, error, run }
}
