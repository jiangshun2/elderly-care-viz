import request from '../request'

/**
 * CSV 导入：仅社区管理员可用。
 * 文件内容由前端 FileReader 读成文本后以 JSON 提交，避免 multipart 与令牌头的额外处理。
 */
export const getImportCapabilities = () => request.get('/import/capabilities')

export const submitImport = (type, data) => request.post(`/import/${type}`, data)

/** 下载导入模板（UTF-8 BOM，含表头与示例行） */
export const downloadImportTemplate = async (type) => {
  const response = await request.get(`/import/templates/${type}`, { responseType: 'blob' })
  const disposition = response.headers?.['content-disposition'] || ''
  const match = /filename\*=UTF-8''([^;]+)/i.exec(disposition)
  const filename = match ? decodeURIComponent(match[1]) : `模板-${type}.csv`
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
