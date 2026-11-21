import { useAppStore } from '@/stores/app'

/** Add the active global filters to a read request without overriding explicit parameters. */
export function withGlobalQuery(params = {}) {
  const filters = useAppStore().queryParams
  return { ...filters, ...params }
}
