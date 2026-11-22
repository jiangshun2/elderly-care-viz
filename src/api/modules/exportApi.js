import request from '../request'
import { withGlobalQuery } from '../query'

/**
 * 受控导出：按类型下载 CSV。
 * 用 axios 拿 blob 再触发下载，才能带上 Authorization 头（直接开新窗口拿不到令牌）。
 */
export const downloadExport = async (type, params = {}) => {
  const response = await request.get(`/export/${type}`, {
    params: withGlobalQuery(params),
    responseType: 'blob'
  })
  const disposition = response.headers?.['content-disposition'] || ''
  const match = /filename\*=UTF-8''([^;]+)/i.exec(disposition)
  const filename = match ? decodeURIComponent(match[1]) : `${type}.csv`
  const url = URL.createObjectURL(response.data)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  link.remove()
  setTimeout(() => URL.revokeObjectURL(url), 2000)
  return { filename, rows: Number(response.headers?.['x-export-rows'] || 0) }
}

/** 当前岗位允许的导出类型与规则说明 */
export const getExportCapabilities = () => request.get('/export/capabilities')

/* ---------- 导出审批 ---------- */
export const submitExportRequest = (data) => request.post('/export/requests', data)

export const getExportRequests = (params = {}) => request.get('/export/requests', { params })

export const reviewExportRequest = (id, action, note) => request.post(`/export/requests/${id}/review`, { action, note })

/** 凭一次性令牌下载已审批的导出文件 */
export const downloadApprovedExport = async (token) => {
  const response = await request.get('/export/download', { params: { token }, responseType: 'blob' })
  const disposition = response.headers?.['content-disposition'] || ''
  const match = /filename\*=UTF-8''([^;]+)/i.exec(disposition)
  const filename = match ? decodeURIComponent(match[1]) : 'export.csv'
  const url = URL.createObjectURL(response.data)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  link.remove()
  setTimeout(() => URL.revokeObjectURL(url), 2000)
  return { filename }
}
